# CAKRA V1.2.1 Multi-Device 4G/5G Intelligence Edition

Prototipe untuk uji lapangan, Android 10+ dan Windows 10/11 x64. Paket Windows membawa runtime .NET dan DLL RTL-SDR. Operasi lokal tanpa Python atau internet. Hapus aplikasi uji lama bila tanda tangan berbeda. Kunci uji APK berganti tiap build dan EXE belum ditandatangani. Gunakan versi 1.2.1 di kedua sisi.

## Pairing QR offline
Buka Pairing QR pada Windows. Pilih IPv4 Wi-Fi PC atau Otomatis. Di HP tekan Pindai QR Command Centre, beri izin kamera dan arahkan ke seluruh kotak. Periksa IPv4, pilih berbagi GPS bila perlu lalu tekan Mulai. Setelah izin lokasi pertama kali, tekan Mulai lagi. Pastikan ID HP muncul di PC. Ulangi untuk HP lainnya. Kamera hanya memproses pratinjau lokal saat memindai. Tidak perlu aplikasi pemindai eksternal.

QR berisi kunci bersama sesi PC. Jangan membagikan tangkapan layar. Tutup dialog setelah pemindaian. Untuk membatalkan akses, tutup dan buka ulang EXE lalu pindai ulang pada semua HP. Jika kamera gagal, gunakan kode manual di bawah QR.

## Mulai
1. Standalone. Aktifkan lokasi, gunakan SIM aktif, izinkan notifikasi dan lokasi presisi. Biarkan Hubungkan ke PC tidak dicentang, tekan Mulai kembali setelah memberi izin. Analisis dan peringatan berlangsung di HP. Layanan latar depan dapat dibatasi penghemat baterai. Tekan Hentikan untuk mengakhiri sesi.
2. Distributed. Ekstrak seluruh ZIP dan buka CAKRA.exe. Gunakan Wi-Fi privat yang sama tanpa isolasi klien, izinkan UDP 41761 di jaringan privat, pastikan jam HP dan PC selaras (toleransi dua menit). Jika tanpa kamera, pada tiap HP centang Hubungkan ke PC dan masukkan kode sesi 22 karakter persis, termasuk huruf besar/kecil. Kosongkan IPv4 untuk pencarian otomatis atau isi alamat PC bila siaran diblokir atau ada beberapa PC. Centang GPS hanya jika ingin berbagi lokasi. Tekan Mulai. Cocokkan ID acak HP dengan baris di PC. Laporan menggunakan AES-GCM. Kode bersama berubah setiap PC dibuka, siapa pun yang mengetahuinya bisa mengirim dan membaca laporan. Jaga kerahasiaannya. Status terkirim hanya konfirmasi transport, periksa tabel PC. Tidak ada pengiriman ulang laporan yang hilang.
3. Hybrid. Ikuti langkah Distributed. Sambungkan hingga empat RTL-SDR dengan WinUSB via hub berdaya, tutup pengguna SDR lain. Ubah MHz.txt bila perlu (empat frekuensi pusat MHz bulat menurut indeks USB 0–3). Tekan Aktifkan Hybrid. Kanal tanpa perangkat diabaikan. Restart PC untuk kembali ke Distributed. Pembacaan daya relatif dBFS pada 1,024 MS/s tidak mendekode 4G/5G. Driver dari https://github.com/rtlsdrblog/rtl-sdr-blog/releases/tag/v1.3.6 (sumber dan lisensi di repositori tersebut).

## Membaca hasil
- Android meminta pembaruan tiap 10 detik. Modem dapat membatasi data. Satu sel terdaftar per sampel dengan prioritas NR, tanpa pemisahan SIM atau kepastian SA/NSA. LTE dapat tampil saat ikon 5G aktif. RSRP (dBm), RSRQ dan SNR (dB) sesuai laporan modem. NA berarti tidak tersedia.
- Model kNN di HP per teknologi dan PC per radio memakai 30 sampel awal dan jendela 120 sampel. Ambang jarak tetangga kelima 12 dB pada HP atau 5 dB pada RTL. Mulai di kondisi normal. Gangguan menetap dapat terpelajari.
- P2 lokal untuk anomali daya atau LTE/NR ke GSM dalam 90 detik. PC menaikkan ke P1 jika dua ID HP berbeda melaporkan anomali dalam 15 detik atau jika anomali HP bertepatan dengan minimal dua radio. Dua radio saja P2, satu P3. Waktu berdasarkan penerimaan, tanpa pencocokan jarak atau operator. Sampel HP lebih tua dari 15 detik tidak dikorelasikan. RF ! anomali, titik stabil, minus data belum siap. Bunyi PC untuk P1/P2 maksimal sekali per 30 detik saat laporan masuk. Baris offline setelah 60 detik.
- GPS opsional, kisi lokal berpusat di posisi HP terakhir, utara di atas. Tanpa peta jalan. Hingga 500 titik gabungan dan 500 laporan dalam RAM. Titik tetap terlihat setelah sensor berhenti. Lokasi adalah posisi pengamatan, bukan BTS.
- Ambang eksperimental. Perubahan cakupan dan mobilitas dapat memicu alarm. Hasil tidak mengonfirmasi IMSI-catcher. Belum diuji pada perangkat fisik.

Komponen QR: QRCoder 1.6.0 (MIT, https://github.com/codebude/QRCoder) dan ZXing Core 3.5.3 (Apache 2.0, https://github.com/zxing/zxing).
