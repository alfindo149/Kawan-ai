# GIA Autonomous Hybrid — Roadmap

## Konfigurasi
- Modal awal: Rp0.
- Jalur: bisnis digital dan analisis pasar kripto.
- Otak utama: model bahasa lokal di perangkat.
- Internet: untuk mengunduh model sekali, riset web, dan data pasar.
- Perangkat sasaran: Vivo Y17, RAM 6 GB, Android 9.
- Tindakan berdampak pada uang, akun, atau pihak lain tetap memerlukan persetujuan pemilik.

## Fondasi Android yang sudah dibangun
- Android WebView membuka dashboard dari aset lokal `file:///android_asset/index.html`, bukan GitHub Pages.
- Mesin tugas harian disimpan melalui Android SharedPreferences.
- Buku kas dan catatan riset tersimpan di penyimpanan lokal WebView.
- Tanggal cadangan memakai tanggal lokal perangkat.
- Gradle Wrapper 8.9 lengkap tersedia; GitHub Actions membangun APK melalui wrapper dan memeriksa aset dashboard serta kelas aplikasi.
- Tidak ada pemanggilan Gemini atau Supabase dari dashboard Android lokal.
- Izin mikrofon yang belum dipakai dihapus dan backup otomatis aplikasi dimatikan.

## Integrasi AI lokal yang sedang diuji
- Runtime: `dev.ffmpegkit-maintained:llama-android:0.1.1`, berbasis llama.cpp, CPU/NEON, ABI arm64-v8a, API 24+.
- UI chat lokal tersedia dari tombol **AI LOKAL** pada dashboard.
- Model awal: Qwen2.5-1.5B-Instruct Q4_K_M, sekitar 986 MB.
- Model diunduh hanya setelah pengguna menekan tombol; file disimpan di direktori privat aplikasi dan SHA-256 diverifikasi.
- Konfigurasi awal: konteks 1024 token, 3 thread CPU, tanpa GPU.
- Setelah model selesai diunduh dan dimuat, percakapan diproses di perangkat dan dapat berjalan tanpa internet.
- Build CI harus lolos, lalu inferensi harus diuji langsung pada Vivo Y17. Kinerja dan suhu belum dijamin.

## Tahap berikutnya
1. Selesaikan build APK yang memasukkan runtime AI lokal.
2. Uji pemasangan, unduhan model, pemuatan model, dan percakapan dalam mode pesawat pada Vivo Y17.
3. Ukur kecepatan, RAM, suhu, baterai, dan stabilitas. Jika terlalu berat, siapkan model yang lebih kecil.
4. Tambahkan adapter riset online dengan sumber dan tanggal yang jelas.
5. Tambahkan penjadwalan pekerjaan setelah batasan Android Doze, baterai, dan izin diuji.
6. Tambahkan ekspor/impor cadangan lokal yang dapat dipilih pengguna.

## Batas keselamatan dan kejujuran
- Tidak menyimpan seed phrase, private key, OTP, atau kata sandi.
- Tidak mengeksekusi transfer, penarikan, pembelian, penjualan, atau perdagangan kripto otomatis.
- Tidak mengirim pesan/penawaran massal otomatis.
- Tidak menjanjikan pendapatan atau keuntungan.
- Catatan pemasukan dan pengeluaran masih manual sampai ada sumber pembayaran sah yang benar-benar diverifikasi.
