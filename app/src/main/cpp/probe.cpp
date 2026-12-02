#include <jni.h>
#include <fcntl.h>
#include <unistd.h>
#include <sys/ioctl.h>
#include <cerrno>
#include <string>
extern "C" JNIEXPORT jstring JNICALL Java_com_pakmono_os_core_NativeProbe_probe(JNIEnv* env,jclass) {
#if defined(__aarch64__)
 const char* abi="arm64-v8a";
#elif defined(__arm__)
 const char* abi="armeabi-v7a";
#else
 const char* abi="unsupported";
#endif
 int fd=open("/dev/kvm",O_RDWR|O_CLOEXEC);
 std::string result=std::string("JNI loaded; ABI=")+abi;
 if(fd<0){result+="; KVM open errno="+std::to_string(errno);}
 else {int version=ioctl(fd,_IO(0xAE,0x00),0);int error=errno;close(fd);
 result+="; KVM API="+std::to_string(version);
 if(version<0)result+="; ioctl errno="+std::to_string(error);}
 result+="; guest engine PENDING";
 return env->NewStringUTF(result.c_str());
}
