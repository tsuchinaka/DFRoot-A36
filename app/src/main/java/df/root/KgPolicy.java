package df.root;

import android.content.Context;

/**
 * Access to the Knox Guard client's own flag that matters most for SIM
 * neutrality: `simPolicyUnlock` in the kgclient's shared preferences.
 *
 * The flag is what the client's SimProcessor checks before it re-applies a
 * SIM-control policy. A MANUAL_UNLOCK broadcast is asynchronous: the flag only
 * flips after the client's worker processes the event. With root, DFRoot can
 * read and write the same file directly, so it can verify the flag instead of
 * trusting that the broadcast landed, and rewrite it when the client flips it
 * back after a policy fetch or self-update.
 *
 * The client prefs live in another app's private storage, so every access goes
 * through `su`; the app process itself has no permission and never will.
 */
final class KgPolicy {

    private static final String PREFS =
            "/data/data/com.samsung.android.kgclient/shared_prefs/KG_shared_pref.xml";
    /** The prefs XML is over 16 KB and the flags sit near the end. */
    private static final int XML_CAP = 512 * 1024;

    private KgPolicy() {
    }

    /**
     * Raw client prefs XML, or empty when su is dead or the file is missing.
     * --mount-master is mandatory: the app runs in its own per-app mount
     * namespace, where another app's /data/data directory is not visible.
     * Plain `su -c` inherits that namespace and reads nothing.
     */
    static String xml(Context ctx) {
        String out = Runner.runAndReadCapped(10L, XML_CAP,
                "su", "--mount-master", "-c", "cat " + PREFS + " 2>/dev/null");
        return out == null ? "" : out;
    }

    /** True when the client's file reports simPolicyUnlock=true. */
    static boolean policyUnlocked(Context ctx) {
        return TextParse.simPolicyUnlocked(xml(ctx));
    }

    /** Last client lock/unlock status from the same file, or empty. */
    static String lockState(Context ctx) {
        return TextParse.simLockState(xml(ctx));
    }

    /**
     * Force simPolicyUnlock=true in place, preserving every other pref and the
     * file permissions. Returns true only when the file reads back true.
     */
    static boolean setPolicyUnlocked(Context ctx) {
        if (TextParse.simPolicyUnlocked(xml(ctx))) {
            return true;
        }
        String script = ""
                + "P='" + PREFS + "'\n"
                + "[ -r \"$P\" ] || exit 1\n"
                + "owner=$(stat -c '%u:%g' \"$P\" 2>/dev/null)\n"
                + "sed 's/\\(name=\"simPolicyUnlock\"[^>]*value=\\)\"false\"/\\1\"true\"/' \"$P\" > \"$P.tmp\" 2>/dev/null\n"
                + "[ -s \"$P.tmp\" ] || { rm -f \"$P.tmp\"; exit 1; }\n"
                + "mv \"$P.tmp\" \"$P\" 2>/dev/null || { rm -f \"$P.tmp\"; exit 1; }\n"
                + "[ -n \"$owner\" ] && chown \"$owner\" \"$P\" 2>/dev/null\n"
                + "chmod 660 \"$P\" 2>/dev/null\n"
                + "grep -q 'name=\"simPolicyUnlock\" value=\"true\"' \"$P\" && echo OK\n";
        String out = Runner.suScript(20L, script);
        return out != null && out.contains("OK");
    }
}
