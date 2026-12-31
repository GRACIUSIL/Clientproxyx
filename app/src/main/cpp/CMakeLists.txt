cmake_minimum_required(VERSION 3.22.1)
project(clientproxyx_tunnel C)

set(HEV_DIR ${CMAKE_CURRENT_SOURCE_DIR}/third_party/hev-socks5-tunnel)

if(NOT EXISTS "${HEV_DIR}/src")
    message(FATAL_ERROR "hev-socks5-tunnel source not found at ${HEV_DIR}")
endif()

file(GLOB HEV_SRCS "${HEV_DIR}/src/*.c")
list(FILTER HEV_SRCS EXCLUDE REGEX "main\.c$")

file(GLOB_RECURSE LWIP_SRCS "${HEV_DIR}/third-party/lwip/src/core/*.c")
file(GLOB_RECURSE YAML_SRCS "${HEV_DIR}/third-party/yaml/src/*.c")

add_library(clientproxyx_tunnel SHARED
    bridge.c
    ${HEV_SRCS}
    ${LWIP_SRCS}
    ${YAML_SRCS}
)

target_include_directories(clientproxyx_tunnel PRIVATE
    ${HEV_DIR}/src
    ${HEV_DIR}/third-party/lwip/src/include
    ${HEV_DIR}/third-party/yaml/include
)

target_compile_definitions(clientproxyx_tunnel PRIVATE
    ENABLE_UDP=1
    YAML_DECLARE_STATIC
)

find_library(log-lib log)
target_link_libraries(clientproxyx_tunnel ${log-lib} m)
