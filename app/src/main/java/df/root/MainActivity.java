package df.root;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Hosts the Compose UI. The exploit chain is driven by {@link Runner}; this
 * class only attaches the Compose tree. It also publishes whether the activity
 * is currently visible so the keep service does not relaunch it on unlock when
 * the user is already looking at it.
 */
public class MainActivity extends AppCompatActivity {

    private static volatile boolean visible;

    static boolean isVisible() {
        return visible;
    }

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
        visible = true;
    }

    @Override
    protected void onPause() {
        visible = false;
        super.onPause();
    }
}
