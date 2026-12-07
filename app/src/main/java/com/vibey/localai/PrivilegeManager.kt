                PrivilegeMode.SHIZUKU -> {
                    val shizukuCls = Class.forName("rikka.shizuku.Shizuku")
                    val method = shizukuCls.getDeclaredMethod(
                        "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
                    ).apply { isAccessible = true }
                    method.invoke(null, arrayOf("sh", "-c", cmd), null, null) as java.lang.Process
                }
