package df.root;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.telephony.TelephonyManager;

/**
 * Manifest entry point for SIM removal. The runtime receiver in KeepService
 * covers a live service; this one wakes the service when the process is gone.
 */
public class SimReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null
                || !TelephonyManager.ACTION_SIM_STATE_CHANGED.equals(intent.getAction())) {
            return;
        }
        if (!TextParse.simAbsent(intent.getStringExtra("ss"))) {
            return;
        }
        if (!KgWatchdog.enabled(context)) {
            return;
        }
        KeepService.requestKg(context.getApplicationContext(), "sim-absent");
    }
}
