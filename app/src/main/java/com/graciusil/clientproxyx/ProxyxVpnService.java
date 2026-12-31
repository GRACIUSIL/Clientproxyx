package com.graciusil.clientproxyx;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;

import java.io.IOException;

public class ProxyxVpnService extends VpnService {
    public static final String ACTION_START = "com.graciusil.clientproxyx.START";
    public static final String ACTION_STOP = "com.graciusil.clientproxyx.STOP";
    private static final String CHANNEL_ID = "clientproxyx_vpn";
    private ParcelFileDescriptor tunInterface;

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
        Builder builder = new Builder()
                .setSession("ClientProxyx")
                .setMtu(1500)
                .addAddress("10.0.0.2", 32)
                .addRoute("0.0.0.0", 0);
        tunInterface = builder.establish();
        // TODO: Attach native tun2socks (e.g., hev-socks5-tunnel) to tunInterface.getFd()
        // targeting SOCKS5 server host:port
    }

    private void stopVpn() {
        if (tunInterface != null) {
            try {
                tunInterface.close();
            } catch (IOException ignored) {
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
