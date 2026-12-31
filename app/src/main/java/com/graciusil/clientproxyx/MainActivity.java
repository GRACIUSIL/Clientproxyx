package com.graciusil.clientproxyx;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.VpnService;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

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

        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        etHost.setText(sp.getString("host", ""));
        etPort.setText(sp.getString("port", "1080"));

        btnToggle.setOnClickListener(v -> {
            if (!isConnected) {
                String host = etHost.getText().toString().trim();
                String port = etPort.getText().toString().trim();
                if (host.isEmpty()) {
                    etHost.setError("Enter server IP");
                    return;
                }
                if (port.isEmpty()) port = "1080";
                sp.edit().putString("host", host).putString("port", port).apply();

                Intent prepare = VpnService.prepare(this);
                if (prepare != null) {
                    startActivityForResult(prepare, REQ_VPN);
                } else {
                    startProxyVpn(host, Integer.parseInt(port));
                }
            } else {
                stopProxyVpn();
            }
        });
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
