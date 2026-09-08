package com.gv.afterglow;

/** Screen-cycle policy, independent of Android so unlock/dismiss races can be tested. */
public final class LockSession {
    private boolean armed, dismissed, internalSleep;
    public void screenOff() {
        if (internalSleep) { internalSleep = false; return; }
        armed = true; dismissed = false;
    }
    public void dismiss() { dismissed = true; }
    public void sleep() { dismissed = true; internalSleep = true; }
    public void sleepFailed() { internalSleep = false; }
    public void unlocked() { armed = false; dismissed = true; internalSleep = false; }
    public boolean shouldShow(boolean enabled, boolean locked, boolean pocket) {
        return enabled && locked && armed && !dismissed && !pocket;
    }
}
