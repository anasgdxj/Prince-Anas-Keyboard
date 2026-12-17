LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)

LOCAL_MODULE := jni_latinime_pt2_new

LOCAL_C_INCLUDES := \
    $(LOCAL_PATH)/latinime_src/native/src \
    $(LOCAL_PATH)/latinime_src/native/jni

LOCAL_SRC_FILES := \
    latinime_src/native/jni/com_android_inputmethod_keyboard_ProximityInfo.cpp \
    latinime_src/native/jni/com_android_inputmethod_latin_BinaryDictionary.cpp \
    latinime_src/native/jni/jni_common.cpp \
    latinime_src/native/src/bigram_dictionary.cpp \
    latinime_src/native/src/char_utils.cpp \
    latinime_src/native/src/correction.cpp \
    latinime_src/native/src/dictionary.cpp \
    latinime_src/native/src/proximity_info.cpp \
    latinime_src/native/src/unigram_dictionary.cpp

LOCAL_CPPFLAGS += -std=c++14
LOCAL_LDFLAGS += -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384
LOCAL_LDLIBS += -llog

include $(BUILD_SHARED_LIBRARY)
