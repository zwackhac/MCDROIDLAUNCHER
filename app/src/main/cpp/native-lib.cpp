#include <jni.h>

#if defined(__aarch64__)
static constexpr const char* kAbi = "arm64-v8a";
#elif defined(__arm__)
static constexpr const char* kAbi = "armeabi-v7a";
#else
static constexpr const char* kAbi = "unknown-abi";
#endif

extern "C"
JNIEXPORT jstring JNICALL
Java_org_zwackhac_mcdroidlauncher_NativeBridge_runtimeAbi(
        JNIEnv* env,
        jobject /* thiz */) {
    return env->NewStringUTF(kAbi);
}
