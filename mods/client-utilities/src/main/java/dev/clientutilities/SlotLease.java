package dev.clientutilities;

/** A manual selection invalidates restoration, even if the user later selects the borrowed slot. */
public final class SlotLease {
    private int original = -1, borrowed = -1;
    public void begin(int from, int to) { original = from; borrowed = to; }
    public boolean owns(int current) { return borrowed >= 0 && current == borrowed; }
    public void abandon() { original = borrowed = -1; }
    public int release(int current) {
        int result = owns(current) ? original : current;
        abandon(); return result;
    }
}
