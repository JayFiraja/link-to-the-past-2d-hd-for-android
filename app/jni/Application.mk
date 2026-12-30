
# Uncomment this if you're using STL in your project
# You can find more information here:
# https://developer.android.com/ndk/guides/cpp-support
APP_STL := c++_shared

APP_ABI := arm64-v8a

# Min runtime API level
APP_PLATFORM=android-24

# Build both 4 KiB and 16 KiB Android-compatible native libraries.
APP_SUPPORT_FLEXIBLE_PAGE_SIZES := true
APP_LDFLAGS += -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384
