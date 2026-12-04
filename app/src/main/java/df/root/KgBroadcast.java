package df.root;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;

/**
 * Client-side cleanup. The decompiled ServiceIntentReceiver handles
 * MANUAL_UNLOCK by clearing its local lock prefs, setting simPolicyUnlock=true,
 * canceling the SIM alarm, sending KNOXGUARD_UNLOCKED and reporting
 * MANUAL_UNLOCK to Samsung; it does not touch the TA.
 *
 * Runner calls this after a real unlockScreen. The SIM force path also calls
 * it when the TA stays Active (2): unlockScreen is a no-op in that state, but
 * simPolicyUnlock=true makes u.c(false) return before it can lock on a missing
 * tray. That is the practical neutralizer for an active enrollment.
 */
final class KgBroadcast {

    private static final String TAG = "dfroot";
    private static final String CLIENT = "com.samsung.android.kgclient";
    private static final String MANUAL_UNLOCK =
            "com.samsung.kgclient.android.intent.action.MANUAL_UNLOCK";
    private static final long THROTTLE_MS = 10000L;
    private static volatile long lastAt;

    private KgBroadcast() {
    }

    /** Returns a log line; never throws. */
    static String apply(Context ctx) {
        if (!KgWatchdog.enabled(ctx)) {
            return "[kg-broadcast] disabled by preference\n";
        }
        long now = SystemClock.elapsedRealtime();
        if (now - lastAt < THROTTLE_MS) {
            return "[kg-broadcast] throttled\n";
        }
        lastAt = now;
        try {
            Intent intent = new Intent(MANUAL_UNLOCK).setPackage(CLIENT);
            ctx.sendBroadcast(intent);
            return "[kg-broadcast] unlock cleanup queued\n";
        } catch (Throwable t) {
            Log.w(TAG, "kg broadcast: " + t);
            return "[kg-broadcast] blocked: " + t + "\n";
        }
    }
}
