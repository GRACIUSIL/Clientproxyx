package hev.socks5.tunnel;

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

    public static native void TProxyStartService(String configPath, int fd);
    public static native void TProxyStopService();
    public static native long[] TProxyGetStats();
}
