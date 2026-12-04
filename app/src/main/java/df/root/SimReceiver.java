package df.root;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Manifest entry point for SIM removal. The runtime receiver in KeepService
 * covers a live service; this one wakes the service when the process is gone.
 */
public class SimReceiver extends BroadcastReceiver {

    private static final String ACTION_SIM_STATE = "android.intent.action.SIM_STATE_CHANGED";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION_SIM_STATE.equals(intent.getAction())) {
            return;
        }
        if (!TextParse.simAbsent(intent.getStringExtra("ss"))) {
            return;
        }
        if (!KgWatchdog.enabled(context)) {
            return;
        }
        // Race the client: set simPolicyUnlock before its SimStateChangeReceiver
        // evaluates the now-empty tray. Without this, it can lock the TA first.
        android.util.Log.i("dfroot", "kg: sim absent, "
                + KgBroadcast.apply(context.getApplicationContext()).trim());
        KeepService.requestKg(context.getApplicationContext(), "sim-absent");
    }
}
