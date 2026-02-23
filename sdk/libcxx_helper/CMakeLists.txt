cmake_minimum_required(VERSION 3.6)

project(opencv_jni_shared)

# Dummy target to bring libc++_shared.so into packages
add_library(opencv_jni_shared SHARED dummy.cpp)

find_library(log-lib log)

target_link_libraries(opencv_jni_shared
    ${log-lib}
    c++_shared
)