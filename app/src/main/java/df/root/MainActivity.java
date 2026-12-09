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
    }

    @Override
    protected void onPause() {
        KeepService.setUiVisible(this, false);
        super.onPause();
    }
}
