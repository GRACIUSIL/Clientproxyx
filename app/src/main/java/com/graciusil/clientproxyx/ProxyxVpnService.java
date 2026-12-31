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
import hev.htproxy.TProxyService;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class ProxyxVpnService extends VpnService {
    public static final String ACTION_START = "com.graciusil.clientproxyx.START";
    public static final String ACTION_STOP = "com.graciusil.clientproxyx.STOP";
    public static final String ACTION_LOG = "com.graciusil.clientproxyx.LOG";
    private static final String CHANNEL_ID = "clientproxyx_vpn";
    private static final String TAG = "ProxyxVpnService";
    private ParcelFileDescriptor tunInterface;

    private void emitLog(String msg) {
        Log.i(TAG, msg);
        Intent i = new Intent(ACTION_LOG);
        i.setPackage(getPackageName());
        i.putExtra("msg", msg);
        sendBroadcast(i);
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

        if (!TProxyService.isLoaded) {
            emitLog("NATIVE ERR: " + TProxyService.loadError);
            return START_NOT_STICKY;
        }

        establishTun(host, port);
        return START_STICKY;
    }

    private void establishTun(String host, int port) {
        if (tunInterface != null) {
            emitLog("TUN already active");
            return;
        }
        try {
            Builder builder = new Builder()
                    .setSession("ClientProxyx")
                    .setMtu(1400)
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
                emitLog("ERR: builder.establish() returned null");
                return;
            }

            File cfgFile = new File(getCacheDir(), "tproxy.conf");
            String cfg = "tunnel:\n"
                    + "  mtu: 1400\n"
                    + "  multi-queue: false\n"
                    + "  ipv4: 10.0.0.2\n"
                    + "socks5:\n"
                    + "  port: " + port + "\n"
                    + "  address: " + host + "\n"
                    + "  udp: 'udp'\n"
                    + "mapdns:\n"
                    + "  address: 198.18.0.1\n"
                    + "  port: 53\n"
                    + "  network: 198.18.0.0\n"
                    + "  netmask: 255.254.0.0\n"
                    + "  cache-size: 10000\n"
                    + "misc:\n"
                    + "  log-level: debug\n";
            try (FileOutputStream fos = new FileOutputStream(cfgFile)) {
                fos.write(cfg.getBytes(StandardCharsets.UTF_8));
            }

            final int fd = tunInterface.getFd();
            final String cfgPath = cfgFile.getAbsolutePath();
            emitLog("TUN OK fd=" + fd + " -> " + host + ":" + port);

            new Thread(() -> {
                try {
                    TProxyService.TProxyStartService(cfgPath, fd);
                    emitLog("TProxy exited");
                } catch (Throwable t) {
                    emitLog("ERR: " + t.getClass().getSimpleName() + ": " + t.getMessage());
                }
            }).start();
        } catch (Exception e) {
            emitLog("ERR TUN: " + e.getMessage());
        }
    }

    private void stopVpn() {
        if (TProxyService.isLoaded) {
            try {
                TProxyService.TProxyStopService();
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
        emitLog("Stopped");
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
