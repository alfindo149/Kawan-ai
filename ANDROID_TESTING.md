# GIA Android 1.0.3 — Panduan Uji

## Yang sudah tersedia
- Dashboard dimuat dari aset lokal APK (`file:///android_asset/index.html`).
- Daftar tugas harian tersimpan di SharedPreferences Android.
- Buku kas dan catatan riset tersimpan lokal di WebView local storage.
- Dashboard dapat dibuka tanpa koneksi internet.
- Tidak ada pemanggilan Gemini atau Supabase dari dashboard lokal ini.

## Yang belum tersedia
- Model bahasa / mesin inferensi AI lokal.
- Chatbot offline yang dapat bernalar.
- Pengambilan data web / harga pasar otomatis.
- Penjadwalan riset otomatis ketika aplikasi ditutup.
- Integrasi transaksi atau dompet kripto.

## Cara menguji di Android
1. Unduh APK debug dari artefak GitHub Actions terbaru.
2. Jika Android menolak memasang sebagai pembaruan karena sertifikat penandatanganan berbeda, cadangkan catatan yang diperlukan lalu hapus versi lama dan pasang APK baru. Penghapusan aplikasi dapat menghapus data lokal.
3. Izinkan pemasangan dari sumber yang digunakan untuk membuka APK.
4. Buka GIA, aktifkan mode pesawat, lalu pastikan dashboard tetap terbuka.
5. Centang satu tugas, tutup dan buka kembali aplikasi, lalu pastikan status tugas tetap tersimpan.
6. Tambahkan satu pemasukan/pengeluaran dan satu catatan riset. Tutup dan buka kembali aplikasi untuk memastikan catatan tersimpan.
7. Matikan mode pesawat dan pastikan indikator internet berubah. Indikator ini hanya menunjukkan koneksi; belum berarti riset online telah aktif.

## Perangkat sasaran
- Android 9 atau lebih baru (minSdk 23).
- Target awal pengujian: Vivo Y17.
- Build debug bukan rilis Play Store dan belum ditandatangani dengan kunci rilis permanen.

## Keamanan
Jangan masukkan seed phrase, private key, OTP, kata sandi, atau data rahasia ke aplikasi. GIA tidak melakukan transaksi, penarikan, perdagangan, atau pengiriman pesan otomatis.