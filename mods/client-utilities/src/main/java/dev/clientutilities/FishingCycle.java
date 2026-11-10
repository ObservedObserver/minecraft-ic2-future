package dev.clientutilities;

/** Tick-clock decisions, separate from network actions. One action per observed hook transition. */
public final class FishingCycle {
    public enum Action { WAIT, CAST, REEL }
    private int hook = -1;
    private long biteAt = -1, drySince, nextAction, pendingUntil;
    private boolean pending;
    private int pendingHook;
    public void reset(long now, int delay) {
        hook = -1; biteAt = -1; nextAction = now + delay; pending = false;
    }
    public Action tick(long now, int currentHook, boolean biting, boolean inWater, boolean hookedEntity,
                       boolean autoCast, int catchDelay, int castDelay) {
        if (currentHook != hook) { hook = currentHook; drySince = now; biteAt = -1; }
        if (pending) {
            if (currentHook != pendingHook) { pending = false; nextAction = now + castDelay; }
            else if (now < pendingUntil) return Action.WAIT;
            else { pending = false; nextAction = now + castDelay; return Action.WAIT; }
        }
        if (inWater) drySince = now;
        if (now < nextAction) return Action.WAIT;
        Action action = Action.WAIT;
        if (hook == -1) { if (autoCast) action = Action.CAST; }
        else {
            if (biting && biteAt < 0) biteAt = now;
            if (!biting) biteAt = -1;
            if (hookedEntity || (biteAt >= 0 && now - biteAt >= catchDelay)
                || (!inWater && now - drySince >= 200)) action = Action.REEL;
        }
        if (action != Action.WAIT) {
            pending = true; pendingHook = currentHook; pendingUntil = now + 40;
        }
        return action;
    }
}
