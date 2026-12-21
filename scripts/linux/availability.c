/* What @available and __builtin_available call. Xcode has it in clang's runtime library for iOS, which Linux toolchains lack. */
#include <stdbool.h>
#include <stdint.h>

typedef struct { uint32_t platform, version; } build_version;
extern bool _availability_version_check(uint32_t count, build_version *versions);      /* libSystem, iOS 13 */

int32_t __isPlatformVersionAtLeast(uint32_t platform, uint32_t major, uint32_t minor, uint32_t patch) {
    build_version v = { platform, major << 16 | (minor & 0xff) << 8 | (patch & 0xff) };
    return _availability_version_check(1, &v);
}

int32_t __isOSVersionAtLeast(int32_t major, int32_t minor, int32_t patch) {
    return __isPlatformVersionAtLeast(2 /* PLATFORM_IOS */, (uint32_t)major, (uint32_t)minor, (uint32_t)patch);
}
