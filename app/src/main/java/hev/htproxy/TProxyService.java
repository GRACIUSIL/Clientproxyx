package hev.htproxy;

public class TProxyService {
    public static boolean isLoaded = false;
    public static String loadError = "";

    static {
        try {
            System.loadLibrary("hev-socks5-tunnel");
            isLoaded = true;
        } catch (Throwable t) {
            isLoaded = false;
            loadError = t.getClass().getSimpleName() + ": " + t.getMessage();
        }
    }

    public static native boolean TProxyStartService(String configPath, int fd);
    public static native boolean TProxyStopService();
    public static native boolean TProxyIsRunning();
    public static native long[] TProxyGetStats();
}
