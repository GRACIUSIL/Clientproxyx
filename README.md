<p align="center">
  <img src="./logo.svg" alt="ClientProxyx Logo" width="128" />
</p>

# ClientProxyx

Lightweight Android SOCKS5 VPN client designed for low-end devices. Connects seamlessly to Proxyx / SOCKS5 servers via `VpnService` + native `tun2socks` without heavy UI overhead.

## Key Features
- **Lightweight & Minimal:** Simple native Android UI (no WebView, Flutter, or Compose).
- **Client-Only Mode:** Focused solely on routing traffic through `VpnService` to a SOCKS5 server.
- **Small APK Size:** Builds targeting only the required ABI (`arm64-v8a` or `armeabi-v7a`).
- **Simple Controls:** Enter the hotspot/gateway IP address and port (`1080`), then tap **Connect**.

## Architecture
```text
[Android Client / ClientProxyx]
        │  VpnService + tun2socks
        ▼
[SOCKS5 Server / Proxyx (0.0.0.0:1080)]
        │
        ▼
    [Internet]
```

## Automated Builds
Debug APKs are automatically compiled via GitHub Actions on every push to the `main` branch.
