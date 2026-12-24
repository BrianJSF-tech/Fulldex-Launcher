cmake_minimum_required(VERSION 3.22.1)
project("fulldex_core")

# 1. Nuestro núcleo nativo principal (FullDex Launcher + Shaders + 3DS Bridge)
add_library(fulldex_core SHARED native_core.cpp)
find_library(log-lib log)
target_link_libraries(fulldex_core ${log-lib})

# 2. Núcleo nativo de Nintendo DS (NooDS) integrado en el APK
if(EXISTS "${CMAKE_CURRENT_SOURCE_DIR}/noods/CMakeLists.txt")
    add_subdirectory(noods noods_build)
    # Si NooDS define una librería o target interno, lo enlazamos aquí
    # target_link_libraries(fulldex_core PRIVATE noods_core)
endif()
