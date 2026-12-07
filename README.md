# Vibey 👻⚡
**Run a private, offline AI directly on your Samsung Galaxy phone—no internet, no subscriptions, and no coding knowledge needed.**

Vibey is a pitch-black AMOLED AI app built natively for **Samsung Galaxy phones** (especially 12 GB+ RAM models like the S23+, S23 Ultra, S24+, S24 Ultra, S25 series, and Z Fold). Everything runs 100% on your phone's own chip.

---

## 📱 What Does Vibey Do?
* **100% Offline Chat:** Talk to a smart AI (Qwen3) on airplanes, in basements, or with Wi-Fi turned off. Your chats never leave your phone.
* **Pitch-Black AMOLED Screen:** Uses true `#000000` black pixels so your Samsung screen saves battery while you chat.
* **Automatic Phone Setup:** You don't need to know what processor or RAM you have. Vibey automatically checks your Galaxy phone and picks the best AI brain for you.
* **Hands-Free Phone Control (Optional):** Vibey can read your screen and tap buttons or type text for you using Android Accessibility.
* **Share-Sheet Magic:** Highlight any text in Chrome, WhatsApp, or Samsung Notes → tap **Share → Vibey** to summarize or reply offline.

---

## 📥 Step 1: How to Download & Install Vibey (No PC Needed)

1. **Open the Actions Tab:**
   * At the top of this GitHub page, tap **Actions** (the play-button icon).
2. **Pick the Latest Build:**
   * Tap on the top workflow run that has a **green checkmark (✅)**.
3. **Download the App Zip:**
   * Scroll all the way down to the **Artifacts** section and tap **`Vibey-arm64`**.
   * *(Note: You must be signed into a free GitHub account for the download link to be clickable.)*
4. **Unzip & Install:**
   * Open the **Samsung My Files** app on your phone → go to **Downloads**.
   * Tap **`Vibey-arm64.zip`** → tap **Extract**.
   * Open the extracted folder and tap **`app-debug.apk`**.
   * If Samsung asks *"For your security, your phone isn't allowed to install unknown apps from this source"*, tap **Settings** → turn on **Allow from this source** → go back and tap **Install**.

---

## 🚀 Step 2: How to Use Vibey (First-Time Setup)

1. **Open Vibey** from your app drawer.
2. **Tap the `Boot AI` Button:**
   * On your very first launch, Vibey will automatically download its AI brain (~2.5 GB for 12 GB+ phones, or ~1.1 GB for 8 GB phones) over Wi-Fi.
   * Wait for the progress bar to reach 100%. Once downloaded, Vibey works **completely offline forever**.
3. **Start Chatting:**
   * Type anything into the bottom box (`Ask Qwen3...`) and tap **Send**.
   * Watch the little **Vibey mascot** at the top glow while it thinks, and check your live speed (`tok/s`) right under the title!

---

## 🤖 Step 3: How to Let Vibey Control Your Screen (Optional)

Want to tell Vibey *"Scroll down"*, *"Tap Settings"*, or *"Type hello in the search box"*? Turn on **Accessibility**:

1. Tap the **`A11y`** button in Vibey's top bar.
2. Android will open your phone's **Accessibility** settings.
3. Tap **Installed apps** → **Vibey** → turn it **ON**.
   * *Samsung Security Pop-up?* If the switch is greyed out and says *"Restricted setting"*:
     1. Open your phone's **Settings** → **Apps** → **Vibey**.
     2. Tap the **3 dots (`⋮`)** in the top-right corner.
     3. Tap **Allow restricted settings**, then go back to Accessibility and turn **Vibey** ON.
4. Go back to Vibey—the button will now say **`A11y ON`** and Vibey's mascot will glow gold when automating!

---

## 📂 Using Your Own Custom AI Models (Optional)
Already downloaded a `.gguf` AI file (like Gemma, Llama, or Phi) from Hugging Face?
1. Tap **`Load .gguf`** in Vibey's top bar.
2. Pick any `.gguf` file from your phone's **Downloads** folder and Vibey will load it automatically.

---

## ⚡ Power-User Extras (100% Optional — Skip If You Don't Know What These Are!)

Vibey works great on a normal, unrooted phone. However, if you are an enthusiast using **Root**, **Shizuku**, or **Dhizuku**, Vibey detects them automatically:

* **Root / Temp Root (Magisk, KernelSU, KSU-Next, APatch, SukiSU):**
  * Automatically locks your Galaxy's fastest CPU cores & Adreno/Xclipse GPU to `performance` mode while generating replies (and cools them right back down to `schedutil` when finished).
  * Protects Vibey from being closed in the background by Samsung's memory manager (`oom_score_adj -900`).
  * Auto-enables Accessibility and displays live SoC temperature in the **`Logs`** panel.
* **Shizuku / Shizuku Next (No Root Needed):**
  * Auto-enables Accessibility without touching Samsung's restricted-settings menus, whitelists Vibey from battery sleep, and shows full system Logcat.
* **Dhizuku:**
  * Grants persistent Device Owner battery exemption and Focus Mode app suspension.

---

## ❓ Troubleshooting
* **"Server/Engine not initialized" when I tap Send:** Make sure you tapped **`Boot AI`** first and waited for the download bar to finish.
* **App feels warm during long chats:** Running an AI brain uses your phone's graphics chip (GPU) at full power. Taking a short break lets your Galaxy cool right back down.
