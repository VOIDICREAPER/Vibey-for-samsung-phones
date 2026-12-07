                PrivilegeMode.SHIZUKU -> {
                    val strArrCls = arrayOf<String>().javaClass
                    val shizukuCls = Class.forName("rikka.shizuku.Shizuku")
                    val method = shizukuCls.getDeclaredMethod(
                        "newProcess", strArrCls, strArrCls, "".javaClass
                    ).apply { isAccessible = true }
                    method.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
                }
