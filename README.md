![ClientProxyx Logo](./logo.svg)

# ClientProxyx

Lightweight Android SOCKS5 VPN client designed for low-end devices. Connects seamlessly to Proxyx / SOCKS5 servers via `VpnService` + native `tun2socks` without heavy UI overhead.

## Fitur Utama
- **Ringan & Minimal:** Antarmuka native Android sederhana (tanpa WebView, Flutter, atau Compose).
- **Mode Client Saja:** Fokus menyalurkan trafik lewat `VpnService` ke server SOCKS5 tanpa beban mode server.
- **Ukuran APK Kecil:** Build hanya untuk arsitektur target (`arm64-v8a` atau `armeabi-v7a`).
- **Kontrol Praktis:** Cukup isi alamat IP/gateway hotspot dan port (`1080`), lalu tekan **Connect**.

## Arsitektur
```text
[HP Orangtua / ClientProxyx]
        │  VpnService + tun2socks
        ▼
[POCO X7 Pro / Proxyx (0.0.0.0:1080)]
        │
        ▼
    [Internet]
```

## Build Otomatis
APK debug dikompilasi otomatis melalui GitHub Actions pada setiap push ke branch `main`.
