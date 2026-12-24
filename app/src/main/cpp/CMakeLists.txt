cmake_minimum_required(VERSION 3.22.1)
project(mcdroid_native LANGUAGES CXX)

add_library(mcdroid_native SHARED native-lib.cpp)

find_library(log-lib log)
target_link_libraries(mcdroid_native ${log-lib})
