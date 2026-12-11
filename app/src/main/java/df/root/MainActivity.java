package df.root;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Hosts the Compose UI. The exploit chain is driven by {@link Runner}; this
 * class only attaches the Compose tree. It also publishes its visibility into
 * a device-protected marker file, because the unlock launcher lives in the
 * :chain process and a static flag never crosses the process boundary.
 */
public class MainActivity extends AppCompatActivity {

    private static final long RESTAMP_MS = 20000L;
    private final android.os.Handler handler =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable restamp = new Runnable() {
        @Override
        public void run() {
            KeepService.setUiVisible(MainActivity.this, true);
            handler.postDelayed(this, RESTAMP_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (BootReceiver.isAutoEnabled(this)) {
            KeepService.start(this);
        }
        KeepService.requestExemptions(this);
        DfrootUi.attach(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        KeepService.setUiVisible(this, true);
        handler.postDelayed(restamp, RESTAMP_MS);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(restamp);
        KeepService.setUiVisible(this, false);
        super.onPause();
    }
}
