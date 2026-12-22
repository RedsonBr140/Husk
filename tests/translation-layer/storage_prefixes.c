/* SPDX-License-Identifier: GPL-2.0-or-later */
/* macOS: see run_storage_prefixes.sh. Storage prefixes through the production path resolver: an app's phone storage (/sdcard) is
 * its root prefix, other prefixes are mounted at /sdcard/<name>, and its Android/data and Android/obb stay its own. */
#include <assert.h>
#include <limits.h>
#include <stdarg.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>
void tl_set_data_dir(const char *);
void tl_set_shared_storage(const char *);
void tl_add_storage_mount(const char *, const char *);
void tl_shared_storage_adopt(const char *);
const char *tl_path_resolve(const char *, char *, size_t);
/* what the resolver calls from the rest of the layer */
void tl_log_line(const char *fmt, ...) { va_list ap; va_start(ap, fmt); vfprintf(stderr, fmt, ap); fputc('\n', stderr); va_end(ap); }
const char *tl_ld_main_apk(void) { return NULL; }

static int failures;
static void check(const char *path, const char *expected) {
    char buf[2048]; const char *actual = tl_path_resolve(path, buf, sizeof(buf));
    if (strcmp(actual, expected)) { fprintf(stderr, "FAIL %s -> %s, expected %s\n", path, actual, expected); failures++; }
}
static char *join(const char *a, const char *b) { char *s; assert(asprintf(&s, "%s%s", a, b) > 0); return s; }
static void touch(const char *p) { FILE *f = fopen(p, "wb"); assert(f); fclose(f); }
static int exists(const char *p) { struct stat st; return stat(p, &st) == 0; }

int main(void) {
    char tmp[] = "/tmp/husk-prefixes-XXXXXX", root[PATH_MAX];
    assert(mkdtemp(tmp) && realpath(tmp, root));
    char *data = join(root, "/data"), *prefix = join(root, "/Prefixes/Default"), *saves = join(root, "/Prefixes/Saves");
    assert(!mkdir(data, 0755) && !mkdir(join(root, "/Prefixes"), 0755) && !mkdir(prefix, 0755));
    assert(!mkdir(join(data, "/sdcard"), 0755));
    tl_set_data_dir(data);
    tl_set_shared_storage(prefix);
    /* a prefix has an Android folder at its top, as a phone's storage has */
    assert(exists(join(prefix, "/Android/data")) && exists(join(prefix, "/Android/obb")));

    /* /sdcard and /storage/emulated/0 are the root prefix */
    check("/sdcard/Download/a.zip", join(prefix, "/Download/a.zip"));
    check("/storage/emulated/0/Download/a.zip", join(prefix, "/Download/a.zip"));
    check("/sdcard/Android/data/pkg/files/x", join(data, "/sdcard/Android/data/pkg/files/x"));
    check("/sdcard/Android/obb/pkg/main.1.pkg.obb", join(data, "/sdcard/Android/obb/pkg/main.1.pkg.obb"));
    /* out of an app's own folder by "..": the prefix, not the private folder */
    check("/sdcard/Android/data/pkg/files/../../../../Documents/f", join(prefix, "/Documents/f"));

    /* a mounted prefix: under /sdcard/<name>, with an empty folder by that name in the root prefix as its mount point */
    tl_add_storage_mount("Saves", saves);
    assert(exists(join(prefix, "/Saves")) && exists(saves));
    check("/sdcard/Saves", saves);
    check("/sdcard/Saves/slot1.dat", join(saves, "/slot1.dat"));
    check("/storage/emulated/0/Saves/slot1.dat", join(saves, "/slot1.dat"));
    check("/sdcard/SavesOld/x", join(prefix, "/SavesOld/x"));
    /* no prefix can be mounted over Android */
    tl_add_storage_mount("Android", join(root, "/Prefixes/Other"));
    check("/sdcard/Android/data/pkg/x", join(data, "/sdcard/Android/data/pkg/x"));

    /* what an app already keeps in its private copy is still found there until it is adopted */
    touch(join(data, "/sdcard/old.txt"));
    check("/sdcard/old.txt", join(data, "/sdcard/old.txt"));

    /* adopting moves the private copy into the prefix (a name already there gets " (2)"); its Android folder stays */
    touch(join(prefix, "/old.txt"));
    assert(!mkdir(join(data, "/sdcard/Android"), 0755) && !mkdir(join(data, "/sdcard/Android/data"), 0755));
    tl_shared_storage_adopt(join(data, "/sdcard"));
    if (exists(join(data, "/sdcard/old.txt")) || !exists(join(prefix, "/old.txt (2)"))) { fprintf(stderr, "FAIL adopt: old.txt was not moved to old.txt (2)\n"); failures++; }
    if (!exists(join(data, "/sdcard/Android/data"))) { fprintf(stderr, "FAIL adopt: the app's Android folder moved\n"); failures++; }

    /* the app's storage by its real path, as Java apps are told it, is the prefix both ways */
    check(join(data, "/sdcard/Documents/a"), join(prefix, "/Documents/a"));
    check(join(data, "/sdcard/Saves/slot2.dat"), join(saves, "/slot2.dat"));
    check(join(data, "/sdcard/Android/data/pkg/y"), join(data, "/sdcard/Android/data/pkg/y"));
    /* and by Android's name for the app's folder (a Ren'Py game finds Documents/<developer>/<package> that way) */
    check("/data/user/0/pkg/sdcard/Documents/dev/pkg/game", join(prefix, "/Documents/dev/pkg/game"));
    check("/data/user/0/pkg/files/save", join(data, "/files/save"));
    check("/data/data/pkg/sdcard/Saves/slot3.dat", join(saves, "/slot3.dat"));

    if (failures) { fprintf(stderr, "%d FAILED\n", failures); return 1; }
    puts("PASS: root prefix, mounted prefixes, private Android/data and obb, '..', adoption, the app's real and Android names");
}
