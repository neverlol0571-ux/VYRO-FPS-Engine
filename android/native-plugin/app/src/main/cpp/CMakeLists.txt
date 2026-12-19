cmake_minimum_required(VERSION 3.22.1)
project(vnae_jni LANGUAGES CXX)

if(NOT DEFINED ONNXRUNTIME_INCLUDE_DIR OR
   NOT EXISTS "${ONNXRUNTIME_INCLUDE_DIR}/onnxruntime_c_api.h")
    message(FATAL_ERROR
        "Pinned ONNX Runtime C API headers were not extracted before CMake configuration")
endif()

add_library(vnae_jni SHARED vnae_jni.cpp)
target_include_directories(vnae_jni PRIVATE "${ONNXRUNTIME_INCLUDE_DIR}")
target_compile_features(vnae_jni PRIVATE cxx_std_17)
target_compile_options(vnae_jni PRIVATE -Wall -Wextra -Werror)
target_link_options(vnae_jni PRIVATE "-Wl,--no-undefined")
target_link_libraries(vnae_jni PRIVATE ${CMAKE_DL_LIBS})
