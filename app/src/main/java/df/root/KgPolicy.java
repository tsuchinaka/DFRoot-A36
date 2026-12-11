package df.root;

import android.content.Context;

import java.io.File;
import java.io.RandomAccessFile;

/**
 * Read/write access to the Knox Guard client's own flag that matters most for
 * SIM neutrality: `simPolicyUnlock` in the kgclient's shared preferences.
 *
 * The flag is what the client's SimProcessor checks before it re-applies a
 * SIM-control policy. A MANUAL_UNLOCK broadcast is asynchronous: the flag only
 * flips after the client's worker processes the event. Root can read and write
 * the same file directly, so DFRoot can verify the flag instead of trusting
 * that the broadcast landed, and rewrite it when the client flips it back after
 * a policy fetch or self-update.
 *
 * Everything here is best-effort: unreadable prefs (CE storage before unlock,
 * SELinux variant, permissions) simply report empty and the broadcast path
 * remains the source of truth.
 */
final class KgPolicy {

    private static final String CLIENT = "com.samsung.android.kgclient";
    private static final String FILE = "KG_shared_pref.xml";

    private KgPolicy() {
    }

    static String xml(Context ctx) {
        try {
            File dir = new File("/data/data/" + CLIENT + "/shared_prefs");
            File[] files = dir.listFiles();
            if (files == null) {
                return "";
            }
            for (File f : files) {
                if (!FILE.equals(f.getName()) || !f.isFile()) {
                    continue;
                }
                try (RandomAccessFile raf = new RandomAccessFile(f, "r")) {
                    long size = Math.min(raf.length(), 1 << 20);
                    byte[] buf = new byte[(int) size];
                    raf.readFully(buf);
                    return new String(buf, java.nio.charset.StandardCharsets.UTF_8);
                }
            }
        } catch (Throwable ignored) {
        }
        return "";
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
     * file permissions. Only used when the client file is readable and the
     * flag is false while the TA is unlocked; the broadcast stays the primary
     * path. Returns true when the file now reports the flag.
     */
    static boolean setPolicyUnlocked(Context ctx) {
        try {
            File[] files = new File("/data/data/" + CLIENT + "/shared_prefs").listFiles();
            if (files == null) {
                return false;
            }
            for (File f : files) {
                if (!FILE.equals(f.getName()) || !f.isFile()) {
                    continue;
                }
                try (RandomAccessFile raf = new RandomAccessFile(f, "rw")) {
                    long size = raf.length();
                    if (size <= 0 || size > (1 << 20)) {
                        continue;
                    }
                    byte[] buf = new byte[(int) size];
                    raf.readFully(buf);
                    String xml = new String(buf, java.nio.charset.StandardCharsets.UTF_8);
                    if (TextParse.simPolicyUnlocked(xml)) {
                        return true;
                    }
                    String needle = "name=\"simPolicyUnlock\"";
                    int at = xml.indexOf(needle);
                    if (at < 0) {
                        continue;
                    }
                    // Android writes booleans as name=... value="...", but the
                    // attribute order is not contractual, so scan both ways.
                    int valAt = xml.indexOf("value=\"", at + needle.length());
                    int valEnd = valAt >= 0 ? xml.indexOf('"', valAt + 7) : -1;
                    if (valAt < 0 || valEnd < 0 || valEnd - valAt > 16) {
                        valAt = xml.lastIndexOf("value=\"", at);
                        valEnd = valAt >= 0 ? xml.indexOf('"', valAt + 7) : -1;
                        if (valAt < 0 || valEnd < 0 || valEnd - valAt > 16
                                || valEnd > at) {
                            continue;
                        }
                    }
                    if ("true".equals(xml.substring(valAt + 7, valEnd))) {
                        return true;
                    }
                    String patched = xml.substring(0, valAt + 7) + "true\"" + xml.substring(valEnd + 1);
                    byte[] patchedBytes = patched.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    raf.seek(0);
                    raf.write(patchedBytes);
                    raf.setLength(patchedBytes.length);
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }
}
