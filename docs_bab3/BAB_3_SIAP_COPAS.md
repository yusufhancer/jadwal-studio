# BAGIAN BAB 3: FLOWCHART, CONCEPTUAL DATA MODEL (CDM) & TIME SCHEDULE JADWALSTUDIO (v1.2.8)
> **Petunjuk Penggunaan:**  
> Seluruh narasi dan gambar diagram di bawah ini telah disesuaikan dengan pembaruan besar sistem **JadwalStudio v1.2.8** (multi-role **Guru & Siswa**, Ruang Kelas Guru, Sinkronisasi Jadwal SMKN 8 via NIS/NIP, Progres Bar 0–100%, Assignee Lock, Note Ketua, Alur Review `Pending -> Accept/Deny/Batal`, Peringatan/*Warn*, Transfer Ownership, serta Notifikasi Latar Belakang + Getar Brutal).
>
> **File Gambar Siap Sisipkan:**
> 1. `docs_bab3/3.2_diagram_flowchart_manual.png` (dan `.svg`)
> 2. `docs_bab3/3.3_diagram_flowchart_sistem.png` (dan `.svg`)
> 3. `docs_bab3/3.7_diagram_cdm_jadwalstudio.png` (serta `.svg`, `.pdf`, dan salinan di `/home/yusuf/Downloads/CDM_JadwalStudio_v1.2.8.png`)
> 4. `docs_bab3/3.13_time_schedule_gantt.png`

---

## 3.2 Diagram Flowchart Manual

### 1. Deskripsi Prosedur Berjalan (As-Is)
Diagram flowchart manual menggambarkan prosedur operasional konvensional sebelum implementasi aplikasi JadwalStudio (tanpa simbol terminator Mulai dan Selesai karena merepresentasikan alur kerja berulang di lingkungan sekolah). Alur ini melibatkan tiga entitas utama, yakni **Guru/Pengajar**, **Siswa / Ketua Kelompok**, dan **Anggota Kelompok**.

![Gambar 3.2 Diagram Flowchart Manual](3.2_diagram_flowchart_manual.png)
**Gambar 3.2 Diagram Flowchart Manual Pengelolaan Jadwal dan Penugasan**

### 2. Narasi Alur Kerja Manual
1. **Penyampaian Jadwal & Tugas oleh Guru**: Guru menyampaikan jadwal pelajaran, materi, serta instruksi tugas baru secara lisan di kelas, papan tulis, atau melalui pesan grup WhatsApp.
2. **Pencatatan Konvensional**: Siswa mencatat jadwal dan batas pengumpulan di buku tulis atau memo ponsel tanpa sinkronisasi otomatis berdasarkan NIS/NIP.
3. **Percabangan Jenis Penugasan**:
   * **Jika Tugas Individu / Tugas Kelas**: Siswa mengerjakan secara mandiri tanpa pengingat otomatis bertahap dan mengirimkan hasil tugas lewat obrolan chat, sehingga rentan lupa deadline atau mengalami bentrok jadwal.
   * **Jika Tugas Kelompok**:
     * Ketua kelompok membuat grup obrolan baru dan membagi tugas melalui teks percakapan yang mudah tertimbun (tidak ada kunci hak edit hanya untuk anggota yang ditugaskan).
     * Anggota kelompok mengerjakan bagiannya tanpa indikator bar progres 0–100%, sehingga antaranggota harus saling menanyakan status pengerjaan secara berulang di grup chat.
     * Anggota mengirim file dokumentasi ke grup WA atau tautan acak, lalu Ketua mengecek dan memberi catatan revisi lewat obrolan. Apabila ada bagian yang salah, revisi kembali dikirim lewat chat tanpa kolom catatan khusus Ketua maupun status `Pending`/`Diterima` yang jelas.
4. **Penyerahan & Penilaian Guru**: Setelah dikompilasi secara manual, berkas diserahkan ke Guru untuk diperiksa dan dicatat nilainya secara konvensional.

---

## 3.3 Diagram Flowchart Sistem

### 1. Deskripsi Prosedur Sistem Usulan (To-Be — v1.2.8)
Diagram flowchart sistem memetakan alur kerja terotomasi aplikasi **JadwalStudio v1.2.8** lintas empat swimlane: **Guru (Pengajar)**, **Siswa (Mandiri / Ketua / Anggota)**, **Aplikasi Android (`Client & BackgroundSyncService`)**, dan **Supabase Cloud (`Auth, Postgres RLS, RPC & Storage`)**.

![Gambar 3.3 Diagram Flowchart Sistem JadwalStudio v1.2.8](3.3_diagram_flowchart_sistem.png)
**Gambar 3.3 Diagram Flowchart Sistem JadwalStudio v1.2.8**

### 2. Narasi Langkah Kerja Sistem Usulan
1. **Inisialisasi, Auto-Update & Autentikasi NIS/NIP**:
   * Aplikasi mengecek pembaruan OTA (`app_versions`) dan memvalidasi token terenkripsi pada *AndroidKeyStore AES-256* (dengan *auto-refresh JWT*).
   * Jika belum masuk, pengguna melakukan registrasi/login memakai email atau **NIS/NIP** yang divalidasi oleh RPC `lookup_school_identity()` pada `school_directory` untuk otomatis menentukan peran (`student` atau `teacher`) serta menyinkronkan jadwal SMKN 8.
   * Aplikasi memanggil `get_app_state()` dan mengaktifkan `BackgroundSyncService` sehingga notifikasi dan getaran brutal (`channel _v3`, `USAGE_ALARM`, `WakeLock`) tetap aktif di luar aplikasi.
2. **Alur Role Guru (`teacher`)**:
   * Guru masuk ke **Dashboard Guru**, mengelola jadwal mengajar, membuat **Kelas (`CLS...`)**, serta menerbitkan **Tugas Kelas** dengan deadline, pengingat kustom, dan lampiran materi ke bucket `classroom_files`.
   * Begitu tugas kelas disimpan, perangkat murid yang tergabung di `classroom_members` otomatis menerima notifikasi kepala-atas dan getaran kuat.
   * Guru memantau dan mengunduh berkas pengumpulan murid (`classroom_submissions`) yang dibuka aman melalui `FileProvider` (`classroom_downloads/`).
3. **Alur Role Siswa (`student`) & Kolaborasi Kelompok (`v1.2.8`)**:
   * **Jadwal & Tugas Kelas/Individu**: Sistem melakukan validasi anti-bentrok jadwal dan menjadwalkan pengingat kustom (**Minggu / Hari / Jam / Menit**) serta mendukung pengumpulan & pembaruan tugas kelas tanpa wajib unggah ulang berkas.
   * **Kolaborasi Kelompok & Transfer Kepemilikan**: Pengguna dapat membuat grup (`Owner`), bergabung lewat tautan `jadwalstudio://join/...` (`Member`), maupun melakukan **Transfer Kepemilikan** secara atomik melalui RPC `transfer_group_ownership()`.
   * **Kunci Penugasan & Slider Progres**: Saat membuat tugas kelompok, Ketua **wajib memilih minimal 1 anggota** (`assignee`). Hanya yang ditugaskan (termasuk Ketua jika ikut ditugaskan) yang berhak menggeser **Progres Bar 0–100%** (`0%` *Belum dikerjakan*, `1–99%` *In Progress*, `100%` *Selesai*) dan mengunggah dokumentasi bukti (`attachments`); pengguna lain hanya memiliki akses *view-only*.
   * **Warn & Review Tugas (`Pending` -> `Accept` / `Deny` / `Batal`) + Note Ketua**:
     * Ketua dapat mengirim peringatan (**Warn**) ke anggota yang ditugaskan (`task_warnings`).
     * Ketika anggota menekan **Simpan Perubahan** pada progres `100%`, status berubah menjadi **`Pending`** dan mengirim notifikasi ke Ketua.
     * Ketua mengelola kolom **`Note Ketua`** (anggota hanya melihat) dan memilih **`Accept`** (status menjadi **`Diterima`**, tersedia tombol **`Batal`** untuk kembali ke `Pending`, + notifikasi ke anggota) atau **`Deny`** (progres turun ke **`0%`**, menyimpan catatan perbaikan di *Note Ketua*, dan mengirim notifikasi ke anggota).
   * **Log Rapat & Penutupan Sesi**: Notulensi rapat (`group_logs`) otomatis menghasilkan agenda kalender saat tanggal pertemuan berikutnya diisi. Saat **Logout**, token *KeyStore*, cache lokal, dan layanan latar belakang dihentikan bersih.

---

## 3.7 Conceptual Data Model (CDM v1.2.8)

### 1. Deskripsi Pemodelan Konseptual
Conceptual Data Model (**CDM v1.2.8**) memodelkan seluruh entitas bisnis JadwalStudio lintas peran **Guru** dan **Siswa**, beserta infrastruktur direktori sekolah, ruang kelas, pengumpulan tugas murid, alur persetujuan tugas kelompok (*Pending/Diterima/Ditolak*), catatan Ketua, peringatan (*Warn*), notulensi rapat, serta rilis OTA aplikasi.

![Gambar 3.7 Conceptual Data Model JadwalStudio v1.2.8](3.7_diagram_cdm_jadwalstudio.png)
**Gambar 3.7 Conceptual Data Model (CDM) JadwalStudio v1.2.8**

### 2. Kamus Entitas Konseptual Lengkap

| Entitas | Peran Bisnis | Atribut Kunci & Utama |
|:---|:---|:---|
| **USERS / PROFILES** | Akun pengguna multi-role (`student` & `teacher`) | `id (PK)`, `name`, `email (UQ)`, `role`, `identity_number (NIS/NIP)`, `class_name`, `photo_url` |
| **SCHOOL_DIRECTORY** | Data master NIS/NIP SMKN 8 untuk auto-deteksi role | `id (PK)`, `identity_number (UQ)`, `raw_identity`, `role`, `full_name`, `class_or_subject` |
| **SUBJECTS** | Daftar mata pelajaran pengguna | `id (PK)`, `user_id (FK)`, `name` |
| **SCHEDULES** | Jadwal pelajaran / mengajar mingguan anti-bentrok | `id (PK)`, `user_id (FK)`, `subject_id (FK)`, `day`, `start_time`, `end_time`, `room`, `teacher` |
| **CLASSROOMS** | Ruang kelas buatan Guru (`CLS...`) | `id (PK)`, `teacher_id (FK)`, `name`, `subject_name`, `description`, `invite_code (UQ)` |
| **CLASSROOM_MEMBERS** | Keanggotaan siswa pada suatu kelas Guru | `classroom_id (FK)`, `student_id (FK)`, `joined_at` |
| **CLASSROOM_TASKS** | Tugas kelas dari Guru beserta lampiran & pengingat | `id (PK)`, `classroom_id (FK)`, `created_by (FK)`, `title`, `deadline`, `reminder_offsets`, `attachments` |
| **CLASSROOM_SUBMISSIONS** | Berkas pengumpulan & revisi murid pada tugas kelas | `id (PK)`, `classroom_task_id (FK)`, `student_id (FK)`, `submission_name`, `notes`, `file_name`, `file_url`, `edit_count` |
| **GROUPS** | Kelompok belajar siswa dengan kode undangan unik | `id (PK)`, `owner_id (FK)`, `name`, `description`, `invite_code (UQ)` |
| **GROUP_MEMBERS** | Hubungan keanggotaan (`owner` / `member`) & transfer role | `group_id (FK)`, `user_id (FK)`, `role`, `joined_at` |
| **TASKS** | Tugas individu & kelompok dengan progres 0–100% + review Ketua | `id (PK)`, `subject_id (FK)`, `group_id (FK)`, `created_by (FK)`, `submitted_by (FK)`, `progress`, `status`, `approval_status`, `leader_note`, `submitted_at`, `reviewed_at` |
| **TASK_MEMBERS** | Penugasan wajib (*assignee*) yang memegang hak geser progres & upload bukti | `task_id (FK)`, `user_id (FK)` |
| **TASK_WARNINGS** | Peringatan (*warn*) dari Ketua ke anggota yang ditugaskan | `id (PK)`, `task_id (FK)`, `group_id (FK)`, `sender_id (FK)`, `target_user_id (FK)`, `message`, `read_at` |
| **ATTACHMENTS** | Dokumentasi bukti kerja unggahan assignee | `id (PK)`, `task_id (FK)`, `uploaded_by (FK)`, `name`, `mime`, `size`, `storage_path` |
| **GROUP_LOGS** | Notulensi rapat kelompok + pemicu event kalender | `id (PK)`, `group_id (FK)`, `created_by (FK)`, `date`, `attendees`, `decisions`, `action_items`, `next_meeting_date` |
| **SCHOOL_SCHEDULE_TEMPLATES & APP_VERSIONS** | Master templat jadwal SMKN 8 & metadata pembaruan APK OTA | `target_type`, `target_key`, `version_code`, `apk_url`, `is_mandatory` |

---

## 3.13 Time Schedule Pelaksanaan Proyek

![Gambar 3.13 Time Schedule Gantt Chart](3.13_time_schedule_gantt.png)
**Gambar 3.13 Gantt Chart Jadwal Pelaksanaan Proyek JadwalStudio**
