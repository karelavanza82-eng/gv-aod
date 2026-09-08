import com.gv.afterglow.LockSession;

/** Run with the commands in VERIFICATION.md; no Android runtime required. */
public final class LockSessionTest {
    private static void expect(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        LockSession s = new LockSession();
        expect(!s.shouldShow(true, true, false), "Enabling from editor must not cover it");
        s.screenOff();
        expect(!s.shouldShow(true, false, false), "Wait until keyguard is showing");
        expect(s.shouldShow(true, true, false), "Lock should show the design");
        expect(!s.shouldShow(false, true, false), "Disabled must never show");
        expect(!s.shouldShow(true, true, true), "Pocket must prevent wake");
        s.dismiss();
        expect(!s.shouldShow(true, true, false), "Tap must reveal keyguard for the rest of this cycle");
        s.unlocked();
        expect(!s.shouldShow(true, false, false), "Unlock must leave other apps usable");
        s.screenOff();
        expect(s.shouldShow(true, true, false), "Next lock must re-arm");
        s.sleep(); s.screenOff();
        expect(!s.shouldShow(true, true, false), "Timeout-generated screen off must not wake again");
        s.screenOff();
        expect(s.shouldShow(true, true, false), "Next real lock after timeout must re-arm");
        s.sleep(); s.unlocked(); s.screenOff();
        expect(s.shouldShow(true, true, false), "Unlock during timeout must clear internal-sleep state");
        s.sleep(); s.sleepFailed(); s.screenOff();
        expect(s.shouldShow(true, true, false), "Rejected system lock must not swallow the next real lock");
        System.out.println("LockSession: 12 assertions passed");
    }
}
