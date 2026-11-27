# KAREN Launcher

Launcher peribadi Ketick untuk **Redmi Turbo 5 Max** (6.83", HyperOS 3 / Android 16).
Gaya Nothing OS + HUD Karen, palet OLED hitam-merah-biru, animasi imbasan.

## Ciri
- **Tema**: KAREN HUD, NOTHING OS (monokrom, titik merah, widget bulat, ikon mono), iOS (widget kaca, ikon squircle, dock, kabur). Tema meliputi launcher sahaja; UI sistem ikut app Tema HyperOS
- Jam dot-matrix 5x7 (titik `:` berkelip merah)
- Cincin bateri bertik (merah bila ≤20%), cuaca Open-Meteo (tanpa API key), lokasi boleh ubah
- **Swipe atas**: senarai app + carian laju (awalan, huruf awal, nama package). Butang Go = buka hasil pertama
- **Swipe bawah**: tarik panel notifikasi
- **Gestur bucu**: tarik dari mana-mana 4 bucu ke tengah untuk buka app pilihan (getaran bila "armed")
- Pin sampai 8 app ke home
- Sorok app + salin arahan `adb` untuk buang bloatware HyperOS
- **Mod navigasi**: GESTUR (swipe) atau BUTANG (butang APP / NOTIF / CFG di bawah)
- **Wallpaper**: hitam OLED, wallpaper sistem, atau gambar galeri + tahap gelap
- **Drawer**: susunan SENARAI / GRID / ABJAD, peralihan MENEGAK / MENDATAR / PUDAR / ZUM, ikon app (warna/monokrom) boleh on/off
- Garis bracket bucu boleh on/off (default off)
- Skrin CFG: semua tetapan + slot "MODUL KHAS" untuk ciri akan datang

## Build (dari telefon, tanpa PC)
1. Buat repo GitHub baru, push folder ini:
   ```sh
   cd karen-launcher
   git init && git add . && git commit -m "KAREN launcher v0.1"
   git branch -M main
   git remote add origin https://github.com/<user>/karen-launcher.git
   git push -u origin main
   ```
2. Tunggu Actions siap. APK terbit di **Releases** > `KAREN.apk`.
3. Pasang: buka APK, atau `adb install -r KAREN.apk`.
4. Buka KAREN > `[CFG]` > `JADIKAN LAUNCHER UTAMA`.

APK ditandatangani dengan `app/karen.jks` (kata laluan `karen123`), jadi build baru boleh update terus tanpa padam tetapan.
Kunci ini untuk kegunaan peribadi sahaja. Jangan guna untuk app yang diterbitkan.

## Guna
| Aksi | Hasil |
|---|---|
| Swipe atas | Senarai app |
| Swipe bawah | Notifikasi |
| Tarik dari bucu | Buka app bucu |
| Tekan lama app dalam senarai | Pin / sorok / set bucu / info / nyahpasang |
| Tekan lama app pin | Nyahpin |
| `[CFG]` | Tetapan |

## Buang bloatware
1. Sorok app dalam senarai (tekan lama > SOROK APP).
2. CFG > `SALIN ARAHAN ADB`.
3. Tampal dalam Termux yang sudah `adb connect`.
4. Pulihkan: `adb shell cmd package install-existing <package>`.

## Nota HyperOS
- HyperOS mungkin hadkan gestur skrin penuh atau animasi Recents bila launcher pihak ketiga digunakan.
- Jika swipe bawah tak buka notifikasi, ROM sekat API tersebut. Matikan dalam CFG.
- Bucu bawah: mula tarik sedikit di atas bar gestur sistem.

## Struktur
```
app/src/main/java/com/ketick/karen/
  MainActivity.kt   navigasi + muat semula senarai app
  HomeScreen.kt     jam, status, pin, gestur bucu/swipe
  DrawerScreen.kt   carian + menu tekan lama
  SettingsScreen.kt CFG + pemilih app bucu
  Hud.kt            tema, grid, imbasan, fon dot-matrix, bateri
  Store.kt          tetapan (SharedPreferences)
  Apps.kt           senarai/lancar app, carian
  Weather.kt        Open-Meteo
  Visuals.kt        wallpaper + ikon app
```
