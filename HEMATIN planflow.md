RANCANGAN APLIKASI HEMATIN

Hitung Estimasi & Manajemen Bensin

1\. Gambaran Umum Aplikasi

HEMATIN (Hitung Estimasi & Manajemen Bensin) merupakan aplikasi mobile berbasis Android yang dirancang untuk membantu pengguna memperkirakan kebutuhan bahan bakar dan biaya perjalanan, memantau aktivitas berkendara melalui sensor smartphone, serta memperoleh rekomendasi perjalanan yang lebih hemat BBM menggunakan Artificial Intelligence (AI).

Aplikasi ini mengintegrasikan GPS, peta digital, sensor perangkat, kalkulasi konsumsi bahan bakar, dan AI dalam satu platform.

2\. Tujuan Aplikasi

1\. Membantu pengguna memperkirakan jumlah BBM yang dibutuhkan sebelum melakukan perjalanan.  
2\. Menghitung estimasi biaya bahan bakar berdasarkan jarak perjalanan dan efisiensi kendaraan.  
3\. Memantau pergerakan dan aktivitas berkendara menggunakan sensor smartphone.  
4\. Membantu pengguna menemukan SPBU terdekat.  
5\. Memberikan rekomendasi berkendara hemat BBM menggunakan AI.  
6\. Menyediakan riwayat dan statistik pengeluaran bahan bakar.

3\. Sensor yang Digunakan

HEMATIN dirancang menggunakan lima jenis sensor, termasuk GPS.

No.\| Sensor\| Fungsi dalam Aplikasi  
1\| GPS (Global Positioning System)\| Mengambil lokasi pengguna, mengukur jarak perjalanan, mengetahui kecepatan, dan melacak rute.  
2\| Accelerometer\| Mendeteksi perubahan percepatan dan perlambatan gerakan smartphone untuk membantu menganalisis pola berkendara.  
3\| Gyroscope\| Mendeteksi perubahan rotasi atau kemiringan smartphone selama perjalanan.  
4\| Magnetometer\| Menentukan arah mata angin dan membantu menunjukkan orientasi pengguna pada peta.  
5\| Light Sensor\| Mengukur intensitas cahaya lingkungan untuk menyesuaikan tampilan aplikasi secara otomatis, misalnya mode terang dan gelap.

Penjelasan Penerapan Sensor

1\. GPS

\- Mengetahui posisi pengguna secara real-time.  
\- Mengukur jarak perjalanan.  
\- Menampilkan lokasi pengguna pada peta.  
\- Menghitung estimasi waktu perjalanan.  
\- Membantu menemukan SPBU terdekat.

2\. Accelerometer

\- Mendeteksi perubahan percepatan dan perlambatan gerakan.  
\- Membantu mengidentifikasi indikasi akselerasi mendadak.  
\- Menghasilkan indikator pola berkendara.

3\. Gyroscope

\- Mendeteksi perubahan orientasi dan rotasi smartphone.  
\- Mendukung analisis pergerakan saat berkendara.  
\- Membantu mendeteksi perubahan arah atau kemiringan perangkat.

4\. Magnetometer

\- Menentukan arah utara, selatan, timur, dan barat.  
\- Mendukung kompas digital.  
\- Membantu orientasi peta.

5\. Light Sensor

\- Membaca tingkat intensitas cahaya dalam satuan lux.  
\- Mengatur tampilan aplikasi berdasarkan kondisi pencahayaan.  
\- Membantu meningkatkan kenyamanan penggunaan aplikasi.

Catatan: Accelerometer dan gyroscope membaca gerakan smartphone, bukan kendaraan secara langsung. Agar analisis berkendara lebih relevan, smartphone perlu ditempatkan pada dudukan yang stabil di kendaraan. Sensor cahaya digunakan untuk adaptasi tampilan, bukan untuk menghitung konsumsi BBM.

4\. Rancangan Fitur Aplikasi

A. Smart Trip Planner (Perencanaan Perjalanan)

Fitur untuk merencanakan perjalanan berdasarkan lokasi awal dan tujuan.

Fungsi:

\- Mengambil lokasi awal melalui GPS.  
\- Memasukkan lokasi tujuan.  
\- Menampilkan rute pada peta digital.  
\- Menampilkan jarak dan estimasi waktu perjalanan.  
\- Menampilkan posisi pengguna selama perjalanan.  
\- Membandingkan alternatif rute apabila data rute tersedia.

B. Fuel Cost Calculator (Kalkulator BBM)

Fitur untuk menghitung estimasi kebutuhan bahan bakar dan biaya perjalanan.

Data yang dimasukkan:

\- Jenis kendaraan (motor atau mobil).  
\- Konsumsi BBM kendaraan (km/liter).  
\- Jenis bahan bakar.  
\- Harga BBM per liter.  
\- Jarak perjalanan.

Perhitungan:

Jumlah BBM:  
Liter \= Jarak perjalanan (km) ÷ Efisiensi kendaraan (km/liter)

Estimasi biaya:  
Biaya \= Jumlah BBM (liter) × Harga BBM per liter

Hasil yang ditampilkan:

\- Estimasi kebutuhan BBM.  
\- Estimasi biaya perjalanan.  
\- Estimasi biaya perjalanan pulang-pergi.  
\- Perbandingan biaya berdasarkan alternatif rute.

C. Driving Monitor (Pemantauan Berkendara)

Fitur untuk memantau aktivitas berkendara menggunakan sensor smartphone.

Informasi yang ditampilkan:

\- Kecepatan kendaraan berdasarkan GPS.  
\- Jarak perjalanan.  
\- Perubahan percepatan dan perlambatan.  
\- Perubahan rotasi smartphone.  
\- Arah perjalanan melalui kompas.  
\- Indikator pola berkendara.

Contoh hasil analisis:

\- Akselerasi mendadak terdeteksi.  
\- Perlambatan mendadak terdeteksi.  
\- Perjalanan relatif stabil.  
\- Perubahan arah terdeteksi.

Data ini digunakan sebagai indikator perilaku berkendara, bukan pengukuran langsung konsumsi BBM.

D. AI Fuel Assistant (Asisten AI)

Fitur berbasis Artificial Intelligence untuk memberikan rekomendasi dan analisis perjalanan.

Kemampuan AI:

\- Memberikan tips berkendara hemat BBM.  
\- Menganalisis estimasi biaya perjalanan.  
\- Membandingkan beberapa alternatif rute.  
\- Memberikan evaluasi pola berkendara berdasarkan data sensor yang telah diolah.  
\- Menjawab pertanyaan pengguna seputar perjalanan dan penghematan BBM.

Contoh:  
Pengguna mendapatkan rekomendasi untuk menjaga kecepatan tetap stabil dan menghindari akselerasi mendadak.

AI menggunakan data perjalanan, kendaraan, dan hasil perhitungan aplikasi sebagai konteks rekomendasi.

E. Nearby Fuel Station (SPBU Terdekat)

Fitur untuk membantu pengguna menemukan lokasi SPBU di sekitar.

Fungsi:

\- Menampilkan lokasi SPBU pada peta.  
\- Menampilkan jarak SPBU dari posisi pengguna.  
\- Menampilkan daftar SPBU terdekat.  
\- Memberikan petunjuk menuju SPBU pilihan.

F. Fuel History & Statistics (Riwayat dan Statistik)

Fitur untuk menyimpan dan menampilkan catatan perjalanan.

Informasi yang disimpan:

\- Tanggal perjalanan.  
\- Lokasi awal dan tujuan.  
\- Jarak perjalanan.  
\- Estimasi kebutuhan BBM.  
\- Estimasi biaya perjalanan.

Statistik yang ditampilkan:

\- Total jarak perjalanan.  
\- Total estimasi pengeluaran BBM.  
\- Riwayat perjalanan mingguan atau bulanan.  
\- Grafik pengeluaran bahan bakar.

5\. Rancangan Halaman Aplikasi

Halaman\| Isi dan Fungsi  
Splash Screen\| Logo dan identitas HEMATIN.  
Home\| Ringkasan perjalanan, estimasi biaya, dan akses fitur utama.  
Trip Planner\| Input tujuan, peta, rute, jarak, dan estimasi waktu.  
Fuel Calculator\| Input kendaraan, efisiensi, harga BBM, dan hasil kalkulasi.  
Driving Monitor\| Informasi GPS dan pembacaan lima sensor.  
AI Assistant\| Chat AI dan rekomendasi penghematan BBM.  
Nearby SPBU\| Peta dan daftar SPBU terdekat.  
History\| Riwayat perjalanan pengguna.  
Statistics\| Grafik jarak dan estimasi pengeluaran BBM.  
Vehicle Profile\| Data kendaraan dan efisiensi konsumsi BBM.  
Settings\| Pengaturan aplikasi dan tampilan.

Navigasi Utama

Aplikasi direncanakan menggunakan lima menu navigasi utama:

1\. Home  
2\. Trip  
3\. Monitor  
4\. AI Assistant  
5\. Profile

Fitur lain dapat diakses melalui halaman Home atau menu terkait.

6\. Alur Kerja Aplikasi

1\. Pengguna membuka aplikasi HEMATIN.  
2\. Pengguna mengatur profil kendaraan dan efisiensi konsumsi BBM.  
3\. Pengguna memasukkan lokasi tujuan.  
4\. Aplikasi mengambil lokasi awal melalui GPS dan menampilkan rute pada peta.  
5\. Aplikasi memperoleh jarak perjalanan dan menghitung estimasi kebutuhan BBM serta biaya.  
6\. Saat perjalanan berlangsung, aplikasi memantau posisi dan membaca sensor smartphone.  
7\. Data perjalanan diolah untuk menghasilkan indikator pola berkendara.  
8\. AI memberikan rekomendasi berdasarkan informasi perjalanan dan kendaraan.  
9\. Setelah perjalanan selesai, hasil perjalanan disimpan ke riwayat.  
10\. Pengguna dapat melihat statistik perjalanan dan estimasi pengeluaran BBM.

7\. Teknologi yang Digunakan

Komponen\| Teknologi  
Platform\| Android  
IDE\| Android Studio  
Bahasa Pemrograman\| Java  
UI Framework\| Android XML Views & Material Design 3  
GPS\| Fused Location Provider  
Sensor\| Android SensorManager  
Peta\| Google Maps SDK  
Data Rute\| Google Routes API atau layanan alternatif  
AI\| Gemini API  
Database Lokal\| Room Database  
Visualisasi Grafik\| Library grafik Android

8\. Gambaran Arsitektur Aplikasi

Aplikasi terdiri atas beberapa komponen utama:

\- Presentation Layer: Menampilkan halaman dan antarmuka aplikasi menggunakan Android XML Views, Fragments, dan Material Design 3 berbasis Java.  
\- Location & Map Layer: Mengelola GPS, lokasi, peta, jarak, dan rute perjalanan.  
\- Sensor Layer: Mengelola pembacaan accelerometer, gyroscope, magnetometer, dan light sensor.  
\- Calculation Layer: Mengolah jarak, efisiensi kendaraan, kebutuhan BBM, dan estimasi biaya.  
\- AI Layer: Menganalisis ringkasan data dan memberikan rekomendasi.  
\- Data Layer: Menyimpan profil kendaraan, riwayat, dan statistik menggunakan Room Database.

9\. Keunggulan dan Nilai Tambah Aplikasi

1\. Mengintegrasikan lima sensor smartphone dalam satu aplikasi.  
2\. Menggabungkan GPS dan peta digital untuk perencanaan perjalanan.  
3\. Menghitung estimasi kebutuhan dan biaya bahan bakar sebelum perjalanan.  
4\. Menggunakan AI untuk memberikan rekomendasi penghematan BBM.  
5\. Menyediakan pemantauan pola berkendara berbasis sensor.  
6\. Memiliki fitur pencarian SPBU terdekat.  
7\. Menyediakan riwayat dan statistik perjalanan.

10\. Batasan Sistem

\- Perhitungan BBM merupakan estimasi berdasarkan efisiensi kendaraan yang dimasukkan pengguna, bukan pengukuran langsung dari tangki kendaraan.  
\- Akurasi GPS dipengaruhi kondisi jaringan, perangkat, dan lingkungan.  
\- Analisis sensor bergantung pada posisi smartphone selama berkendara.  
\- Ketersediaan sensor dapat berbeda pada setiap perangkat.  
\- Rekomendasi AI bergantung pada kualitas data yang diberikan.  
\- Informasi SPBU bergantung pada ketersediaan dan kelengkapan sumber data peta.

Kesimpulan:

HEMATIN merupakan aplikasi mobile yang menggabungkan teknologi GPS, sensor smartphone, kalkulasi bahan bakar, peta digital, dan Artificial Intelligence untuk membantu pengguna merencanakan perjalanan, memperkirakan biaya BBM, memantau pola berkendara, serta memperoleh rekomendasi penghematan bahan bakar.