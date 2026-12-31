package com.graciusil.clientproxyx;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.util.Log;

public class ProxyxVpnService extends VpnService {
    public static final String ACTION_START = "com.graciusil.clientproxyx.START";
    public static final String ACTION_STOP = "com.graciusil.clientproxyx.STOP";
    private static final String CHANNEL_ID = "clientproxyx_vpn";
    private static final String TAG = "ProxyxVpnService";
    private ParcelFileDescriptor tunInterface;
    private boolean nativeLoaded = false;

    private native void nativeStartTunnel(int tunFd, String host, int port);
    private native void nativeStopTunnel();

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            System.loadLibrary("clientproxyx_tunnel");
            nativeLoaded = true;
        } catch (UnsatisfiedLinkError e) {
            Log.e(TAG, "Failed to load clientproxyx_tunnel", e);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopVpn();
            stopSelf();
            return START_NOT_STICKY;
        }

        String host = intent != null ? intent.getStringExtra("host") : "";
        int port = intent != null ? intent.getIntExtra("port", 1080) : 1080;
        startForeground(1, buildNotification(host, port));
        establishTun(host, port);
        return START_STICKY;
    }

    private void establishTun(String host, int port) {
        if (tunInterface != null) return;
        try {
            Builder builder = new Builder()
                    .setSession("ClientProxyx")
                    .setMtu(1500)
                    .addAddress("10.0.0.2", 32)
                    .addRoute("0.0.0.0", 0)
                    .addDnsServer("1.1.1.1")
                    .addDnsServer("8.8.8.8");
            try {
                builder.addDisallowedApplication(getPackageName());
            } catch (PackageManager.NameNotFoundException ignored) {
            }
            tunInterface = builder.establish();
            if (tunInterface == null) {
                Log.e(TAG, "builder.establish() returned null");
                return;
            }
            int fd = tunInterface.detachFd();
            tunInterface = null;
            if (nativeLoaded && host != null && !host.isEmpty()) {
                nativeStartTunnel(fd, host, port);
            } else {
                Log.e(TAG, "Native tunnel not loaded or host empty");
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to establish TUN", e);
        }
    }

    private void stopVpn() {
        if (nativeLoaded) {
            try {
                nativeStopTunnel();
            } catch (Throwable ignored) {
            }
        }
        if (tunInterface != null) {
            try {
                tunInterface.close();
            } catch (Exception ignored) {
            }
            tunInterface = null;
        }
        stopForeground(true);
    }

    private Notification buildNotification(String host, int port) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "ClientProxyx VPN", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
            return new Notification.Builder(this, CHANNEL_ID)
                    .setContentTitle("ClientProxyx Active")
                    .setContentText("SOCKS5 -> " + host + ":" + port)
                    .setSmallIcon(android.R.drawable.ic_lock_lock)
                    .build();
        }
        return new Notification.Builder(this)
                .setContentTitle("ClientProxyx Active")
                .setContentText("SOCKS5 -> " + host + ":" + port)
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .build();
    }

    @Override
    public void onDestroy() {
        stopVpn();
        super.onDestroy();
    }
}
