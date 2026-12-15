/*
 * Native macOS Mach-O launcher for TuxGuitar (Haoke Optimized Edition).
 * Loads the bundled Eclipse Temurin JRE's libjli.dylib in-process via JLI_Launch
 * so that macOS LaunchServices, NSBundle, Dock icon, localized menu bar name,
 * OpenDoc AppleEvents, and strict Apple codesign verification all bind directly
 * to the main .app bundle.
 */
#include <CoreFoundation/CoreFoundation.h>
#include <dlfcn.h>
#include <limits.h>
#include <mach-o/dyld.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>

typedef int (*JLI_Launch_t)(
    int argc, char **argv,
    int jargc, const char **jargv,
    int appclassc, const char **appclassv,
    const char *fullversion,
    const char *dotversion,
    const char *pname,
    const char *lname,
    uint8_t javaargs,
    uint8_t cpwildcard,
    uint8_t javaw,
    int32_t ergo
);

static const char *detect_theme(void) {
    CFPropertyListRef val = CFPreferencesCopyAppValue(
        CFSTR("AppleInterfaceStyle"), kCFPreferencesAnyApplication);
    const char *theme = "light";
    if (val != NULL) {
        if (CFGetTypeID(val) == CFStringGetTypeID()) {
            if (CFStringCompare((CFStringRef)val, CFSTR("Dark"),
                                kCFCompareCaseInsensitive) == kCFCompareEqualTo) {
                theme = "dark";
            }
        }
        CFRelease(val);
    }
    return theme;
}

int main(int argc, char *argv[]) {
    char raw_path[PATH_MAX];
    uint32_t size = sizeof(raw_path);
    if (_NSGetExecutablePath(raw_path, &size) != 0) {
        fprintf(stderr, "TuxGuitar: failed to resolve executable path\n");
        return 1;
    }
    char resolved[PATH_MAX];
    if (!realpath(raw_path, resolved)) {
        fprintf(stderr, "TuxGuitar: failed to canonicalize executable path\n");
        return 1;
    }

    char contents_dir[PATH_MAX];
    strncpy(contents_dir, resolved, sizeof(contents_dir) - 1);
    contents_dir[sizeof(contents_dir) - 1] = '\0';
    /* Strip /<exe> -> .../Contents/MacOS */
    char *slash = strrchr(contents_dir, '/');
    if (!slash) return 1;
    *slash = '\0';
    /* Strip /MacOS -> .../Contents */
    slash = strrchr(contents_dir, '/');
    if (!slash) return 1;
    *slash = '\0';

    /* Canonicalize any existing relative CLI file paths before chdir() */
    char **resolved_args = calloc((size_t)(argc + 1), sizeof(char *));
    if (!resolved_args) return 1;
    int extra_count = 0;
    for (int i = 1; i < argc; i++) {
        if (strncmp(argv[i], "-psn_", 5) == 0) {
            continue;
        }
        struct stat st;
        if (argv[i][0] != '-' && argv[i][0] != '/' && stat(argv[i], &st) == 0) {
            char abs_arg[PATH_MAX];
            if (realpath(argv[i], abs_arg) != NULL) {
                resolved_args[extra_count++] = strdup(abs_arg);
                continue;
            }
        }
        resolved_args[extra_count++] = argv[i];
    }

    char jli_path[PATH_MAX];
    char app_dir[PATH_MAX];
    char cp_buf[PATH_MAX * 4];
    char ld_buf[PATH_MAX * 2];
    char home_prop[PATH_MAX + 64];
    char lib_prop[PATH_MAX + 64];
    char theme_prop[64];

    snprintf(jli_path, sizeof(jli_path),
             "%s/PlugIns/temurin-21.jre/Contents/Home/lib/libjli.dylib",
             contents_dir);
    snprintf(app_dir, sizeof(app_dir), "%s/Resources/app", contents_dir);

    if (chdir(app_dir) != 0) {
        perror("TuxGuitar: chdir app_dir");
        return 1;
    }

    const char *old_cp = getenv("CLASSPATH");
    if (old_cp && old_cp[0] != '\0') {
        snprintf(cp_buf, sizeof(cp_buf), "%s:%s/lib/*:%s/share/:%s/dist/",
                 old_cp, app_dir, app_dir, app_dir);
    } else {
        snprintf(cp_buf, sizeof(cp_buf), "%s/lib/*:%s/share/:%s/dist/",
                 app_dir, app_dir, app_dir);
    }
    setenv("CLASSPATH", cp_buf, 1);

    const char *old_ld = getenv("LD_LIBRARY_PATH");
    if (old_ld && old_ld[0] != '\0') {
        snprintf(ld_buf, sizeof(ld_buf), "%s:%s/lib/", old_ld, app_dir);
    } else {
        snprintf(ld_buf, sizeof(ld_buf), "%s/lib/", app_dir);
    }
    setenv("LD_LIBRARY_PATH", ld_buf, 1);

    snprintf(home_prop, sizeof(home_prop), "-Dtuxguitar.home.path=%s", app_dir);
    snprintf(lib_prop, sizeof(lib_prop), "-Djava.library.path=%s", ld_buf);
    snprintf(theme_prop, sizeof(theme_prop), "-Dtuxguitar.theme=%s", detect_theme());

    void *handle = dlopen(jli_path, RTLD_NOW | RTLD_GLOBAL);
    if (!handle) {
        fprintf(stderr, "TuxGuitar: dlopen(%s) failed: %s\n", jli_path, dlerror());
        return 1;
    }
    JLI_Launch_t jli_launch = (JLI_Launch_t)dlsym(handle, "JLI_Launch");
    if (!jli_launch) {
        fprintf(stderr, "TuxGuitar: dlsym(JLI_Launch) failed: %s\n", dlerror());
        return 1;
    }

    char **launch_argv = calloc((size_t)(extra_count + 16), sizeof(char *));
    if (!launch_argv) return 1;
    int idx = 0;
    launch_argv[idx++] = resolved;
    launch_argv[idx++] = "-XstartOnFirstThread";
    launch_argv[idx++] = "-Djava.net.useSystemProxies=true";
    launch_argv[idx++] = "-cp";
    launch_argv[idx++] = cp_buf;
    launch_argv[idx++] = home_prop;
    launch_argv[idx++] = "-Dtuxguitar.share.path=share";
    launch_argv[idx++] = lib_prop;
    launch_argv[idx++] = theme_prop;
    launch_argv[idx++] = "app.tuxguitar.app.TGMainSingleton";
    for (int i = 0; i < extra_count; i++) {
        launch_argv[idx++] = resolved_args[i];
    }
    launch_argv[idx] = NULL;

    return jli_launch(
        idx, launch_argv,
        0, NULL,
        0, NULL,
        "21",
        "21",
        "TuxGuitar",
        "TuxGuitar",
        0, /* javaargs */
        1, /* cpwildcard */
        0, /* javaw */
        0  /* ergo */
    );
}
