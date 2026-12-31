package com.graciusil.clientproxyx;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.DhcpInfo;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.net.VpnService;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.Inet4Address;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int REQ_VPN = 1001;
    private static final String PREFS = "clientproxyx_prefs";
    private EditText etHost;
    private EditText etPort;
    private TextView tvStatus;
    private TextView tvLog;
    private Button btnToggle;
    private boolean isConnected = false;

    private final BroadcastReceiver logReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String msg = intent.getStringExtra("msg");
            if (msg != null && tvLog != null) {
                String prev = tvLog.getText().toString();
                String next = prev + "\n" + msg;
                if (next.length() > 700) next = next.substring(next.length() - 700);
                tvLog.setText(next);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final File crashFile = new File(getCacheDir(), "last_crash.txt");
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                StringWriter sw = new StringWriter();
                e.printStackTrace(new PrintWriter(sw));
                String text = "CRASH [" + t.getName() + "]:\n" + sw.toString();
                if (text.length() > 650) text = text.substring(0, 650);
                try (FileOutputStream fos = new FileOutputStream(crashFile)) {
                    fos.write(text.getBytes(StandardCharsets.UTF_8));
                }
            } catch (Throwable ignored) {}
            android.os.Process.killProcess(android.os.Process.myPid());
            System.exit(1);
        });

        setContentView(R.layout.activity_main);

        etHost = findViewById(R.id.etHost);
        etPort = findViewById(R.id.etPort);
        tvStatus = findViewById(R.id.tvStatus);
        tvLog = findViewById(R.id.tvLog);
        btnToggle = findViewById(R.id.btnToggle);
        Button btnAutoDetect = findViewById(R.id.btnAutoDetect);
        Button btnSave = findViewById(R.id.btnSave);

        if (crashFile.exists()) {
            try (FileInputStream fis = new FileInputStream(crashFile)) {
                byte[] buf = new byte[(int) Math.min(crashFile.length(), 700)];
                int n = fis.read(buf);
                if (n > 0) tvLog.setText(new String(buf, 0, n, StandardCharsets.UTF_8));
                crashFile.delete();
            } catch (Throwable ignored) {}
        }

        IntentFilter f = new IntentFilter(ProxyxVpnService.ACTION_LOG);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(logReceiver, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(logReceiver, f);
        }

        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        String savedHost = sp.getString("host", "");
        String savedPort = sp.getString("port", "1080");

        if (savedHost.isEmpty()) {
            String detected = detectWifiGateway();
            if (detected != null) savedHost = detected;
        }
        etHost.setText(savedHost);
        etPort.setText(savedPort);

        btnAutoDetect.setOnClickListener(v -> {
            String gw = detectWifiGateway();
            if (gw != null && !gw.isEmpty()) {
                etHost.setText(gw);
                saveConfig(sp);
                Toast.makeText(this, "Gateway detected & saved: " + gw, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Connect to Wi-Fi hotspot first", Toast.LENGTH_SHORT).show();
            }
        });

        btnSave.setOnClickListener(v -> {
            if (saveConfig(sp)) {
                Toast.makeText(this, "Config saved!", Toast.LENGTH_SHORT).show();
            }
        });

        btnToggle.setOnClickListener(v -> {
            if (!isConnected) {
                if (!saveConfig(sp)) return;
                String host = etHost.getText().toString().trim();
                int port = Integer.parseInt(etPort.getText().toString().trim());
                tvLog.setText("Log: connecting to " + host + ":" + port + "...");

                Intent prepare = VpnService.prepare(this);
                if (prepare != null) {
                    startActivityForResult(prepare, REQ_VPN);
                } else {
                    startProxyVpn(host, port);
                }
            } else {
                stopProxyVpn();
            }
        });
    }

    @Override
    protected void onDestroy() {
        try {
            unregisterReceiver(logReceiver);
        } catch (Throwable ignored) {}
        super.onDestroy();
    }

    private boolean saveConfig(SharedPreferences sp) {
        String host = etHost.getText().toString().trim();
        String port = etPort.getText().toString().trim();
        if (host.isEmpty()) {
            etHost.setError("Enter server IP or tap Auto Gateway");
            return false;
        }
        if (port.isEmpty()) {
            port = "1080";
            etPort.setText(port);
        }
        sp.edit().putString("host", host).putString("port", port).apply();
        return true;
    }

    private String detectWifiGateway() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                for (Network net : cm.getAllNetworks()) {
                    NetworkCapabilities caps = cm.getNetworkCapabilities(net);
                    if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                        LinkProperties lp = cm.getLinkProperties(net);
                        if (lp != null) {
                            for (RouteInfo route : lp.getRoutes()) {
                                if (route.isDefaultRoute() && route.getGateway() instanceof Inet4Address) {
                                    return route.getGateway().getHostAddress();
                                }
                            }
                        }
                    }
                }
            }
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                DhcpInfo dhcp = wm.getDhcpInfo();
                if (dhcp != null && dhcp.gateway != 0) {
                    int ip = dhcp.gateway;
                    return (ip & 0xff) + "." + ((ip >> 8) & 0xff) + "." + ((ip >> 16) & 0xff) + "." + ((ip >> 24) & 0xff);
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VPN && resultCode == RESULT_OK) {
            String host = etHost.getText().toString().trim();
            int port = Integer.parseInt(etPort.getText().toString().trim());
            startProxyVpn(host, port);
        }
    }

    private void startProxyVpn(String host, int port) {
        Intent svc = new Intent(this, ProxyxVpnService.class);
        svc.setAction(ProxyxVpnService.ACTION_START);
        svc.putExtra("host", host);
        svc.putExtra("port", port);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(svc);
        } else {
            startService(svc);
        }
        isConnected = true;
        tvStatus.setText("CONNECTED (" + host + ":" + port + ")");
        tvStatus.setTextColor(0xFFFF4DA6);
        btnToggle.setText("DISCONNECT");
    }

    private void stopProxyVpn() {
        Intent svc = new Intent(this, ProxyxVpnService.class);
        svc.setAction(ProxyxVpnService.ACTION_STOP);
        startService(svc);
        isConnected = false;
        tvStatus.setText("DISCONNECTED");
        tvStatus.setTextColor(0xFF9AA4B2);
        btnToggle.setText("CONNECT");
    }
}
