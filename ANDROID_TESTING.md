# GIA Android 1.2.0 — Panduan uji dan kesiapan

## Status build
- Kode pada cabang `gia-autonomous-final` berhasil dibangun sebagai APK debug.
- Build CI memeriksa struktur proyek, hasil APK, dashboard, DEX, dan pustaka native ARM64.
- Build sukses bukan pengganti uji langsung pada Vivo Y17. Inferensi model, kecepatan, suhu, konsumsi baterai, notifikasi, dan penjadwalan latar belakang belum dapat dinyatakan lulus sebelum uji perangkat.

## Fitur yang disiapkan
- Dashboard, rencana tugas, catatan, dan buku kas disimpan lokal di perangkat.
- Percakapan memakai Qwen2.5-1.5B-Instruct Q4_K_M melalui runtime llama Android; model diunduh terpisah, tidak dimasukkan ke APK.
- Riset internet memakai Google News RSS untuk empat topik. Judul, sumber, tanggal, dan tautan disimpan lokal.
- Analisis laporan memakai model lokal. Tidak ada transaksi otomatis, sinyal beli/jual, atau pengiriman pesan otomatis.
- Aplikasi Android tidak memerlukan login Gemini atau Supabase.

## Menyiapkan AI lokal
1. Pasang APK GIA.
2. Buka dashboard lalu tekan **AI LOKAL**.
3. Sambungkan ke Wi-Fi. Tekan tombol unduh model dan setujui unduhan sekitar 986 MB.
4. Pastikan ruang kosong minimal 1,2 GB sebelum mengunduh.
5. Tunggu unduhan selesai dan pemeriksaan SHA-256 berhasil.
6. Tekan **Muat model ke memori HP**. Tutup aplikasi berat dan tunggu.
7. Kirim pertanyaan sederhana. Setelah jawaban berhasil, aktifkan mode pesawat dan ulangi pertanyaan untuk menguji inferensi offline.

## Pengujian riset otomatis
1. Pastikan internet tersedia dan buka dashboard.
2. Tekan **Riset sekarang**; tunggu sampai status dan laporan diperbarui.
3. Periksa sumber, tanggal, judul, dan tautan artikel.
4. Buka **AI LOKAL** dan periksa analisis laporan.
5. Biarkan jadwal WorkManager berjalan. Interval 12 jam adalah interval minimum/target penjadwalan, bukan janji eksekusi tepat waktu. Android dapat menunda pekerjaan karena Doze, baterai, jaringan, atau pengaturan vendor.

## Catatan perangkat
- Sasaran awal: Vivo Y17, Android 9, RAM 6 GB.
- Model disimpan di penyimpanan privat aplikasi dan memerlukan sekitar 1 GB ruang serta RAM tambahan saat dimuat.
- Layar AI melepas model native saat tidak terlihat untuk mengurangi pemakaian RAM; pengguna mungkin perlu memuat model lagi saat kembali ke layar AI.
- Kinerja dan kestabilan belum dijamin sebelum uji langsung. Jika gagal dimuat, terlalu lambat, panas, atau menutup sendiri, hentikan pengujian dan catat pesan/status yang muncul.
- Aplikasi menargetkan ARM64 dan Android API 24+.

## Peringatan instalasi dan tanda tangan
- Paket CI saat ini adalah **APK debug**, bukan rilis Play Store dan belum menggunakan kunci rilis permanen.
- Kunci debug yang dibuat oleh runner CI dapat berbeda antar-build. Karena itu, APK baru mungkin ditolak sebagai pembaruan di atas APK lama.
- Jangan menghapus aplikasi lama sebelum memastikan model/data lokal sudah aman. Menghapus aplikasi dapat menghapus model sekitar 986 MB dan seluruh data privat aplikasi.
- Untuk pembaruan jangka panjang, siapkan kunci rilis permanen yang dikendalikan pemilik proyek melalui GitHub Actions Secrets sebelum menerbitkan versi rilis.

## Batasan dan keamanan
- Google News RSS menyediakan judul dan metadata, bukan isi lengkap artikel atau data pasar real-time. Baca sumber asli sebelum mengambil keputusan.
- Analisis AI adalah ringkasan awal, bukan verifikasi fakta atau nasihat keuangan.
- Notifikasi memerlukan izin pada Android 13+; tanpa izin, laporan tetap dapat tersimpan.
- Jangan masukkan seed phrase, private key, OTP, kata sandi, atau data rahasia ke aplikasi.
