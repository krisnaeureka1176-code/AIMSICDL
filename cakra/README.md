# CAKRA V1.2.3 Multi-Device 4G/5G Intelligence Edition

Prototipe untuk uji lapangan, Android 10+ dan Windows 10/11 x64. Paket Windows membawa runtime .NET dan DLL RTL-SDR. Operasi lokal tanpa Python atau internet. APK V1.2.3 memakai sertifikat rilis jangka panjang. EXE belum ditandatangani. Command Centre V1.2.2 tetap kompatibel. Jika mengganti EXE, tutup program dan pertahankan MHz.txt serta data akun Windows.

## Migrasi satu kali dari versi uji
V1.2.2 dan versi terdahulu memakai kunci sementara yang tidak disimpan. Catat pengaturan, hapus APK lama hanya jika siap kehilangan data lokal HP, instal V1.2.3 lalu pasangkan satu kali dan atur kembali izin Android. Kunci pasangan Windows tidak perlu direset.

Untuk pembaruan setelah V1.2.3, pasang APK dengan sertifikat yang sama dan versionCode lebih tinggi melalui opsi Perbarui. Jangan hapus data atau uninstall. Jika Android menolak tanda tangan, hentikan instalasi. CAKRA-Certificate.sha256 berisi sidik jari sertifikat APK.

## Pairing sekali melalui QR atau PIN
Buka Pairing QR / PIN pada Windows. Pilih IPv4 Wi-Fi PC atau Otomatis. Di HP tekan Pindai QR Command Centre, beri izin kamera dan arahkan ke seluruh kotak. Periksa IPv4, pilih berbagi GPS bila perlu lalu tekan Mulai. Setelah izin lokasi pertama kali, tekan Mulai lagi. Pastikan ID HP muncul di PC. Ulangi untuk HP lainnya. Kamera hanya memproses pratinjau lokal saat memindai. Tidak perlu aplikasi pemindai eksternal.

Alternatif PIN. Di HP centang Hubungkan ke PC. Masukkan PIN 6 digit di bawah QR, tekan Mulai dan cocokkan ID PC dengan tampilan Windows sebelum memilih Sama. PIN berlaku dua menit, satu keberhasilan atau maksimal lima percobaan. Buka ulang dialog untuk PIN baru. Izinkan TCP 41762 pada jaringan privat untuk PIN. Tutup dialog setelah selesai.

## Setelah restart
Kunci bersama disimpan dengan DPAPI pada akun Windows dan Android Keystore di HP. Buka kembali EXE menggunakan akun yang sama, tanpa membuka dialog pairing. Saat ada sampel sel baru, HP mencoba lagi dan mencari PC bila alamat berubah. Tidak perlu memindai ulang. Jika broadcast diblokir dan IP berubah, masukkan IPv4 baru tanpa mengganti kunci.

Untuk mulai otomatis setelah HP dinyalakan, aktifkan Sambungkan otomatis sebelum menekan Mulai. Izinkan lokasi presisi sepanjang waktu di pengaturan aplikasi lalu kembali dan tekan Mulai. Bila perlu aktifkan mulai otomatis di pengaturan pabrikan. Setelah boot dan buka kunci pertama, layanan mencoba melanjutkan pemantauan yang sebelumnya aktif. Berbagi koordinat GPS tidak dilanjutkan. Hentikan menonaktifkan kelanjutan otomatis. Jika Android membatasi boot, buka aplikasi kembali. Lupakan pasangan menghapus data lokal HP. Cabut semua pasangan pada PC mengganti kunci untuk semua HP. Jangan membagikan QR karena pemegang kunci bersama dapat membaca dan mengirim laporan. Ganti perangkat, hapus data atau instal ulang APK dapat memerlukan pairing ulang.

## Mulai
1. Standalone. Aktifkan lokasi, gunakan SIM aktif, izinkan notifikasi dan lokasi presisi. Biarkan Hubungkan ke PC tidak dicentang, tekan Mulai kembali setelah memberi izin. Analisis dan peringatan berlangsung di HP. Layanan latar depan dapat dibatasi penghemat baterai. Tekan Hentikan untuk mengakhiri sesi.
2. Distributed. Ekstrak seluruh ZIP dan buka CAKRA.exe. Gunakan Wi-Fi privat yang sama tanpa isolasi klien, izinkan UDP 41761 di jaringan privat, pastikan jam HP dan PC selaras (toleransi dua menit). Gunakan QR atau PIN pada pemasangan pertama. Kosongkan IPv4 untuk pencarian otomatis atau isi alamat PC bila siaran diblokir atau ada beberapa PC. Centang GPS hanya jika ingin berbagi lokasi. Tekan Mulai. Cocokkan ID acak HP dengan baris di PC. Laporan menggunakan AES-GCM.  Jaga kerahasiaannya. Status terkirim hanya konfirmasi transport, periksa tabel PC. Tidak ada pengiriman ulang laporan yang hilang.
3. Hybrid. Ikuti langkah Distributed. Sambungkan hingga empat RTL-SDR dengan WinUSB via hub berdaya, tutup pengguna SDR lain. Ubah MHz.txt bila perlu (empat frekuensi pusat MHz bulat menurut indeks USB 0–3). Tekan Aktifkan Hybrid. Kanal tanpa perangkat diabaikan. Restart PC untuk kembali ke Distributed. Pembacaan daya relatif dBFS pada 1,024 MS/s tidak mendekode 4G/5G. Driver dari https://github.com/rtlsdrblog/rtl-sdr-blog/releases/tag/v1.3.6 (sumber dan lisensi di repositori tersebut).

## Membaca hasil
- Android meminta pembaruan tiap 10 detik. Modem dapat membatasi data. Satu sel terdaftar per sampel dengan prioritas NR, tanpa pemisahan SIM atau kepastian SA/NSA. LTE dapat tampil saat ikon 5G aktif. RSRP (dBm), RSRQ dan SNR (dB) sesuai laporan modem. NA berarti tidak tersedia.
- Model kNN di HP per teknologi dan PC per radio memakai 30 sampel awal dan jendela 120 sampel. Ambang jarak tetangga kelima 12 dB pada HP atau 5 dB pada RTL. Mulai di kondisi normal. Gangguan menetap dapat terpelajari.
- P2 lokal untuk anomali daya atau LTE/NR ke GSM dalam 90 detik. PC menaikkan ke P1 jika dua ID HP berbeda melaporkan anomali dalam 15 detik atau jika anomali HP bertepatan dengan minimal dua radio. Dua radio saja P2, satu P3. Waktu berdasarkan penerimaan, tanpa pencocokan jarak atau operator. Sampel HP lebih tua dari 15 detik tidak dikorelasikan. RF ! anomali, titik stabil, minus data belum siap. Bunyi PC untuk P1/P2 maksimal sekali per 30 detik saat laporan masuk. Baris offline setelah 60 detik.
- GPS opsional, kisi lokal berpusat di posisi HP terakhir, utara di atas. Tanpa peta jalan. Hingga 500 titik gabungan dan 500 laporan dalam RAM. Titik tetap terlihat setelah sensor berhenti. Lokasi adalah posisi pengamatan, bukan BTS.
- Ambang eksperimental. Perubahan cakupan dan mobilitas dapat memicu alarm. Hasil tidak mengonfirmasi IMSI-catcher. Belum diuji pada perangkat fisik.

Komponen QR: QRCoder 1.6.0 (MIT, https://github.com/codebude/QRCoder) dan ZXing Core 3.5.3 (Apache 2.0, https://github.com/zxing/zxing).
