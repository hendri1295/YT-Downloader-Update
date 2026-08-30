# Call Blocker (Pemblokir Panggilan) — Android + Kotlin

Aplikasi Android **pemblokir panggilan** yang bekerja sepenuhnya **offline**, ringan, dan
memblokir panggilan masuk **sebelum dering** menggunakan API resmi Android
`CallScreeningService` (API 24+). Tidak ada database crowdsourced, tidak ada internet,
tidak ada trik refleksi yang rapuh.

> Dibangun dengan Kotlin, Jetpack Compose (Material 3), Room, DataStore, dan arsitektur MVVM.

---

## Daftar Isi
1. [Fitur](#fitur)
2. [Cara kerja pemblokiran](#cara-kerja-pemblokiran)
3. [Struktur proyek](#struktur-proyek)
4. [Setup & menjalankan](#setup--menjalankan)
5. [Izin (permissions)](#izin-permissions)
6. [Alur pengguna pertama kali](#alur-pengguna-pertama-kali)
7. [Testing](#testing)
8. [Panduan debugging](#panduan-debugging)
9. [Catatan desain & keterbatasan](#catatan-desain--keterbatasan)

---

## Fitur
- ✅ Blokir **nomor tertentu** (exact match), toleran terhadap format (`+62`, spasi, tanda hubung).
- ✅ Blokir berdasarkan **prefix/awalan** (mis. `0812`, `0821`).
- ✅ Blokir **nomor tidak dikenal / private** (tanpa caller ID).
- ✅ **Blokir sebelum dering** di Android 7+ via `CallScreeningService`.
- ✅ **Riwayat panggilan diblokir** (nomor, alasan, SIM, waktu).
- ✅ **Dukungan dual SIM** — pemblokiran berlaku di kedua slot, dan slot dicatat di riwayat.
- ✅ UI sederhana: daftar blokir + toggle aktif/nonaktif, riwayat, pengaturan.
- ✅ **Ekspor/Impor** daftar blokir (JSON) via Storage Access Framework.
- ✅ **Notifikasi** saat panggilan diblokir.
- ✅ **Shortcut** "blokir nomor terakhir yang diblokir" secara permanen.

## Cara kerja pemblokiran

Aplikasi ini **tidak** memakai `BroadcastReceiver` + `endCall()` lewat refleksi. Pendekatan
lama itu:
- Membutuhkan `MODIFY_PHONE_STATE` (izin level sistem yang tidak diberikan ke aplikasi biasa),
- Menggunakan API tersembunyi yang diblokir sejak Android 9 (Pie), dan
- Baru berjalan **setelah** telepon mulai berdering.

Sebagai gantinya kita memakai **`android.telecom.CallScreeningService`** — API resmi sejak
API 24. Setelah aplikasi menjadi *call screening app*, sistem memanggil `onScreenCall()`
untuk **setiap** panggilan masuk **sebelum berdering**. Di dalamnya kita mengevaluasi nomor
terhadap aturan pengguna dan, jika cocok, mengembalikan `CallResponse` dengan
`setDisallowCall(true).setRejectCall(true)` — panggilan ditolak diam-diam.

```
Panggilan masuk
      │
      ▼
CallScreeningService.onScreenCall(Call.Details)   ← sebelum dering
      │  ambil nomor + slot SIM (accountHandle)
      ▼
BlockDecider.decide(nomor, aturan, blockUnknown)  ← logika murni (unit-tested)
      │
   diblokir? ── ya ─▶ respondToCall(disallow+reject)  +  catat riwayat  +  notifikasi
      │
      └── tidak ─▶ respondToCall(allow)  → telepon berdering normal
```

Perbedaan versi Android:
- **API 24–28**: sistem otomatis mengikat (bind) ke setiap `CallScreeningService` yang
  dideklarasikan — tidak perlu izin peran khusus.
- **API 29+ (Android 10+)**: aplikasi harus memegang **`RoleManager.ROLE_CALL_SCREENING`**.
  Aplikasi meminta peran ini lewat dialog sistem (lihat `CallScreeningRole.kt` &
  layar Pengaturan).

## Struktur proyek

```
app/src/main/java/com/hendri/callblocker/
├── CallBlockerApp.kt                 # Application = container dependency sederhana (tanpa Hilt)
├── data/
│   ├── model/                        # BlockedNumber, BlockedCallLog, BlockType
│   ├── local/                        # Room: AppDatabase, DAO, Converters
│   ├── prefs/SettingsDataStore.kt    # DataStore untuk pengaturan global
│   └── repository/BlockerRepository.kt   # sumber kebenaran tunggal + ekspor/impor JSON
├── domain/BlockDecider.kt            # LOGIKA PEMBLOKIRAN MURNI (dapat di-unit-test di JVM)
├── service/
│   ├── CallBlockingService.kt        # CallScreeningService — inti aplikasi
│   └── BlockNotifier.kt              # notifikasi "panggilan diblokir"
├── ui/
│   ├── MainActivity.kt               # Compose + navigasi bawah + permintaan peran/izin
│   ├── CallScreeningRole.kt          # helper ROLE_CALL_SCREENING
│   ├── AppViewModelProvider.kt       # factory ViewModel
│   ├── blocklist/  history/  settings/   # tiap layar: Screen + ViewModel
│   └── theme/                        # tema Material 3
└── util/PhoneNumberUtils.kt          # normalisasi & pencocokan nomor

app/src/test/java/.../BlockDeciderTest.kt   # unit test logika pemblokiran
```

**Arsitektur:** MVVM. UI (Compose) → ViewModel (StateFlow) → Repository → Room/DataStore.
`CallBlockingService` memakai `Repository` + `BlockDecider` yang sama dengan UI, sehingga
aturan konsisten di seluruh aplikasi.

## Setup & menjalankan

Prasyarat: **Android Studio (Ladybug/2024.2+)**, JDK 17, Android SDK API 34.

1. Buka folder proyek ini di Android Studio (`File ▸ Open`).
2. Biarkan Gradle sync selesai (mengunduh dependency pertama kali butuh internet).
3. Pilih perangkat/emulator **Android 7.0 (API 24) atau lebih tinggi**.
4. Klik **Run ▶**.

Atau lewat terminal:
```bash
./gradlew assembleDebug        # build APK debug
./gradlew installDebug         # pasang ke perangkat/emulator yang terhubung
./gradlew test                 # jalankan unit test JVM (BlockDeciderTest)
```

> Gradle wrapper (`gradlew`) sudah disertakan (Gradle 8.11.1), jadi tidak perlu memasang
> Gradle secara global.

Versi kunci (lihat `gradle/libs.versions.toml`): AGP 8.7.3 · Kotlin 2.1.0 · compileSdk 34 ·
minSdk 24 · Room 2.6.1 · Compose BOM 2024.12.01.

## Izin (permissions)

Dideklarasikan di `AndroidManifest.xml`:

| Izin | Untuk apa | Catatan |
|------|-----------|---------|
| `READ_PHONE_STATE` | Membaca status panggilan & slot SIM | Runtime |
| `POST_NOTIFICATIONS` | Notifikasi panggilan diblokir | Runtime, **hanya API 33+** |
| `READ_CONTACTS` | (opsional) allow-list kontak dikenal | Runtime |
| `BIND_SCREENING_SERVICE` | Melindungi service agar hanya OS yang bisa bind | Deklarasi pada `<service>` |

**Sengaja TIDAK dipakai:** `SYSTEM_ALERT_WINDOW`, `MODIFY_PHONE_STATE`,
`ANSWER_PHONE_CALLS`. Dengan `CallScreeningService`, semuanya tidak diperlukan — inilah
yang membuat aplikasi tetap ringan dan lolos kebijakan Play Store.

## Alur pengguna pertama kali
1. Buka aplikasi → tab **Pengaturan**.
2. Tekan **"Set as call screening app"** (Android 10+). Setujui dialog sistem.
3. Izinkan **notifikasi** saat diminta (Android 13+).
4. Ke tab **Block list**, tekan **+**, pilih tipe (Exact / Prefix / Unknown), isi nomor, **Add**.
5. Selesai. Panggilan yang cocok akan ditolak diam-diam dan muncul di tab **History**.

## Testing
- **Unit test (JVM, cepat):** `./gradlew test` menjalankan `BlockDeciderTest` yang menguji
  exact match, kesetaraan format nasional/internasional, prefix, dan nomor tak dikenal.
- **Uji manual di emulator:** buka **Dialer** emulator lain / gunakan panel *Extended
  controls ▸ Phone ▸ "Call device"* untuk mensimulasikan panggilan masuk dari nomor uji,
  lalu verifikasi panggilan tertolak dan tercatat di History.
- **Uji nomor tak dikenal:** simulasikan panggilan tanpa nomor, aktifkan
  "Block unknown numbers" di Pengaturan.

## Panduan debugging

### 1) Panggilan tetap masuk meskipun sudah diblokir
- **Aplikasi belum jadi call screening app (Android 10+).** Cek di tab Pengaturan; statusnya
  harus "Active". Jika tidak, tekan tombol set peran. Verifikasi di
  *Settings ▸ Apps ▸ Default apps ▸ Caller ID & spam app* (nama menu berbeda antar OEM).
- **Master switch / aturan nonaktif.** Pastikan "Enable blocking" ON dan toggle aturan hijau.
- **Format nomor tidak cocok.** Aturan dinormalisasi (hanya digit + `+`). Untuk exact match,
  cek Logcat: `adb logcat -s CallBlockingService`. Utilitas `PhoneNumberUtils` mencocokkan
  digit belakang agar `081234567890` ≡ `+6281234567890`; jika kasus Anda berbeda, tambahkan
  aturan **Prefix**.
- **OEM agresif (MIUI/EMUI/ColorOS).** Sebagian menahan binding service di background.
  Matikan optimasi baterai untuk aplikasi ini: *Settings ▸ Battery ▸ Unrestricted*.
- **Hanya satu app yang bisa jadi screener.** Jika ada app anti-spam lain memegang peran,
  aplikasi ini tidak akan dipanggil. Set aplikasi ini sebagai screener.

### 2) Permission tidak berfungsi di Android versi terbaru
- **`POST_NOTIFICATIONS` (API 33+)** adalah izin runtime — harus diminta saat runtime
  (sudah ditangani di `MainActivity`). Jika ditolak, notifikasi tidak muncul tetapi
  pemblokiran tetap jalan.
- **Peran call-screening dicabut setelah update OS/app.** Minta ulang lewat tombol di
  Pengaturan. Aplikasi mengecek ulang status peran setiap `onResume`.
- **`isRoleHeld` selalu false di API < 29.** Itu benar — di API 24–28 tidak ada konsep peran;
  `CallScreeningRole.isHeld()` mengembalikan `true` (binding otomatis).

### 3) Aplikasi force close saat menerima panggilan
- **Query DB di main thread.** Sudah dihindari: `onScreenCall` menjalankan pekerjaan di
  coroutine `Dispatchers.IO`. Jangan pindahkan akses Room ke main thread.
- **Selalu panggil `respondToCall`.** Jika tidak, telepon "menggantung". Semua cabang di
  `CallBlockingService` memanggilnya, dan blok `try/catch` memaksa *allow* bila terjadi error
  (panggilan tidak pernah hilang karena bug).
- **`NullPointerException` pada nomor.** Nomor bisa `null`/kosong (private). `BlockDecider`
  memperlakukan kosong sebagai "unknown", bukan crash.
- **Lihat stack trace:** `adb logcat -s CallBlockingService AndroidRuntime`.

## Catatan desain & keterbatasan
- **Offline-only.** Tidak ada jaringan, tidak ada database crowdsourced. Daftar blokir tidak
  pernah meninggalkan perangkat (kecuali Anda mengekspornya sendiri).
- **Satu screener per perangkat.** Batasan OS, bukan aplikasi.
- **Room `fallbackToDestructiveMigration`.** Untuk kesederhanaan pengembangan; ganti dengan
  migrasi nyata sebelum rilis produksi bila skema berubah.
- **Ikon** memakai vector drawable (tanpa aset PNG biner) agar repo tetap ringan.

---

_Kode ditulis agar bersih, terstruktur, dan siap dijalankan di Android Studio._
