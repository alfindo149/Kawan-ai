# GIA Autonomous Hybrid — Roadmap

## Konfigurasi
- Modal awal: Rp0.
- Jalur: bisnis digital dan analisis pasar kripto.
- Otak utama yang dituju: model bahasa lokal di perangkat.
- Internet: hanya untuk riset dan data pasar saat diminta/terjadwal.
- Perangkat sasaran: Vivo Y17, RAM 6 GB, Android 9.
- Tindakan berdampak pada uang, akun, atau pihak lain tetap memerlukan persetujuan pemilik.

## Status fondasi (commit tahap hybrid)
- Android WebView diarahkan ke `file:///android_asset/index.html`, bukan GitHub Pages.
- Dashboard lokal menyediakan rencana kerja harian, centang tugas melalui Java bridge + SharedPreferences, buku kas sederhana, dan catatan riset melalui penyimpanan lokal.
- Dashboard tidak memanggil Gemini, Supabase, atau layanan cloud.
- Status model ditampilkan jujur: model bahasa lokal belum dipasang. Karena itu, dashboard saat ini bukan chatbot AI offline dan belum dapat melakukan penalaran bahasa secara mandiri.
- Indikator internet hanya membaca status koneksi perangkat; pengambilan data web belum diimplementasikan.

## Tahap selanjutnya
1. Uji build APK dari GitHub Actions dan uji pemasangan pada Vivo Y17.
2. Pilih runtime inferensi Android yang kompatibel dengan Android 9/ARM64 dan uji model quantized kecil; ukur RAM, suhu, kecepatan token, dan ruang penyimpanan sebelum menetapkan model.
3. Tambahkan adapter model lokal melalui API yang teruji; jangan mengklaim AI lokal aktif sebelum inferensi benar-benar berjalan.
4. Tambahkan modul riset online dengan sumber dan tanggal yang jelas. Internet tidak boleh mengirim data pribadi tanpa izin.
5. Tambahkan ekspor/impor cadangan lokal.
6. Tambahkan pekerjaan terjadwal setelah batasan Android Doze, baterai, dan izin diuji.

## Batas keselamatan dan kejujuran
- Tidak menyimpan seed phrase, private key, OTP, atau kata sandi.
- Tidak mengeksekusi transfer, penarikan, pembelian, penjualan, atau perdagangan kripto secara otomatis.
- Tidak mengirim pesan/penawaran massal otomatis.
- Tidak menjanjikan pendapatan atau keuntungan.
- Semua angka pemasukan adalah catatan manual sampai terhubung ke sumber pembayaran yang sah dan diverifikasi.
