# Catatin

Buku kasbon digital untuk warung dan UMKM. Catat utang-piutang pelanggan dan pemasok dalam hitungan detik, lalu tagih lewat WhatsApp. Semua data tersimpan di HP (offline-first).

## Fitur (MVP)

- **Kontak** pelanggan dan pemasok, dengan nomor WhatsApp opsional.
- **Catat transaksi** lewat keypad besar: beri utang / terima bayar, nominal cepat (+5rb, +10rb, …), catatan, dan jatuh tempo.
- **Saldo otomatis** per kontak beserta riwayat dan saldo berjalan. Transaksi bisa dihapus dengan tekan lama.
- **Dasbor**: total piutang, utang ke pemasok, jumlah yang lewat tempo, dan filter Belum lunas / Lewat tempo / Semua.
- **Tagih via WhatsApp** dengan tiga nada pesan (Halus, Netral, Tegas). Teks bisa diubah sebelum dikirim.
- **Pengingat harian** (WorkManager) untuk tempo hari ini dan besok.
- **Kunci PIN** (4–6 angka, di-hash dengan salt). Aplikasi terkunci lagi kalau ditinggal lebih dari 1 menit.
- **Backup dan pulihkan** ke berkas JSON lewat pemilih file Android (bisa disimpan ke Google Drive).
- Mata uang Rp, B$, atau RM, dengan kode negara WhatsApp yang sesuai.

## Teknologi

Kotlin, Jetpack Compose (Material 3), Room, DataStore, WorkManager, dan Navigation Compose. Min SDK 26 (Android 8.0), target SDK 35.

```
app/src/main/java/com/catatin/app/
├── data/        Room (kontak, transaksi), Repository + perhitungan saldo, Prefs, Backup
├── reminder/    Worker pengingat jatuh tempo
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

- Enkripsi database (SQLCipher) dan buka kunci dengan sidik jari
- Foto nota pada transaksi
- Ekspor laporan PDF/Excel, tagih massal, tautan rincian untuk pelanggan
- Sinkronisasi multi-perangkat dan akun karyawan
