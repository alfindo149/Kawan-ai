# GIA Android 1.1.0 — Panduan Uji

## Fitur fondasi
- Dashboard lokal dan daftar tugas harian tetap dapat dibuka tanpa internet.
- Daftar tugas tersimpan di SharedPreferences Android.
- Buku kas dan catatan riset tersimpan di penyimpanan lokal.
- Tombol **AI LOKAL** membuka layar percakapan di perangkat.
- Tidak ada pemanggilan Gemini atau Supabase pada aplikasi Android lokal ini.

## Menyiapkan AI lokal
- Sebelum unduh, GIA meminta persetujuan dan memeriksa ruang kosong minimal 1,2 GB. Jangan mulai unduhan jika ruang tidak cukup.
1. Pasang APK debug GIA.
2. Buka dashboard lalu tekan **AI LOKAL**.
3. Sambungkan ke Wi-Fi. Tekan tombol unduh model; ukuran sekitar 986 MB.
4. Tunggu sampai unduhan selesai dan pemeriksaan SHA-256 dinyatakan berhasil.
5. Tekan **Muat model ke memori HP**. Tutup aplikasi lain dan tunggu.
6. Setelah status AI lokal aktif, kirim pertanyaan sederhana dalam bahasa Indonesia.
7. Aktifkan mode pesawat dan coba bertanya lagi. Jika jawaban tetap muncul, inferensi lokal berjalan.

## Catatan perangkat
- Sasaran awal: Vivo Y17, Android 9, RAM 6 GB.
- Model Qwen2.5 1.5B Q4_K_M disimpan di penyimpanan privat aplikasi; unduh sekali, tidak dibundel di APK.
- Model memerlukan ruang sekitar 1 GB dan RAM tambahan saat dimuat.
- Kinerja belum dijamin sebelum uji langsung. Jika model gagal dimuat atau HP terlalu panas/lambat, hentikan dan laporkan pesan yang muncul; model yang lebih kecil akan disiapkan.
- Aplikasi menargetkan arm64-v8a dan Android API 24+. Android 9 adalah API 28.

## Instalasi
Jika Android menolak pembaruan karena tanda tangan APK debug berbeda, cadangkan data yang diperlukan lalu hapus versi lama sebelum memasang versi baru. Menghapus aplikasi dapat menghapus data lokal.

## Batasan yang masih ada
- Riset berita/peluang berjalan otomatis melalui WorkManager setiap 12 jam saat jaringan tersedia; jadwal dapat ditunda oleh Doze/penghemat baterai.
- Sumber saat ini adalah Google News RSS, bukan API pasar real-time. Periksa tautan dan tanggal setiap artikel.
- Buka dashboard, tekan Perbarui laporan, atau Riset sekarang. Setelah artikel terkumpul, tekan AI LOKAL; konteks laporan terbaru sudah disiapkan di kolom pesan untuk dianalisis.
- Pastikan izin notifikasi diberikan di Android 13+ agar pemberitahuan riset tampil.
- Uji dengan aplikasi ditutup, jaringan aktif, dan tunggu jendela WorkManager; eksekusi tidak dijamin tepat pada menit tertentu.
- Tidak ada transaksi atau perdagangan kripto otomatis.
- Build debug bukan rilis Play Store dan belum memakai kunci rilis permanen.

Jangan masukkan seed phrase, private key, OTP, kata sandi, atau data rahasia ke aplikasi.
