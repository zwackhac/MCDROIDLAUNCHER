package org.zwackhac.mcdroidlauncher

/**
 * JNI bridge to the small native diagnostics library.
 */
object NativeBridge {
    init {
        System.loadLibrary("mcdroid_native")
    }

    external fun runtimeAbi(): String
}
