package com.graciusil.clientproxyx;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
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
import java.net.Inet4Address;
import java.net.InetAddress;

public class MainActivity extends Activity {
    private static final int REQ_VPN = 1001;
    private static final String PREFS = "clientproxyx_prefs";
    private EditText etHost;
    private EditText etPort;
    private TextView tvStatus;
    private Button btnToggle;
    private boolean isConnected = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etHost = findViewById(R.id.etHost);
        etPort = findViewById(R.id.etPort);
        tvStatus = findViewById(R.id.tvStatus);
        btnToggle = findViewById(R.id.btnToggle);
        Button btnAutoDetect = findViewById(R.id.btnAutoDetect);
        Button btnSave = findViewById(R.id.btnSave);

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
        startService(svc);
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
