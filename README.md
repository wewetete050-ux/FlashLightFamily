# FAMILY X SPY

Nama proyek internal: **FlashlightFamily**. Nama aplikasi yang tampil di launcher: **FAMILY X SPY**.

Android Native Kotlin + Jetpack Compose, package `com.flashlightfamily`.

- `minSdk 26` (Android 8.0)
- `compileSdk 34`
- `targetSdk 34`
- MQTT over WSS: `wss://broker.hivemq.com:8884/mqtt`

## Identitas visual

- Nama aplikasi: **FAMILY X SPY**
- Tema: hitam dan merah neon bergaya cyber/hacker
- Ikon launcher: `app/src/main/res/mipmap-*/ic_launcher.png`
- Poster konsep: `branding/family-x-spy-poster.png`
- Package tetap `com.flashlightfamily` agar kompatibel dengan konfigurasi kode.

## Build APK tanpa Android Studio

Butuh JDK 17 dan Android SDK (GitHub Actions menyiapkannya otomatis).

```bash
chmod +x ./gradlew
./gradlew assembleRelease
```

APK keluaran: `app/build/outputs/apk/release/Family-X-Spy.apk`. Artifact GitHub Actions: `Family-X-Spy-APK`.

`gradlew` di paket ini adalah bootstrap shell kecil yang mengunduh Gradle 8.2.1 ketika belum ada di cache. File `gradle-wrapper.properties` disertakan, tetapi `gradle-wrapper.jar` resmi tidak dapat disertakan/dibuat di lingkungan penyusunan ini. GitHub Actions tetap dapat menjalankan `./gradlew` karena runner memiliki akses internet.

## Push melalui GitHub Codespaces dari HP

1. Buat repository kosong bernama `FlashlightFamily` di GitHub.
2. Buka repository → **Code** → **Codespaces** → **Create codespace**.
3. Upload `FlashlightFamily.zip` ke Codespaces, lalu di terminal:

```bash
unzip -o FlashlightFamily.zip
cd flashlight_family
chmod +x ./gradlew
git init
git add .
git commit -m "Initial FlashlightFamily project"
git branch -M main
git remote add origin https://github.com/USERNAME/FlashlightFamily.git
git push -u origin main
```

Ganti `USERNAME` dengan username GitHub. Workflow `.github/workflows/build.yml` berjalan saat push ke `main` atau melalui **Actions → Run workflow**. Unduh artifact `Family-X-Spy-APK` dari run yang selesai.

## Setup aplikasi

- Instal APK pada perangkat anak dan orang tua.
- Pilih peran, masukkan nama, dan gunakan Room Code yang sama.
- Berikan izin notifikasi. Perangkat anak juga perlu izin kamera untuk torch/foto.
- Anak mengaktifkan Device Admin dari tombol di aplikasi.

### Kiosk / Lock Task Mode

Lock Task penuh membutuhkan **Device Owner**. Aktivasi Device Admin biasa saja tidak cukup untuk memasukkan aplikasi ke allowlist Lock Task.

Pada perangkat uji milik sendiri yang baru di-reset dan belum diprovisikan dengan akun, instal APK lalu lakukan provisioning resmi melalui ADB:

```bash
adb shell dpm set-device-owner com.flashlightfamily/.FamilyDeviceAdminReceiver
```

Persyaratan provisioning berbeda menurut versi Android/OEM. Jangan jalankan pada perangkat yang belum dicadangkan karena provisioning Device Owner umumnya mensyaratkan kondisi setup awal/factory reset. Setelah menjadi Device Owner, `LockActivity` memasukkan aplikasi ke allowlist dan meminta `LOCK_TASK_FEATURE_NONE`. Back ditangani oleh `BackHandler`; Home/Overview, shade notifikasi, dan Global Actions UI dibatasi sesuai dukungan Android/OEM.

**Batasan hardware/OS:** aplikasi tidak dapat memblokir kombinasi tombol force-reboot, melepas baterai, atau menjamin semua tombol Power/Volume. Menonaktifkan Global Actions dapat menyembunyikan menu Power normal pada perangkat yang mendukungnya, tetapi bukan jaminan mencegah reboot paksa. Tombol volume tidak dijamin dapat ditelan oleh Activity. Android tetap memiliki kontrol darurat dan kebijakan sistem.

## Fitur yang tersedia

- Nama dan peran disimpan di SharedPreferences.
- Anak mengirim heartbeat MQTT setiap 15 detik; dashboard orang tua menandai online jika heartbeat kurang dari 45 detik.
- Senter dan blink 200/400/800 ms memakai `CameraManager.setTorchMode()` melalui foreground service dengan notifikasi permanen.
- Perintah lock mengirim `pinHash` + `pinSalt` (SHA-256), bukan PIN mentah. PIN anak diverifikasi lokal. PIN 4–8 digit; setelah tiga kegagalan ada jeda 30 detik.
- Lock screen menampilkan nama pengirim dan pesan maksimal 200 karakter. Unlock tersedia melalui PIN atau perintah MQTT.
- Reminder memakai notifikasi prioritas tinggi, layar reminder, dan getaran.
- Permintaan foto muncul sebagai notifikasi IZINKAN/TOLAK. CameraX hanya aktif setelah tindakan IZINKAN dan izin kamera Android. Anak melihat preview, indikator notifikasi, teks `Kamera aktif - diminta orang tua`, lalu menekan tombol ambil foto sendiri.
- Foto kecil (di bawah 180 KB) dikirim base64 melalui MQTT dan ditampilkan pada dashboard orang tua.
- `BootReceiver` mencoba memulihkan koneksi MQTT berdasarkan konfigurasi tersimpan setelah `BOOT_COMPLETED`. Eksekusi command/torch dari background dapat dibatasi Android; aplikasi tidak memaksa membuka layar atau menyalakan kamera saat boot.

## Batasan penting dan keamanan

1. HiveMQ public broker bukan layanan privat keluarga. Room Code bukan autentikasi; siapa pun yang mengetahui topic dapat membaca/mengirim pesan. Hash PIN yang dikirim tetap dapat diserang secara offline. Gunakan broker privat dengan akun/ACL dan autentikasi pesan untuk pemakaian sungguhan. Jangan gunakan broker publik untuk foto atau perintah sensitif.
2. Foto base64 melalui MQTT hanya demo untuk payload kecil. Untuk produksi gunakan backend privat/Firebase Storage dengan aturan akses yang ketat.
3. Android 14 membatasi camera foreground service yang dimulai dari background. Perintah torch jarak jauh dapat gagal jika sistem menolak start service; pengguna perlu membuka aplikasi/menyetujui izin sesuai kondisi perangkat.
4. Foreground Service mengurangi kemungkinan proses dihentikan tetapi tidak menjamin berjalan selamanya. OEM dapat menerapkan optimasi baterai tambahan.
5. BootReceiver hanya mencoba reconnect MQTT; Android dapat membatasi eksekusi background. Tidak ada auto-lock paksa setelah reboot.
6. `DevicePolicyManager.lockNow()` mengaktifkan keyguard sistem, yang berbeda dari layar PIN khusus aplikasi. Layar PIN keluarga memakai Activity + Lock Task Mode; jangan menganggapnya sebagai pengganti kunci layar sistem atau solusi keamanan darurat.
7. Tidak ada pengambilan foto tanpa persetujuan, penyembunyian indikator privasi, perekaman diam-diam, anti-uninstall, atau bypass pengamanan Android.

## Topic dan payload

Topic: `fl/{ROOM_CODE}/msg`.

Heartbeat anak:

```json
{"type":"heartbeat","kidId":"...","kidName":"Adik","ts":1730000000000}
```

Command lock memakai `pinHash` dan `pinSalt`:

```json
{"type":"cmd","action":"lock","target":"KID_ID","pinHash":"SHA256_HEX","pinSalt":"RANDOM_SALT","text":"Udah ya main HP nya","by":"Ayah"}
```

Action yang dikenali: `flash_on`, `flash_off`, `blink`, `blink_stop`, `lock`, `unlock`, `reminder`, `minta_foto`.

## Tampilan FAMILY X SPY

Aplikasi memiliki dua tema yang dapat diganti dari tombol mode di pojok kanan atas:

- **Mode Normal**: tema hitam-merah neon dengan latar animasi kode merah yang bergerak (efek code-rain native Compose, bukan file video).
- **Mode 3D Comic**: tema kertas komik terang, pola halftone, sudut panel kotak, dan garis tepi hitam tebal pada bingkai/panel utama.

Pilihan tema disimpan secara lokal di SharedPreferences (`ui_mode`).


## Signing APK untuk instalasi

Workflow GitHub Actions sekarang menghasilkan APK yang ditandatangani dan memverifikasi tanda tangannya sebelum mengunggah artifact.

- Untuk tes pertama tanpa konfigurasi tambahan, workflow memakai debug signing bawaan Android. APK dapat diinstal sebagai aplikasi baru, tetapi kunci debug runner dapat berbeda pada build berikutnya; APK berikutnya mungkin tidak dapat dipasang sebagai pembaruan di atas APK sebelumnya.
- Untuk tanda tangan yang konsisten antar-build, buat keystore milik proyek dan simpan nilainya sebagai GitHub Actions Secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, dan `ANDROID_KEY_PASSWORD`. Jangan unggah file keystore atau password ke repository publik.
- `minSdk 26` sudah mendukung Android 10 (API 29); tidak diturunkan karena konfigurasi saat ini sudah kompatibel. `targetSdk 34` juga tidak dengan sendirinya mencegah instalasi pada Android 10.

Jika Android menampilkan “Aplikasi tidak terinstal”, periksa pesan detail installer dan hasil verifikasi APK. Keberhasilan build/signature saja belum membuktikan kompatibilitas semua perangkat.
