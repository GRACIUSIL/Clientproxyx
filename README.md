<div align="center">
  <img src="logo.svg" alt="Logo ClientProxyx" width="120" />
  <h1>ClientProxyx</h1>
  <p>Aplikasi Android sederhana untuk meneruskan koneksi internet melalui <b>SOCKS5 proxy</b> menggunakan layanan VPN lokal (<code>hev-socks5-tunnel</code>).</p>
</div>

---

### Kapan Aplikasi Ini Berguna?
Cocok dipakai saat terhubung ke **Wi-Fi voucher** atau jaringan lokal yang membatasi akses langsung. Aplikasi ini mengarahkan seluruh koneksi di perangkat lewat server proxy yang berjalan di perangkat host—seperti **Every Proxy**—sehingga aplikasi yang tidak memiliki pengaturan proxy manual tetap bisa terhubung.

### Fitur Utama
* Mengubah koneksi **SOCKS5 proxy** menjadi antarmuka VPN lokal (TUN) di Android.
* **Auto Gateway:** Otomatis mendeteksi alamat IP gateway dari jaringan Wi-Fi atau hotspot yang sedang aktif.
* Ringan dan fokus pada satu fungsi tanpa menu berlebihan.

### Cara Penggunaan
1. **Hubungkan ke Wi-Fi atau Hotspot terlebih dahulu:** Pastikan ponsel sudah tersambung ke jaringan tempat server proxy berjalan. Langkah ini wajib agar fitur **Auto Gateway** dapat mendeteksi alamat IP gateway dengan benar.
2. **Aktifkan server proxy di perangkat host:** ClientProxyx **bukan** penyedia server proxy. Pastikan server dari aplikasi lain sudah berjalan—misalnya **Every Proxy** (gunakan **khusus mode SOCKS proxy** di port `1080`, **bukan HTTP proxy**).
3. **Buka ClientProxyx:** Biarkan opsi **Auto Gateway** aktif (atau sesuaikan IP dan port secara manual jika diperlukan).
4. **Mulai koneksi:** Tekan tombol hubungkan dan setujui izin VPN Android saat pertama kali digunakan.

### Catatan
* Aplikasi ini hanya mendukung **SOCKS5 proxy** (tidak mendukung HTTP proxy).
* Dibuat untuk penggunaan pribadi/pembelajaran dan belum dilengkapi fitur khusus latar belakang seperti izin tetap aktif ala Termux.
* Jika berpindah jaringan Wi-Fi atau hotspot, matikan lalu nyalakan ulang koneksi agar **Auto Gateway** memperbarui alamat gateway.

### Lisensi
Proyek ini dilisensikan di bawah **MIT License** — lihat file [LICENSE](LICENSE) untuk detailnya.
