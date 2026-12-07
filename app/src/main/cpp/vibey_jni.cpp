#include <jni.h>
#include <sched.h>
#include <cstdlib>
#include <string>
#include <vector>
#include "llama.h"
#include "common.h"

static llama_model* g_model = nullptr;
static llama_context* g_ctx = nullptr;
static llama_sampler* g_smpl = nullptr;

extern "C" JNIEXPORT jboolean JNICALL
Java_com_vibey_localai_VibeyNativeEngine_initModel(
        JNIEnv* env, jobject, jstring jPath, jint nThreads, jint nCtx,
        jint nGpuLayers, jboolean flashAttn, jstring jMaskHex) {

    const char* maskStr = env->GetStringUTFChars(jMaskHex, nullptr);
    unsigned long mask = strtoul(maskStr, nullptr, 16);
    env->ReleaseStringUTFChars(jMaskHex, maskStr);
    if (mask > 0) {
        cpu_set_t cpuset;
        CPU_ZERO(&cpuset);
        for (int i = 0; i < 16; i++) {
            if (mask & (1UL << i)) CPU_SET(i, &cpuset);
        }
        sched_setaffinity(0, sizeof(cpu_set_t), &cpuset);
    }

    const char* path = env->GetStringUTFChars(jPath, nullptr);
    llama_backend_init();

    llama_model_params mparams = llama_model_default_params();
    mparams.n_gpu_layers = nGpuLayers;
    mparams.use_mmap = true;
    mparams.use_mlock = false;
    g_model = llama_model_load_from_file(path, mparams);
    env->ReleaseStringUTFChars(jPath, path);
    if (!g_model) return JNI_FALSE;

    llama_context_params cparams = llama_context_default_params();
    cparams.n_ctx = nCtx;
    cparams.n_threads = nThreads;
    cparams.n_threads_batch = nThreads;
    cparams.flash_attn_type = flashAttn ? LLAMA_FLASH_ATTN_TYPE_ENABLED : LLAMA_FLASH_ATTN_TYPE_DISABLED;
    g_ctx = llama_init_from_model(g_model, cparams);
    if (!g_ctx) return JNI_FALSE;

    auto sparams = llama_sampler_chain_default_params();
    g_smpl = llama_sampler_chain_init(sparams);
    llama_sampler_chain_add(g_smpl, llama_sampler_init_temp(0.65f));
    llama_sampler_chain_add(g_smpl, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
    return JNI_TRUE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_vibey_localai_VibeyNativeEngine_generateCompletion(
        JNIEnv* env, jobject, jstring jPrompt, jint maxTokens) {
    if (!g_model || !g_ctx || !g_smpl) {
        return env->NewStringUTF("Engine not initialized.");
    }
    const char* promptChars = env->GetStringUTFChars(jPrompt, nullptr);
    std::string prompt(promptChars);
    env->ReleaseStringUTFChars(jPrompt, promptChars);

    const llama_vocab* vocab = llama_model_get_vocab(g_model);
    std::vector<llama_token> tokens = common_tokenize(vocab, prompt, true, true);

    llama_memory_clear(llama_get_memory(g_ctx), true);
    llama_batch batch = llama_batch_get_one(tokens.data(), tokens.size());
    if (llama_decode(g_ctx, batch) != 0) {
        return env->NewStringUTF("Decode failed.");
    }

    std::string output;
    for (int i = 0; i < maxTokens; i++) {
        llama_token id = llama_sampler_sample(g_smpl, g_ctx, -1);
        if (llama_vocab_is_eog(vocab, id)) break;
        output += common_token_to_piece(vocab, id);

        batch = llama_batch_get_one(&id, 1);
        if (llama_decode(g_ctx, batch) != 0) break;
    }
    return env->NewStringUTF(output.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_vibey_localai_VibeyNativeEngine_clearKvCache(JNIEnv*, jobject) {
    if (g_ctx) llama_memory_clear(llama_get_memory(g_ctx), true);
}

extern "C" JNIEXPORT void JNICALL
Java_com_vibey_localai_VibeyNativeEngine_unloadModel(JNIEnv*, jobject) {
    if (g_smpl) { llama_sampler_free(g_smpl); g_smpl = nullptr; }
    if (g_ctx) { llama_free(g_ctx); g_ctx = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
    llama_backend_free();
}
