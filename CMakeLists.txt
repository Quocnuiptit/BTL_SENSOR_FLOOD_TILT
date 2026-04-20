# CMakeLists.txt tại thư mục gốc
cmake_minimum_required(VERSION 3.16)

# Tự động tìm nạp các thành phần trong thư mục 'components'
set(EXTRA_COMPONENT_DIRS "components")

include($ENV{IDF_PATH}/tools/cmake/project.cmake)
project(flood_earthquake_system)