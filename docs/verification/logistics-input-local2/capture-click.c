// Test-only: capture one CUA right-click for the isolated test client's native window routing.
#include <ApplicationServices/ApplicationServices.h>
#include <libproc.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
static CGEventRef capture(CGEventTapProxy proxy, CGEventType type, CGEventRef event, void *path) {
    CFDataRef data = CGEventCreateData(NULL, event);
    FILE *out = fopen(path, "wb");
    if (out) { fwrite(CFDataGetBytePtr(data), 1, CFDataGetLength(data), out); fclose(out); }
    CFRelease(data);
    CFRunLoopStop(CFRunLoopGetCurrent());
    return event;
}
int main(int argc, char **argv) {
    if (argc != 3) return 2;
    pid_t pid = atoi(argv[1]); char path[PROC_PIDPATHINFO_MAXSIZE];
    if (proc_pidpath(pid, path, sizeof(path)) <= 0 || !strstr(path, "/Logistics Input Test.app/Contents/MacOS/InputTest")) return 3;
    CFMachPortRef tap = CGEventTapCreateForPid(pid, kCGHeadInsertEventTap, kCGEventTapOptionListenOnly,
        CGEventMaskBit(kCGEventRightMouseDown), capture, argv[2]);
    if (!tap) return 4;
    CFRunLoopSourceRef source = CFMachPortCreateRunLoopSource(NULL, tap, 0);
    CFRunLoopAddSource(CFRunLoopGetCurrent(), source, kCFRunLoopCommonModes);
    CFRunLoopRunInMode(kCFRunLoopDefaultMode, 25, false);
    CFRelease(source); CFRelease(tap); return 0;
}
