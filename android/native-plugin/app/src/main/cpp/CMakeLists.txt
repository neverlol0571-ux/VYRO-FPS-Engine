cmake_minimum_required(VERSION 3.22.1)
project(vnae_jni LANGUAGES CXX)

add_library(vnae_jni SHARED vnae_jni.cpp)
target_compile_features(vnae_jni PRIVATE cxx_std_17)
target_compile_options(vnae_jni PRIVATE -Wall -Wextra -Werror)
target_link_options(vnae_jni PRIVATE "-Wl,--no-undefined")
target_link_libraries(vnae_jni PRIVATE ${CMAKE_DL_LIBS})
