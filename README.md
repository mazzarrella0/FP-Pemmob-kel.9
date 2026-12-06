# HEMATIN — Hitung Estimasi & Manajemen Bensin

**Final Project Pemrograman Mobile — Kelompok 9**  
Repositori: [mazzarrella0/FP-Pemmob-kel.9](https://github.com/mazzarrella0/FP-Pemmob-kel.9) | Pelacakan Tugas: [Issue #2](https://github.com/mazzarrella0/FP-Pemmob-kel.9/issues/2)

HEMATIN adalah aplikasi Android berbasis **Java** yang membantu pengguna memperkirakan kebutuhan bahan bakar (liter) dan biaya perjalanan (Rupiah), merencanakan rute perjalanan beserta alternatif rute di peta interaktif, memantau pola berkendara melalui **5 sensor smartphone**, menemukan **SPBU terdekat**, mencatat **riwayat & grafik statistik pengeluaran BBM** secara lokal dengan **Room Database**, serta memberikan rekomendasi penghematan BBM menggunakan **AI Assistant (Gemini API)**.

---

## Cara Membuka & Menjalankan di Android Studio

1. Buka **Android Studio** -> pilih **Open** -> arahkan ke folder repositori `FP-Pemmob-kel.9`.
2. Tunggu proses **Gradle Sync** selesai (`Gradle 9.6.0`, `AGP 9.4.1`, `Java 11`).
3. *(Opsional)* Untuk mengaktifkan layanan cloud **Gemini API** dan **Google Routes API**, tambahkan kunci pada `local.properties` (tidak ikut ter-commit ke Git) **atau** masukkan langsung dari menu **Pengaturan** di dalam aplikasi:
   ```properties
   GEMINI_API_KEY=isi_api_key_gemini_anda
   MAPS_API_KEY=isi_api_key_google_maps_routes_anda
   ```
   > Tanpa kunci API sekalipun, aplikasi tetap berjalan penuh menggunakan peta interaktif **OSMDroid (OpenStreetMap)**, layanan rute **OSRM** (dengan dukungan alternatif rute), pencarian SPBU **Overpass API**, serta **Asisten Kontekstual Lokal**.
4. Jalankan pada perangkat Android fisik atau Emulator (`minSdk 24`, `targetSdk 37`) dengan menekan tombol **Run ('app')**.

---

## Navigasi Utama & Halaman Aplikasi

Aplikasi menyediakan **5 menu navigasi utama (`BottomNavigationView`)** pada `MainActivity` serta halaman fitur pendukung sesuai *HEMATIN planflow.md*:

1. **Splash Screen** (`SplashActivity`) — Identitas visual dan pengantar HEMATIN.
2. **Home** (`HomeFragment`) — Ringkasan total jarak & biaya BBM dari Room, profil kendaraan aktif, pembacaan cepat *Light Sensor*, pintasan seluruh fitur, dan ringkasan batasan sistem.
3. **Trip** (`TripFragment`) — *Smart Trip Planner* dengan pengambilan titik awal GPS, pencarian tujuan, peta digital interaktif, perbandingan jarak/waktu/liter/biaya antar alternatif rute, penyimpanan ke riwayat, dan integrasi navigasi eksternal.
4. **Monitor** (`MonitorFragment`) — *Driving Monitor* real-time untuk 5 sensor perangkat + indikator pola berkendara + mode **Simulasi Berkendara** untuk pengujian di emulator.
5. **AI Assistant** (`AiAssistantFragment`) — Chat rekomendasi penghematan BBM berbasis konteks kendaraan aktif, rute/kalkulasi terakhir, riwayat Room, dan evaluasi sensor melalui **Gemini API** (beserta fallback kontekstual lokal).
6. **Profile** (`ProfileFragment`) — Manajemen CRUD profil kendaraan di **Room Database** (Motor/Mobil, jenis BBM, efisiensi `km/liter`, harga `Rp/liter`).
7. **Fuel Calculator** (`FuelCalculatorActivity`) — Kalkulator BBM mandiri dengan rincian rumus eksplisit, biaya sekali jalan, pulang-pergi, dan perbandingan skema alternatif rute.
8. **Nearby SPBU** (`NearbySpbuActivity`) — Peta dan daftar SPBU terdekat berdasarkan jarak GPS beserta tombol petunjuk arah.
9. **History & Statistics** (`HistoryStatsActivity`) — Riwayat perjalanan tersimpan dengan filter Mingguan (7 hari), Bulanan (30 hari), dan Semua, disertai grafik batang pengeluaran BBM (`FuelExpenseChartView`).
10. **Settings & Batasan Sistem** (`SettingsActivity`) — Pengaturan adaptasi otomatis mode terang/gelap dari *Light Sensor*, pilihan tema manual, input kunci API opsional, serta penjelasan lengkap batasan sistem.

---

## Rumus Perhitungan BBM

Sesuai *HEMATIN planflow.md* (`FuelCalculator.java`):

- **Jumlah BBM (Liter)** = `Jarak perjalanan (km) ÷ Efisiensi kendaraan (km/liter)`
- **Estimasi Biaya (Rp)** = `Jumlah BBM (liter) × Harga BBM per liter`
- **Estimasi Pulang-Pergi** = `2 × Jumlah BBM` dan `2 × Estimasi Biaya`

---

## Penerapan 5 Sensor & Penanganan Ketersediaan

| No | Sensor | Implementasi Teknis | Fungsi & Penanganan Ketersediaan |
|---|---|---|---|
| 1 | **GPS** | `FusedLocationProviderClient` | Mengambil koordinat awal, kecepatan (`km/jam`), jarak perjalanan (`km`), dan pencarian SPBU terdekat. Menangani kondisi izin ditolak / sinyal belum terkunci dengan titik referensi yang jelas. |
| 2 | **Accelerometer** | `Sensor.TYPE_ACCELEROMETER` (filter gravitasi) | Mendeteksi percepatan & perlambatan linier (`m/s²`) untuk indikator *akselerasi mendadak* dan *perlambatan mendadak*. Menampilkan status apabila sensor tidak tersedia. |
| 3 | **Gyroscope** | `Sensor.TYPE_GYROSCOPE` | Mendeteksi kecepatan sudut rotasi (`rad/s`) untuk indikator perubahan arah/kemiringan tajam. Menampilkan status apabila sensor tidak tersedia. |
| 4 | **Magnetometer** | `Sensor.TYPE_MAGNETIC_FIELD` + matriks rotasi | Menghitung azimuth (`0°–360°`) dan arah mata angin pada kompas digital (`CompassDialView`). |
| 5 | **Light Sensor** | `Sensor.TYPE_LIGHT` (`AmbientLightThemeManager`) | Membaca intensitas cahaya (`lux`) untuk menyesuaikan mode gelap/terang secara otomatis (dengan *hysteresis*), bukan untuk menghitung konsumsi BBM. |

---

## Matriks Kesesuaian (*Conformation Matrix* — Planflow & Issue #2)

| Kebutuhan (*HEMATIN planflow.md* & Issue #2) | Status | Komponen Implementasi |
|---|---|---|
| Menggunakan bahasa pemrograman **Java** di Android Studio | Sesuai | Seluruh kelas pada `app/src/main/java/com/kel9/hematin/**` |
| Navigasi utama: `Home`, `Trip`, `Monitor`, `AI Assistant`, `Profile` | Sesuai | `MainActivity.java`, `res/menu/bottom_nav_menu.xml` |
| Profil kendaraan & kalkulator estimasi liter + biaya sesuai rumus | Sesuai | `ProfileFragment.java`, `FuelCalculator.java`, `FuelCalculatorActivity.java` |
| Perencanaan perjalanan GPS, peta, jarak, waktu, & alternatif rute | Sesuai | `TripFragment.java`, `RoutingAndGeocodingService.java`, `RouteOptionAdapter.java` |
| Pemantauan 5 sensor + indikator pola berkendara + catatan gerakan ponsel | Sesuai | `MonitorFragment.java`, `MultiSensorController.java`, `DrivingPatternAnalyzer.java` |
| Pencarian SPBU terdekat, riwayat perjalanan, statistik & grafik biaya | Sesuai | `NearbySpbuActivity.java`, `NearbySpbuService.java`, `HistoryStatsActivity.java`, `FuelExpenseChartView.java` |
| Asisten AI dengan konteks kendaraan & ringkasan perjalanan (Gemini API) | Sesuai | `AiAssistantFragment.java`, `GeminiAssistantService.java` |
| Penyimpanan lokal menggunakan **Room Database** | Sesuai | `HematinDatabase.java`, `VehicleProfileEntity.java`, `TripRecordEntity.java` |
| Penanganan izin lokasi/sensor tidak tersedia & penyampaian batasan sistem | Sesuai | `MonitorFragment.java`, `TripFragment.java`, `NearbySpbuActivity.java`, `SettingsActivity.java` |
