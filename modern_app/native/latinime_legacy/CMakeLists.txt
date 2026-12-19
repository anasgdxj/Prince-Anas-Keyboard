cmake_minimum_required(VERSION 3.18)
project(prince_anas_legacy_latinime LANGUAGES CXX)
set(CMAKE_CXX_STANDARD 11)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS ON)

if(ANDROID)
    set(LATINIME_NATIVE_ROOT "${CMAKE_CURRENT_LIST_DIR}/upstream/native")
    set(LATINIME_PATCH_ROOT "${CMAKE_CURRENT_LIST_DIR}/source/native")
    add_library(jni_latinime_pt2_new SHARED
        ${LATINIME_PATCH_ROOT}/jni/com_android_inputmethod_keyboard_ProximityInfo.cpp
        ${LATINIME_PATCH_ROOT}/jni/com_android_inputmethod_latin_BinaryDictionary.cpp
        ${LATINIME_NATIVE_ROOT}/jni/jni_common.cpp
        ${LATINIME_NATIVE_ROOT}/src/bigram_dictionary.cpp
        ${LATINIME_NATIVE_ROOT}/src/char_utils.cpp
        ${LATINIME_NATIVE_ROOT}/src/correction.cpp
        ${LATINIME_NATIVE_ROOT}/src/dictionary.cpp
        ${LATINIME_NATIVE_ROOT}/src/proximity_info.cpp
        ${LATINIME_NATIVE_ROOT}/src/unigram_dictionary.cpp
    )
    target_include_directories(jni_latinime_pt2_new PRIVATE
        ${CMAKE_CURRENT_LIST_DIR}
        ${LATINIME_PATCH_ROOT}/jni
        ${LATINIME_NATIVE_ROOT}/jni
        ${LATINIME_NATIVE_ROOT}/src
    )
    target_compile_options(jni_latinime_pt2_new PRIVATE
        -Wno-unused-parameter -Wno-unused-function -Wno-sign-compare
    )
    # Android 15+ devices may use 16 KB pages: ELF LOAD segments must be 16 KB aligned.
    target_link_options(jni_latinime_pt2_new PRIVATE
        -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384 -Wl,-z,relro -Wl,-z,now
    )
else()
    enable_testing()
    find_package(Threads REQUIRED)
    add_executable(handle_registry_test tests/handle_registry_test.cpp)
    target_include_directories(handle_registry_test PRIVATE ${CMAKE_CURRENT_LIST_DIR})
    target_link_libraries(handle_registry_test PRIVATE Threads::Threads)
    add_test(NAME handle_registry_test COMMAND handle_registry_test)

    # Functional engine test against real dictionaries (set PRINCE_TEST_DICTS to a ;-list).
    set(LATINIME_ENGINE_ROOT "${CMAKE_CURRENT_LIST_DIR}/upstream/native/src")
    add_executable(engine_dictionary_test tests/engine_dictionary_test.cpp
        ${LATINIME_ENGINE_ROOT}/bigram_dictionary.cpp ${LATINIME_ENGINE_ROOT}/char_utils.cpp
        ${LATINIME_ENGINE_ROOT}/correction.cpp ${LATINIME_ENGINE_ROOT}/dictionary.cpp
        ${LATINIME_ENGINE_ROOT}/proximity_info.cpp ${LATINIME_ENGINE_ROOT}/unigram_dictionary.cpp)
    target_include_directories(engine_dictionary_test PRIVATE ${LATINIME_ENGINE_ROOT})
    target_compile_options(engine_dictionary_test PRIVATE -w -g -fsanitize=address,undefined)
    target_link_options(engine_dictionary_test PRIVATE -fsanitize=address,undefined)
    if(DEFINED ENV{PRINCE_TEST_DICTS})
        string(REPLACE ":" ";" _dicts "$ENV{PRINCE_TEST_DICTS}")
        add_test(NAME engine_dictionary_test COMMAND engine_dictionary_test ${_dicts})
    endif()
endif()
