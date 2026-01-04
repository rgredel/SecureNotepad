cmake_minimum_required(VERSION 3.22.1)

project("securenotepad")

# Ustawienia kompilacji C++17
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Dodaj bibliotekę shared (native-crypto.so)
add_library(
    native-crypto
    SHARED
    native-crypto.cpp
)

# Znajdź bibliotekę log (Android logging)
find_library(
    log-lib
    log
)

# Linkuj z liblog.so
target_link_libraries(
    native-crypto
    ${log-lib}
)

# Optymalizacja dla release build
if(CMAKE_BUILD_TYPE MATCHES Release)
    target_compile_options(native-crypto PRIVATE -O3 -fvisibility=hidden)
endif()

