cmake_minimum_required(VERSION 3.22.1)
project(clientproxyx_tunnel C)

set(HEV_DIR ${CMAKE_CURRENT_SOURCE_DIR}/third_party/hev-socks5-tunnel)
set(SYS_DIR ${HEV_DIR}/third-party/hev-task-system)
set(LWIP_DIR ${HEV_DIR}/third-party/lwip)
set(YAML_DIR ${HEV_DIR}/third-party/yaml)

if(NOT EXISTS "${HEV_DIR}/src")
    message(FATAL_ERROR "hev-socks5-tunnel source not found at ${HEV_DIR}")
endif()

file(GLOB HEV_SRCS "${HEV_DIR}/src/*.c")
list(FILTER HEV_SRCS EXCLUDE REGEX "main\.c$")

file(GLOB_RECURSE SYS_SRCS "${SYS_DIR}/src/*.c")
file(GLOB_RECURSE LWIP_CORE_SRCS "${LWIP_DIR}/src/core/*.c")
file(GLOB_RECURSE YAML_SRCS "${YAML_DIR}/src/*.c")

add_library(clientproxyx_tunnel SHARED
    ${HEV_SRCS}
    ${SYS_SRCS}
    ${LWIP_CORE_SRCS}
    ${YAML_SRCS}
)

target_include_directories(clientproxyx_tunnel PRIVATE
    ${HEV_DIR}/src
    ${SYS_DIR}/src
    ${SYS_DIR}/include
    ${LWIP_DIR}/src/include
    ${LWIP_DIR}/src/include/posix
    ${YAML_DIR}/include
)

target_compile_definitions(clientproxyx_tunnel PRIVATE
    ENABLE_UDP=1
    YAML_DECLARE_STATIC
)

find_library(log-lib log)
target_link_libraries(clientproxyx_tunnel ${log-lib} m)
