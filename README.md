# Catatin

Buku kasbon digital untuk warung dan UMKM. Catat utang-piutang pelanggan dan pemasok dalam hitungan detik, lalu tagih lewat WhatsApp. Semua data tersimpan di HP (offline-first).

## Fitur (MVP)

- **Kontak** pelanggan dan pemasok, dengan nomor WhatsApp opsional.
- **Catat transaksi** lewat keypad besar dengan getaran halus: beri utang / terima bayar, nominal cepat (+5rb, +10rb, …), catatan, dan jatuh tempo. Huruf nominal mengecil untuk angka panjang.
- **Saldo otomatis** per kontak, riwayat dikelompokkan per bulan dengan total utang/bayar. Hapus transaksi dengan tekan lama, lalu **Urungkan** dari snackbar.
- **Dasbor**: kartu total piutang, pencarian yang selalu tampil, filter dengan jumlah, tombol **+** per baris, dan geser baris (kanan = Catat, kiri = Tagih).
- **Pengguna baru** disambut halaman kosong dengan langkah awal dan tombol pulihkan backup.
- **Tagih via WhatsApp** dengan tiga nada pesan (Halus, Netral, Tegas). Teks bisa diubah sebelum dikirim.
- **Pengingat harian** (WorkManager) untuk tempo hari ini dan besok.
- **Kunci PIN** (4–6 angka, di-hash dengan salt) dan **buka dengan sidik jari**. Aplikasi terkunci lagi kalau ditinggal lebih dari 1 menit.
- **Widget layar utama**: total piutang, pelanggan yang lewat tempo, dan tombol **+ Catat**. Nominal disembunyikan kalau PIN aktif.
- **Mode gelap** mengikuti pengaturan sistem.
- **Backup dan pulihkan** ke berkas JSON lewat pemilih file Android (bisa disimpan ke Google Drive).
- Mata uang Rp, B$, atau RM, dengan kode negara WhatsApp yang sesuai.

## Teknologi

Kotlin, Jetpack Compose (Material 3), Room, DataStore, WorkManager, Navigation Compose, Biometric, dan Glance (widget). Min SDK 26 (Android 8.0), target SDK 35.

```
app/src/main/java/com/catatin/app/
├── data/        Room (kontak, transaksi), Repository + perhitungan saldo, Prefs, Backup
├── reminder/    Worker pengingat jatuh tempo
├── widget/      Widget layar utama (Glance)
├── ui/          ViewModel, tema, komponen, dan layar
└── util/        Format uang/tanggal, nomor WA, template pesan tagihan
```

## Build

```bash
./gradlew assembleDebug        # APK di app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # unit test logika saldo dan format
```

Setiap push ke `main` juga di-build oleh GitHub Actions. APK debug bisa diunduh dari tab **Actions**, lalu pilih artifact `catatin-debug-apk`.

## Belum ada (rencana berikutnya)

- Enkripsi database (SQLCipher)
- Font Plus Jakarta Sans (sekarang memakai font sistem)
- Foto nota pada transaksi
- Ekspor laporan PDF/Excel, tagih massal, tautan rincian untuk pelanggan
- Sinkronisasi multi-perangkat dan akun karyawan
