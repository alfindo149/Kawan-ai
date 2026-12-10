# GIA Autonomous — Tahap 1

## Keputusan produk
- Modal awal: Rp0.
- Jalur pendapatan: bisnis digital dan analisis kripto.
- Kemandirian: riset dan analisis otomatis; tindakan yang berdampak pada uang atau pihak lain tetap menunggu persetujuan pemilik.
- Perangkat sasaran awal: Vivo Y17 (RAM 6 GB, penyimpanan 128 GB).
- Prioritas: operasi lokal dan memori lokal; tidak bergantung pada login Gemini atau Supabase.

## Status teknis yang ditemukan
- APK Android saat ini adalah pembungkus WebView yang membuka GitHub Pages, bukan aplikasi AI offline.
- Cabang `gia-local-transition` sudah ada.
- Halaman web di cabang ini masih memanggil Supabase Auth, tabel memori, fungsi `kawan-chat`, `kawan-research`, dan fungsi kreatif. Jadi cabang ini belum bebas dari Supabase/Gemini.
- UI lama memiliki sebagian riwayat chat di localStorage, tetapi itu bukan model AI lokal.
- Model lokal belum terbukti terpasang atau berjalan di Vivo Y17.

## Tahap 1 — fondasi lokal
File `GiaAutonomyEngine.java` menambahkan rencana kerja harian dan status tugas menggunakan SharedPreferences. Data ini disimpan di perangkat. Mesin ini belum melakukan riset internet, belum menjalankan model bahasa, belum mengirim pesan, dan tidak melakukan transaksi.

## Tahap 2 — dashboard Android lokal
- Alihkan WebView dari URL internet ke aset lokal aplikasi.
- Tampilkan daftar tugas harian, status, catatan peluang, dan buku kas lokal.
- Tambahkan ekspor/impor cadangan lokal yang dikendalikan pemilik.

## Tahap 3 — mesin analisis
- Uji model bahasa lokal yang kompatibel dengan perangkat dan RAM tersedia sebelum memilih ukuran model.
- Jika model tidak muat atau terlalu lambat, jangan mengklaim fitur AI lokal aktif.
- Riset pasar/kripto memerlukan sumber data yang dapat diverifikasi; hasil diberi tanggal dan sumber.

## Tahap 4 — pendapatan
- Mulai dari jasa dan produk digital tanpa biaya awal.
- GIA boleh menyiapkan draf, daftar calon pelanggan, dan laporan.
- Pengiriman, publikasi, penjualan, penarikan dana, transfer, serta perdagangan kripto harus disetujui pemilik.

## Batas keamanan
- Tidak menyimpan seed phrase, private key, OTP, atau kata sandi.
- Tidak menjanjikan keuntungan atau melakukan transaksi otomatis.
- Tidak mengirim spam, membuat akun palsu, memanipulasi engagement, atau menjalankan skema ilegal.
- Tidak ada proses 24/7 pada tahap ini. Pekerjaan terjadwal di latar belakang baru ditambahkan setelah kebutuhan baterai, Android, dan izin diuji.
