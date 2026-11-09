# BAGIAN BAB 3: FLOWCHART & TIME SCHEDULE APLIKASI JADWALSTUDIO
> **Petunjuk Penggunaan:**  
> Bagian ini sudah disusun sesuai kaidah penulisan karya ilmiah/laporan tugas perancangan perangkat lunak. Anda dapat langsung menyalin (*copy-paste*) teks narasi, tabel, dan menyisipkan file gambar pendukung yang telah di-generate ke dalam dokumen Google Docs tim Anda.
>
> **File Gambar Siap Sisipkan (Drag & Drop ke Google Docs):**
> 1. `docs_bab3/3.2_diagram_flowchart_manual.png`
> 2. `docs_bab3/3.3_diagram_flowchart_sistem.png`
> 3. `docs_bab3/3.13_time_schedule_gantt.png`

---

## 3.2 Diagram Flowchart Manual

### 1. Deskripsi Prosedur Berjalan (As-Is)
Diagram flowchart manual menggambarkan alur kerja operasional pengelolaan jadwal pelajaran dan penugasan yang saat ini berlangsung sebelum diimplementasikannya aplikasi JadwalStudio. Alur ini melibatkan tiga entitas utama, yaitu Guru/Dosen sebagai pemberi instruksi, Siswa/Mahasiswa mandiri atau ketua kelompok sebagai pengelola utama tugas, serta Anggota Kelompok sebagai rekan pengerjaan.

![Gambar 3.2 Diagram Flowchart Manual](3.2_diagram_flowchart_manual.png)
**Gambar 3.2 Diagram Flowchart Manual Pengelolaan Jadwal dan Tugas**

### 2. Narasi Langkah-Langkah Alur Kerja Manual
Berdasarkan Gambar 3.2 di atas, tahapan operasional sistem yang berjalan adalah sebagai berikut:

1. **Pemberian Informasi Jadwal & Tugas**: Guru atau dosen memberikan silabus jadwal pelajaran serta instruksi tugas di dalam kelas secara lisan, melalui papan tulis, atau via pesan *broadcast* di grup obrolan instan (WhatsApp).
2. **Pencatatan Konvensional**: Siswa mencatat informasi jadwal dan tugas secara manual pada buku agenda tulis atau aplikasi memo catatan pribadi pada ponsel pintar masing-masing.
3. **Pengambilan Keputusan Jenis Tugas**:
   * **Jika Tugas Individu**: Siswa mengerjakan tugas secara mandiri tanpa adanya pengingat batas waktu (*deadline reminder*) terstruktur. Kondisi ini rentan menyebabkan siswa melupakan tenggat waktu pengumpulan apabila catatan fisik tertinggal atau terlupakan.
   * **Jika Tugas Kelompok**:
     * Siswa berinisiatif membuat grup obrolan baru di aplikasi perpesanan dan mengundang rekan sekelas.
     * Anggota kelompok mengonfirmasi keikutsertaan dan bergabung ke dalam ruang obrolan.
     * Diskusi pembagian penugasan dilakukan melalui deretan pesan teks percakapan yang panjang. Hal ini sering menimbulkan ketidakjelasan batas tanggung jawab setiap anggota.
     * Anggota kelompok mengerjakan bagian tugasnya masing-masing tanpa adanya sarana monitoring status progres yang seragam (*To Do, In Progress, Done*).
     * Antaranggota harus menanyakan status pengerjaan secara berulang di grup obrolan untuk mengetahui kesiapan berkas tugas.
     * Anggota mengirimkan berkas hasil kerja secara terpisah-pisah melalui obrolan chat atau tautan Google Drive yang mudah tertimbun oleh obrolan baru.
     * Ketua kelompok harus menyatukan dan mengompilasi seluruh dokumen secara manual, yang sering memicu kesalahan format dokumen dan duplikasi versi file.
4. **Penyerahan Hasil Tugas**: Siswa menyerahkan hasil akhir tugas (baik individu maupun kompilasi kelompok) kepada guru atau dosen pengampu.
5. **Pemeriksaan & Penilaian**: Guru menerima berkas pengerjaan, melakukan verifikasi kelengkapan, dan memberikan nilai akhir. Alur kerja manual dinyatakan selesai.

### 3. Analisis Kelemahan Sistem Berjalan
Dari identifikasi prosedur manual di atas, ditemukan beberapa kelemahan kritis yang melatarbelakangi perancangan sistem JadwalStudio:
* **Tidak Ada Validasi Bentrok Jadwal**: Siswa kerap menyusun jadwal les, kegiatan organisasi, atau pelajaran tanpa validasi otomatis, sehingga memicu jadwal yang bertumpuk pada rentang jam yang sama.
* **Tingginya Angka Keterlambatan (*Overdue*)**: Catatan manual tidak menyediakan indikator urgensi visual (seperti peringatan otomatis 3 hari menjelang tenggat waktu), sehingga tugas-tugas kritis sering terabaikan.
* **Fragmentasi Informasi Penugasan Kelompok**: Berkas pengerjaan tercecer di riwayat obrolan media sosial, tidak ada notulensi rapat yang terarsip rapi, dan tidak ada metrik terukur untuk menilai kontribusi nyata dari masing-masing anggota kelompok.

---

## 3.3 Diagram Flowchart Sistem

### 1. Deskripsi Prosedur Sistem Usulan (To-Be)
Diagram flowchart sistem menggambarkan alur logika operasional aplikasi JadwalStudio berbasis Android Native (dibangun menggunakan Kotlin dan Jetpack Compose) yang terintegrasi secara *real-time* ke basis data Supabase PostgreSQL Cloud. Alur ini mencakup tiga swimlane pemrosesan: Pengguna (*Student*), Antarmuka Klien Aplikasi (*JadwalStudio Client*), dan Layanan *Backend* & Database (*Supabase*).

![Gambar 3.3 Diagram Flowchart Sistem](3.3_diagram_flowchart_sistem.png)
**Gambar 3.3 Diagram Flowchart Sistem JadwalStudio**

### 2. Narasi Langkah-Langkah Alur Kerja Sistem Usulan
Berdasarkan Gambar 3.3, rangkaian proses kerja sistem aplikasi JadwalStudio terbagi menjadi beberapa tahapan utama:

#### A. Inisialisasi & Autentikasi Sesi
1. Pengguna membuka aplikasi JadwalStudio pada perangkat Android.
2. Sistem secara otomatis memeriksa keberadaan token sesi aktif pada media penyimpanan aman perangkat (*AndroidKeyStore AES-256-GCM*).
3. **Pengecekan Validitas Sesi**:
   * Jika sesi **Tidak Ditemukan / Kadaluarsa**: Aplikasi mengarahkan pengguna ke layar Login/Register. Pengguna memasukkan email dan kata sandi. Supabase Auth melakukan validasi kredensial pengguna, menerbitkan JSON Web Token (JWT) yang aman, dan menyimpannya ke perangkat.
   * Jika sesi **Valid**: Aplikasi langsung memanggil Remote Procedure Call (RPC) `get_app_state()` ke Supabase untuk mengunduh status terbaru jadwal, tugas, dan kelompok dengan penyaringan hak akses *Row Level Security* (RLS).
4. Layar **Dashboard Utama** ditampilkan dengan ringkasan persentase penyelesaian tugas (*Completion %*), jadwal pelajaran terdekat, indikator otomatis tugas *Overdue* (berwarna merah jika tenggat waktu telah terlewati), dan daftar tugas berprioritas tinggi.

#### B. Eksekusi Fitur Utama Aplikasi
Pengguna dapat memilih salah satu dari tiga modul utama melalui navigasi aplikasi:

1. **Modul Manajemen Jadwal Pelajaran**:
   * Pengguna membuka tab Jadwal (Senin – Minggu) dan menekan tombol tambah jadwal.
   * Pengguna menginputkan data: Mata Pelajaran, Hari, Jam Mulai, Jam Selesai, Ruangan, dan Nama Guru.
   * **Validasi Logika Waktu**: Sistem memeriksa apakah Jam Selesai lebih besar dari Jam Mulai.
   * **Validasi Anti-Bentrok**: Sistem memverifikasi apakah rentang jam tersebut bertumpang tindih (*overlap*) dengan jadwal pelajaran lain milik pengguna pada hari yang sama.
     * Jika **Bentrok**: Sistem menolak penyimpanan dan menampilkan pesan galat (*error alert*).
     * Jika **Valid**: Data disimpan ke tabel `schedules` di Supabase dan langsung dimuat pada kalender serta daftar hari terkait.

2. **Modul Manajemen Tugas Individu**:
   * Pengguna memilih atau menambahkan Mata Pelajaran baru.
   * Pengguna mengisi form tugas: Judul Tugas, Mata Pelajaran, Tenggat Waktu (*Deadline* wajib tanggal dan jam), Prioritas Manual, Tingkat Kesulitan, Catatan, serta Berkas Bukti (*Evidence* berupa lampiran dokumen/gambar maks 10MB atau tautan URL).
   * **Kalkulasi Prioritas Otomatis**: Sistem secara reaktif menandai tugas dengan status prioritas mendesak apabila waktu saat ini berada dalam rentang $\le$ 3 hari sebelum tenggat waktu.
   * Data disimpan ke tabel `tasks` dan `attachments` dengan status inisial `To Do`.
   * Pengguna dapat memperbarui status pengerjaan secara bertahap (`In Progress` $\rightarrow$ `Review` $\rightarrow$ `Done`) seiring berjalannya penugasan.

3. **Modul Kolaborasi Kelompok & Notulensi Rapat**:
   * Pengguna membuat kelompok baru (1 kelompok terikat pada 1 mata pelajaran spesifik). Pembuat kelompok secara otomatis ditetapkan sebagai `Owner`.
   * Sistem membuat token tautan undangan unik (`jadwalstudio://join/<token>`).
   * Pengguna membagikan tautan undangan kepada rekan tim. Anggota yang mengakses tautan otomatis terdaftar dengan peran `Member`.
   * **Pendelegasian Tugas Kelompok**: *Owner* atau pembuat tugas menugaskan (*assign*) satu atau beberapa anggota pada kartu tugas tertentu.
   * Anggota yang ditugaskan memperbarui status dan melampirkan berkas bukti kerja.
   * Sistem menghitung persentase kontribusi anggota secara transparan dengan formula:
     $$\text{Contribution \%} = \left(\frac{\text{Jumlah Tugas Selesai (Done)}}{\text{Total Tugas yang Ditugaskan}}\right) \times 100\%$$
   * **Pencatatan Notulensi Pertemuan (*Log*)**: Anggota dapat mencatat ringkasan pertemuan kelompok. Apabila field tanggal pertemuan berikutnya (*next meeting date*) diisi, sistem secara cerdas membuat entri acara kelompok (*group event*) yang langsung tersinkronisasi di kalender seluruh anggota aktif.

#### C. Penutupan Sesi (Logout)
Pengguna dapat memilih opsi keluar (*logout*) pada menu pengaturan akun. Sistem akan menghapus token enkripsi dari *AndroidKeyStore*, membersihkan *cache* lokal (*AtomicFile*), dan mengembalikan navigasi aplikasi ke layar autentikasi awal.

---

## 3.13 Time Schedule

### 1. Deskripsi Jadwal Pelaksanaan Proyek
Jadwal pelaksanaan proyek (*Time Schedule*) merinci pembagian alokasi waktu dan tahapan kerja tim pengembang dalam merancang, membangun, dan menguji aplikasi JadwalStudio. Pengembangan aplikasi ini mengadopsi model proses perangkat lunak **Waterfall** (Air Terjun) dengan durasi efektif selama 1 semester atau **16 minggu** (September 2026 hingga Desember 2026).

Metodologi Waterfall dipilih karena kebutuhan sistem aplikasi JadwalStudio telah didefinisikan secara komprehensif pada dokumen spesifikasi kebutuhan produk (*Product Requirement Document* - PRD v1.5), sehingga proses perancangan arsitektur, implementasi kode Kotlin Jetpack Compose, dan basis data Supabase dapat dieksekusi secara terstruktur dan terukur.

![Gambar 3.13 Time Schedule Gantt Chart](3.13_time_schedule_gantt.png)
**Gambar 3.13 Gantt Chart Jadwal Pelaksanaan Proyek JadwalStudio**

### 2. Matriks Tabel Jadwal Kerja (Work Breakdown Structure)
Rincian uraian tahapan aktivitas, penanggung jawab (*Person in Charge* - PIC), dan distribusi waktu mingguan tercantum pada Tabel 3.1 berikut:

**Tabel 3.1 Matriks Rencana Jadwal Pelaksanaan Proyek (16 Minggu)**

| No | Tahapan Aktivitas Proyek | PIC | September 2026 | Oktober 2026 | November 2026 | Desember 2026 |
|:--:|:-------------------------|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|
| | | | **M1** | **M2** | **M3** | **M4** | **M5** | **M6** | **M7** | **M8** | **M9** | **M10** | **M11** | **M12** | **M13** | **M14** | **M15** | **M16** |
| 1 | **Analisis Kebutuhan & Riset Pelajar**<br>• Wawancara target pengguna (siswa/mahasiswa)<br>• Analisis masalah jadwal bentrok & deadline<br>• Identifikasi batasan fungsional | Cindy | █ | █ | █ | | | | | | | | | | | | | |
| 2 | **Perancangan UI/UX & PRD**<br>• Penyusunan dokumen PRD v1.5<br>• Desain antarmuka mobile Figma (390x884px)<br>• Pemilihan palet warna *Sage Green* & *Cream* | Yusuf | | | █ | █ | █ | | | | | | | | | | | |
| 3 | **Pemodelan Sistem Informasi**<br>• Diagram Alir (Flowchart Manual & Sistem)<br>• Diagram Konteks & Data Flow Diagram (DFD)<br>• Pemodelan Perilaku (Use Case & Activity) | Bilqis,<br>Cindy | | | | █ | █ | █ | █ | | | | | | | | | |
| 4 | **Perancangan Basis Data Supabase**<br>• Pemodelan ERD, CDM, dan PDM<br>• DDL Schema PostgreSQL & RLS Triggers<br>• Konfigurasi Storage Bucket Lampiran | Rasya | | | | | █ | █ | █ | █ | | | | | | | | |
| 5 | **Implementasi Frontend Android**<br>• Setup Project Kotlin 2.0 & Jetpack Compose<br>• Pembuatan Layar Dashboard, Tugas, Jadwal<br>• Logika Navigasi dan Validasi Input Form | Yusuf | | | | | | | █ | █ | █ | █ | █ | █ | | | | |
| 6 | **Integrasi Backend & Keamanan Lokal**<br>• Integrasi GoTrue Auth & REST Supabase Client<br>• Enkripsi AndroidKeyStore (AES-256-GCM)<br>• Implementasi RPC State & Sinkronisasi Offline | Yusuf,<br>Rasya | | | | | | | | | █ | █ | █ | █ | █ | | | |
| 7 | **Pengujian Sistem (Testing & QA)**<br>• Pengujian fungsionalitas (*Black Box Testing*)<br>• Pengujian validasi bentrok jadwal & formula %<br>• Uji coba pengguna (*User Acceptance Test*) | Bilqis,<br>Cindy | | | | | | | | | | | | | █ | █ | █ | |
| 8 | **Perbaikan Bug & Optimasi Aplikasi**<br>• Perbaikan temuan galat (*bug fixing*)<br>• Peningkatan performa *rendering* Compose<br>• Implementasi fitur In-App Auto Update | Yusuf | | | | | | | | | | | | | | █ | █ | █ |
| 9 | **Penyusunan Dokumentasi & Laporan**<br>• Penulisan Bab 1 hingga Bab 5<br>• Penyusunan petunjuk teknis instalasi (*README*)<br>• Finalisasi presentasi dan pengumpulan berkas | Semua<br>Tim | | | | | | | | | | | | | | █ | █ | █ |

*Keterangan simbol: ( █ ) Menunjukkan rentang waktu pelaksanaan aktivitas.*

### 3. Penjelasan Rinci Tahapan Pelaksanaan Proyek
1. **Fase Analisis Kebutuhan (Minggu 1 - 3)**: Tim mengidentifikasi kendala mendasar yang dialami siswa dalam membagi waktu tugas individu dan kelompok. Luaran dari fase ini berupa daftar kebutuhan fungsional dan non-fungsional aplikasi.
2. **Fase Perancangan Sistem & Antarmuka (Minggu 3 - 8)**: 
   * Pembuatan purwarupa (*high-fidelity mockup*) di Figma dengan ukuran 390x884 px dan gaya visual estetik bertema *Sage Green*.
   * Pemodelan diagram fungsional (Flowchart, DFD, Use Case) untuk memvalidasi alur bisnis.
   * Perancangan struktur basis data relasional (ERD) dan pengamanan *Row Level Security* (RLS) pada Supabase.
3. **Fase Konstruksi & Integrasi Kode (Minggu 7 - 13)**: 
   * Pengkodean antarmuka pengguna berbasis komponen modular Jetpack Compose.
   * Penghubungan klien Android ke basis data awan (*cloud database*) Supabase serta penerapan enkripsi tingkat perangkat keras *AndroidKeyStore* guna menjaga kerahasiaan token sesi.
4. **Fase Pengujian Sistem (Minggu 13 - 15)**: Pengujian dilakukan menggunakan metode *Black Box Testing* guna menjamin tidak adanya celah logika seperti jadwal yang tumpang tindih, kesalahan perhitungan kontribusi, atau kegagalan unggah berkas bukti kerja.
5. **Fase Penyempurnaan & Dokumentasi (Minggu 14 - 16)**: Finalisasi penulisan laporan akademik Bab 1 hingga Bab 5, perbaikan aspek kosmetik antarmuka, serta penyusunan berkas rilis aplikasi (.APK).
