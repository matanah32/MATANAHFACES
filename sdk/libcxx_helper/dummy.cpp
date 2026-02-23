#include <jni.h>
#include <android/log.h>

extern "C" JNIEXPORT void JNICALL
Java_org_opencv_Dummy_nativeInit(JNIEnv* env, jobject thiz) {
    __android_log_print(ANDROID_LOG_INFO, "OpenCV-Dummy", "nativeInit called");
}