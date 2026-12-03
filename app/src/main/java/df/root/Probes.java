package df.root;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;

/** Read-only system property access without su and without hidden APIs. */
final class Probes {

    /** Cached SystemProperties.get(String, String); null when the hidden API is blocked. */
    private static final Method GET = findGet();

    private Probes() {
    }

    private static Method findGet() {
        try {
            Method m = Class.forName("android.os.SystemProperties")
                    .getMethod("get", String.class, String.class);
            m.setAccessible(true);
            return m;
        } catch (Throwable ignored) {
            return null;
        }
    }

    static String prop(String name) {
        Stats.getprop();
        Method get = GET;
        if (get != null) {
            try {
                Object value = get.invoke(null, name, "");
                return value == null ? "" : String.valueOf(value).trim();
            } catch (Throwable ignored) {
                // Gray-list change or reflection failure: fall through to getprop.
            }
        }
        return propProcess(name);
    }

    private static String propProcess(String name) {
        Process process = null;
        try {
            process = new ProcessBuilder("getprop", name).redirectErrorStream(true).start();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()));
            String line = reader.readLine();
            reader.close();
            if (process.waitFor(2, TimeUnit.SECONDS)) {
                return line == null ? "" : line.trim();
            }
            process.destroyForcibly();
            return "";
        } catch (Throwable t) {
            return "";
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }

    static int intProp(String name, int fallback) {
        try {
            String value = prop(name);
            return value.isEmpty() ? fallback : Integer.parseInt(value);
        } catch (Throwable t) {
            return fallback;
        }
    }
}
