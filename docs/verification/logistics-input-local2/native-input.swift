import Cocoa
let pid = pid_t(CommandLine.arguments[1])!
let action = CommandLine.arguments[2]
guard NSRunningApplication(processIdentifier: pid)?.bundleIdentifier == "local.codex.logistics.inputtest" else { fatalError("Not the isolated test client") }
NSRunningApplication(processIdentifier: pid)!.activate(options: [])
usleep(300000)
guard NSWorkspace.shared.frontmostApplication?.processIdentifier == pid else { fatalError("Test client not focused") }
let base = CGEvent(withDataAllocator:nil,data:try! Data(contentsOf:URL(fileURLWithPath:ProcessInfo.processInfo.environment["LOGI_EVENT_TEMPLATE"] ?? "right-event.bin")) as CFData)!
let windows = CGWindowListCopyWindowInfo(.optionAll, kCGNullWindowID) as! [[String: Any]]
guard windows.contains(where: { ($0[kCGWindowOwnerPID as String] as? Int32) == pid && Int64($0[kCGWindowNumber as String] as? Int ?? -1) == base.getIntegerValueField(CGEventField(rawValue: 51)!) }) else { fatalError("Stale window template") }
func shift(_ down: Bool) {
 let e = CGEvent(keyboardEventSource: nil, virtualKey: 56, keyDown: down)!
 e.type = .flagsChanged; e.flags = down ? .maskShift : []
 e.timestamp = DispatchTime.now().uptimeNanoseconds; e.postToPid(pid)
}
func send(_ e: CGEvent) { e.timestamp = DispatchTime.now().uptimeNanoseconds; e.postToPid(pid) }
let shifted = action != "right" && action != "plain-scroll"
if shifted { shift(true); usleep(UInt32(ProcessInfo.processInfo.environment["LOGI_SHIFT_DELAY_US"] ?? "500000")!) }
if action == "scroll" || action == "plain-scroll" {
 let y = Int64(CommandLine.arguments[3])!
 let x = CommandLine.arguments.count > 4 ? Int64(CommandLine.arguments[4])! : 0
 let e = base.copy()!; e.type = .scrollWheel; e.flags = shifted ? .maskShift : []
 for (f,v): (UInt32,Int64) in [(11,y),(12,x),(88,0),(93,y*65536),(94,x*65536),(96,y*10),(97,x*10)] { e.setIntegerValueField(CGEventField(rawValue:f)!,value:v) }
 send(e)
} else {
 let e=base.copy()!;e.flags=shifted ? .maskShift : [];send(e);usleep(80000);e.type = .rightMouseUp;send(e)
}
usleep(500000)
if shifted {shift(false)}
print("sent",action,"to",pid)
