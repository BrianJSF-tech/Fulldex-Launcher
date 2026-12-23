cmake_minimum_required(VERSION 3.22.1)
project("fulldex_core")

add_library(fulldex_core SHARED native_core.cpp)

find_library(log-lib log)
target_link_libraries(fulldex_core ${log-lib})
