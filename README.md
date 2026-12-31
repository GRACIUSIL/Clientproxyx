# ClientProxyx

<p align="center"><img src="https://raw.githubusercontent.com/GRACIUSIL/Clientproxyx/main/logo.svg" alt="ClientProxyx logo" width="128" /></p>

**A First-Principles SOCKS5-to-TUN Bridge for Android (`hev-socks5-tunnel` + `mapdns`)**

> *Zero telemetry. Zero account walls. Explicit routing.*
> ClientProxyx takes an existing SOCKS5 upstream—such as a local LAN relay, hotspot proxy bridge, or captive-portal forwarding node—and exposes it to Android as a `tun0` virtual network interface via `VpnService` and `hev-socks5-tunnel`.

## Why This Exists

- **System proxy blind spots:** HTTP/SOCKS proxy settings are often ignored by raw sockets, SDKs, or background services.
- **DNS & fragmentation:** Without `mapdns` and MTU discipline, overlays over tethered or captive-portal links stall or time out.
- **Inspectability:** Keeps the lifecycle (`TUN OK`, config state, `logcat`) visible instead of hiding behind heavy abstractions.

## How It Works

1. **Interface setup (`ProxyxVpnService`):** Creates `tun0` for the active profile (`u0`) and binds the file descriptor.
2. **Tunnel engine (`tproxy.conf` + `hev-socks5-tunnel`):** Reads upstream SOCKS5 target, `mapdns` (e.g. `198.18.0.1`), and `mtu` (e.g. `1400`), then forwards packets from `tun0`.
3. **DNS mapping:** Keeps name resolution aligned with the tunnel path.
4. **Teardown & logs:** Tears down `tun0` on stop; `logcat` stays the source of truth.

## Configuration Matrix

| Area | Tunable / Mutable | Fixed / OS-Constrained | Notes |
| :--- | :--- | :--- | :--- |
| Upstream | SOCKS5 host/port (within engine contract) | Multi-hop subscriptions / exotic auth | Verify reachability before debugging `tun0`. |
| MTU | Interface MTU (e.g. `1400`) | OEM/kernel caps | Lower when stacked over hotspot/proxy overlays. |
| DNS (`mapdns`) | Mapped IP/range (e.g. `198.18.0.1`) | Per-socket bypass without root | Test real app handshakes, not just ping. |
| Routing scope | Primary profile (`u0`) via `VpnService` | OEM Multi-App / Clone (`u999`) | Isolation cannot be crossed without root. |
| Storage & session | App configs & fresh profiles | Cross-profile DB restore / UID swap | Treat clone spaces as archives. |

## Limitations

- **OEM clone isolation:** Multi-App / Dual Apps (`u999`, e.g. ColorOS/Android 9) cannot be bridged by a `u0` VPN or swapped into `u0` without root.
