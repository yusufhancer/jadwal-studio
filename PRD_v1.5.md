# PRD JadwalStudio

Versi: 1.5
Terakhir diperbarui: 28 Oktober 2026

Perubahan dari v1.4:
- Seluruh fitur notifikasi dan pengingat ditahan dan akan dilanjutkan pada semester berikutnya, sesuai keputusan tim dev.
- Role wakil ketua (admin) dihapus. Seluruh fitur yang sebelumnya dimiliki admin kini dimiliki owner. Role di dalam kelompok hanya owner dan member.

Perubahan dari v1.3:
- Ditambahkan opsi untuk menampilkan tugas di kalender saat membuat tugas (default: tidak tampil).
- Next meeting date pada Log otomatis membuat event kelompok yang tampil di kalender anggota.
- Pengingat default diubah menjadi 3 hari dan 1 hari sebelum acara atau deadline.
- Keputusan atas pertanyaan terbuka dicatat di bagian 29. Voting ditahan.

Perubahan dari v1.2:
- Platform diubah menjadi Android native (Kotlin, Android Studio). Versi web responsive tidak masuk MVP.
- Push notification menjadi bagian MVP (P1). Notifikasi dan pengingat dipindahkan dari P2 ke P1.
- Ditambahkan bagian Kalender & Event (bagian 5c): event pribadi dan event kelompok yang dibuat ketua dengan tanggal dan jam, lalu tampil di kalender setiap anggota dengan penanda yang sama.
- Role diperluas menjadi tiga: owner, member (bagian 8a dan 19).
- Keluar dan hapus kelompok, serta transfer ownership, dijelaskan lengkap (bagian 8b). Transfer ownership masuk MVP (P0).
- Deadline tugas wajib berisi tanggal dan jam (NOT NULL), baik untuk tugas individu maupun kelompok.
- Prioritas memiliki dua mode: manual dan otomatis 3 hari sebelum deadline (bagian 6a).
- Tingkat kesulitan ditambahkan sebagai field opsional.
- Halaman Jadwal mencakup Senin sampai Minggu.
- Status Overdue tidak lagi disimpan sebagai status; dihitung otomatis.
- Mata pelajaran tugas kelompok dikaitkan dengan grup (satu grup satu mata pelajaran).
- Istilah dari template Notion dibersihkan (misalnya "Current Project", "Contribution Leaderboard", "Members Database", "merged page/database").
- Pertanyaan yang masih terbuka dipindahkan ke bagian 29.

------------------------------------------------------------------------

## 1. Informasi Produk

Nama produk: JadwalStudio

Platform: Android native (Kotlin, dibangun dengan Android Studio). Fokus MVP adalah pengguna Android. iOS dan web responsive berada di luar cakupan MVP.

Referensi desain: Figma JadwalStudio, ukuran 390 x 884 px.

Backend dan database: dipilih oleh tim dan belum ditentukan dalam dokumen ini.

Target pengguna: pelajar (siswa atau mahasiswa) yang ingin mengelola tugas individu, tugas kelompok, mata pelajaran, jadwal pelajaran, event, deadline, dan anggota kelompok.

Tujuan utama:
- Mengatur tugas sekolah atau kuliah dalam satu aplikasi.
- Mengelompokkan tugas berdasarkan mata pelajaran.
- Mengelola tugas individu dan tugas kelompok.
- Memantau deadline, prioritas, dan tugas yang terlambat.
- Mengelola anggota kelompok dengan role owner dan member.
- Menyimpan bukti pengerjaan (file atau link) dan catatan.
- Mengatur jadwal pelajaran dan event, termasuk event kelompok yang ditandai ketua di kalender setiap anggota.

------------------------------------------------------------------------

## 2. Prinsip Produk

- UI mengikuti desain Figma JadwalStudio. Jika ada pola yang bertentangan dengan pedoman Android, pedoman Android diutamakan dan perbedaannya dicatat.
- Gaya visual memakai background cream, sage green, dan tipografi sesuai desain.
- Android-first dan mobile-first.
- Informasi penting harus mudah dipindai.
- Waktu adalah acuan utama dalam prioritas. Tingkat kesulitan hanya faktor pendukung.
- Tugas yang overdue otomatis mendapat indikator merah.
- Kalender bersifat personal. Ketua hanya menandai tanggal untuk kelompok; anggota tetap melihatnya di kalender pribadi masing-masing.
- Leaderboard kontribusi tidak digunakan.

------------------------------------------------------------------------

## 3. Struktur Navigasi

Bottom navigation (tiga tab, konsisten di semua halaman utama):
1. Dashboard
2. Tugas
3. Jadwal

Halaman tambahan dibuka dari halaman terkait:
- Detail tugas
- Tambah tugas (individu atau kelompok)
- Tugas kelompok
- Detail kelompok
- Log kelompok
- Tambah atau edit event
- Profil dan pengaturan (jika tersedia di desain final)

------------------------------------------------------------------------

## 3a. Authentication

Login wajib ada di MVP dan berstatus P0.

### Halaman
- Login
- Register
- Lupa Password (di luar MVP, lihat bagian 29)

### Field Login
- Email
- Password

### Field Register
- Nama
- Email
- Password
- Konfirmasi Password

### Validasi
- Email harus unik.
- Email harus dalam format yang valid.
- Password minimal 8 karakter.
- Konfirmasi Password harus sama dengan Password.

### Field `role` pada tabel Users
Field `role` pada tabel Users adalah role level aplikasi, bukan role di dalam kelompok. Role di dalam kelompok (owner, member) disimpan pada tabel Group Members.

Nilai `role` pada Users untuk MVP: `student` (default dan satu-satunya nilai di MVP).

### Sesi
- Setelah login berhasil, sistem menerbitkan token sesi.
- Token disimpan dengan aman di perangkat Android (misalnya EncryptedSharedPreferences atau Android Keystore).
- Token divalidasi pada setiap request yang membutuhkan autentikasi.
- Logout menghapus token di perangkat dan membatalkan sesi di server.

### Lupa Password
Reset password melalui email berada di luar MVP. User yang lupa password dibantu secara manual pada tahap ini.

------------------------------------------------------------------------

## 4. Dashboard

Dashboard adalah halaman utama untuk melihat kondisi tugas dan deadline.

### Progres Tugas
Menampilkan ringkasan tugas user.

Data:
- Jumlah tugas Done
- Jumlah total tugas
- Completion %

Cakupan: seluruh tugas individu milik user dan seluruh tugas kelompok yang ditugaskan kepadanya.

### Completion %
Rumus:

`Completion % = (Jumlah tugas Done / Total tugas) x 100`

Jika total tugas = 0, Completion % ditampilkan 0%.

### Upcoming Deadlines
Menampilkan tugas belum Done dengan deadline paling dekat, diurutkan berdasarkan tanggal dan jam deadline.

Minimal informasi:
- Nama tugas
- Mata pelajaran (atau nama grup untuk tugas kelompok)
- Deadline (tanggal dan jam)
- Status

### Prioritas
Menampilkan tugas yang sedang berstatus prioritas, baik manual maupun otomatis (lihat bagian 6a).

### Overdue Tasks
Sistem menandai tugas sebagai overdue jika:

`deadline < waktu sekarang AND status != Done`

Tugas overdue memiliki indikator visual merah.

### Quick Add Task
Tombol untuk membuat tugas dengan cepat.

Pilihan:
- Tugas Individu
- Tugas Kelompok

------------------------------------------------------------------------

## 5. Halaman Tugas

Judul halaman: `Tugas - JadwalStudio`

Halaman Tugas menampilkan daftar mata pelajaran milik user. Setiap mata pelajaran menjadi kategori tugas individu.

Contoh:
- Matematika
- Bahasa Indonesia
- Bahasa Inggris
- PPLG
- Basis Data

Tombol: `+ Tambahkan Mata Pelajaran`

### Interaksi
User memilih mata pelajaran, lalu sistem membuka `Matematika - JadwalStudio` dan menampilkan semua tugas individu yang memiliki mata pelajaran tersebut.

### Tambah Mata Pelajaran
Input: Nama Mata Pelajaran

Validasi:
- Tidak boleh kosong.
- Tidak boleh sama dengan nama mata pelajaran lain milik user yang sama (tidak case-sensitive).

### Ubah Nama Mata Pelajaran
User dapat mengganti nama mata pelajaran. Validasi yang sama berlaku.

### Hapus Mata Pelajaran
- Sistem menampilkan konfirmasi sebelum penghapusan.
- Mata pelajaran yang masih dipakai oleh tugas individu atau jadwal pelajaran tidak dapat dihapus. Sistem menampilkan pesan bahwa user harus menghapus atau memindahkan tugas dan jadwal terkait terlebih dahulu. (Lihat bagian 29.)
- Mata pelajaran yang dipakai sebagai nama mata pelajaran grup tidak memblokir penghapusan, karena grup menyimpan nama mata pelajaran sendiri (lihat bagian 7).

------------------------------------------------------------------------

## 5a. Halaman Jadwal Pelajaran

Judul halaman: `Jadwal - JadwalStudio`

Halaman ini menampilkan jadwal pelajaran mingguan milik user secara personal.

### Tampilan
- Tab hari berbentuk pill/chip (border rounded-full): Senin, Selasa, Rabu, Kamis, Jumat, Sabtu, Minggu.
- Jika tujuh chip tidak muat dalam lebar layar, chip dapat digulir secara horizontal. Hal ini perlu dicek terhadap desain Figma.
- Setiap tab menampilkan jadwal pelajaran pada hari tersebut, diurutkan berdasarkan Jam Mulai (paling awal di atas).
- Tombol mengambang bulat `+` (sage green) di pojok kanan bawah untuk membuka halaman Tambah Jadwal.

### Data yang ditampilkan per jadwal
- Nama mata pelajaran
- Jam Mulai - Jam Selesai
- Ruangan (jika diisi)
- Nama guru (jika diisi)

### Interaksi
- User memilih tab hari.
- User menekan sebuah jadwal untuk membuka detail atau edit.
- User menekan `+` untuk menambahkan jadwal baru (bagian 5b).

### Kepemilikan Data
Jadwal pelajaran bersifat personal. Satu jadwal hanya dimiliki dan dapat dikelola oleh pembuatnya.

### Empty State
- Ilustrasi kalender.
- Judul: "Belum Ada Jadwal"
- Deskripsi (2 baris): "Kamu belum menambahkan jadwal pelajaran." / "Yuk, buat jadwal pertamamu sekarang!"

------------------------------------------------------------------------

## 5b. Tambah dan Edit Jadwal Pelajaran

Judul halaman: `Tambah Jadwal`

Field:
1. Mata Pelajaran (wajib)
2. Hari (wajib)
3. Jam Mulai (wajib)
4. Jam Selesai (wajib)
5. Ruangan (opsional)
6. Nama Guru (opsional)
7. Catatan (opsional)

### Mata Pelajaran
Wajib dipilih dari daftar mata pelajaran milik user (bagian 5). Jika user belum memiliki mata pelajaran, user diarahkan untuk membuat mata pelajaran terlebih dahulu.

### Hari
Wajib dipilih, satu hari per entry. Pilihan: Senin, Selasa, Rabu, Kamis, Jumat, Sabtu, Minggu. Tampilan berupa pill/chip.

Jadwal yang berulang di beberapa hari (misalnya Senin dan Rabu) dibuat sebagai entry terpisah untuk masing-masing hari.

### Jam Mulai dan Jam Selesai
- Keduanya wajib diisi.
- Format Jam:Menit (misalnya "08:00"), disusun berdampingan, dengan ikon jam untuk membuka time picker.
- Jam Selesai harus lebih besar dari Jam Mulai. Penyimpanan ditolak jika Jam Selesai lebih awal atau sama dengan Jam Mulai.

### Validasi Bentrok
Penyimpanan jadwal (baru atau edit) ditolak jika rentang waktunya bertumpang tindih dengan jadwal lain milik user yang sama pada hari yang sama.

Contoh: Senin 08:00-09:30 dan Senin 09:00-10:00 dianggap bentrok karena ada irisan 09:00-09:30.

Saat edit, jadwal yang sedang diedit dikecualikan dari pengecekan.

### Hapus Jadwal
- User hanya dapat menghapus jadwal miliknya.
- Sistem menampilkan konfirmasi sebelum penghapusan.

### Label Tombol
`SIMPAN JADWAL`

------------------------------------------------------------------------

## 5c. Kalender dan Event

Kalender menampilkan empat jenis item pada tanggal yang sesuai:
1. Jadwal pelajaran (berulang mingguan pada hari yang dipilih).
2. Event pribadi (dibuat dan dikelola oleh user sendiri).
3. Event kelompok (dibuat oleh owner, tampil di kalender setiap anggota kelompok).
4. Tugas yang dipilih untuk tampil di kalender (pada tanggal deadline, lihat bagian 6).

Tampilan kalender berada di halaman Jadwal sebagai tampilan kedua di samping daftar mingguan. Desain kalender belum tersedia di Figma dan perlu disiapkan (lihat bagian 29).

### Event Pribadi
Field:
- Judul (wajib)
- Tanggal (wajib)
- Jam Mulai (wajib)
- Jam Selesai (opsional)
- Catatan (opsional)
- Penanda (opsional, warna atau ikon untuk membedakan event)

Event pribadi hanya terlihat oleh pembuatnya.

### Event Kelompok
Dibuat oleh owner pada kelompok.

Field:
- Judul (wajib)
- Tanggal (wajib)
- Jam Mulai (wajib)
- Jam Selesai (opsional)
- Catatan (opsional)
- Penanda (wajib, dipilih ketua dari daftar penanda yang tersedia, sehingga semua anggota melihat penanda yang sama)

Aturan:
- Event kelompok juga dibuat otomatis dari next meeting date pada Log (lihat bagian 13).
- Event kelompok disimpan satu kali pada level kelompok, lalu ditampilkan di kalender setiap anggota aktif dengan penanda yang sama.
- Anggota yang bergabung setelah event dibuat juga melihat event tersebut, selama event belum lewat.
- Anggota yang keluar dari kelompok tidak lagi melihat event kelompok tersebut.
- Event kelompok yang dihapus atau diubah oleh owner langsung berubah di kalender seluruh anggota.

### Batasan MVP
- Event tidak divalidasi bentrok, berbeda dengan jadwal pelajaran. Event boleh bertumpang tindih.
- User belum dapat menyembunyikan event tertentu. Fitur ini ditunda (lihat bagian 29).
- Pengingat event ditunda ke semester berikutnya (lihat bagian 14).

### Empty State Kalender
- "Belum ada event." dan tombol "Tambah Event".

------------------------------------------------------------------------

## 6. Tambah Tugas Individu

Judul halaman: `Tambah Tugas`

Field:
1. Judul Tugas (wajib)
2. Mata Pelajaran (wajib)
3. Deadline (tanggal dan jam, wajib)
4. Prioritas (manual, default: Biasa)
5. Tingkat Kesulitan (opsional)
6. Deskripsi Tugas (opsional)
7. Lampiran (file dan/atau tautan, opsional)
8. Tampilkan di Kalender (opsional, default: tidak tampil)

### Judul Tugas
Wajib diisi.

### Mata Pelajaran
Wajib dipilih dari daftar mata pelajaran milik user.

### Deadline
- Wajib diisi, berisi tanggal dan jam.
- Tidak boleh kosong (NOT NULL di database).
- Deadline dapat ditetapkan pada jam apa pun, sama seperti pemilihan jam pada kalender.
- Deadline boleh berada di masa lalu saat tugas dibuat. Jika demikian, tugas langsung berstatus overdue dan sistem menampilkan peringatan.

### Prioritas
Pilihan: Prioritas atau Biasa. Dapat diubah kapan saja di detail tugas. Perilaku lengkap dijelaskan di bagian 6a.

### Tingkat Kesulitan
Opsional. Pilihan: Mudah, Sedang, Sulit. Jika tidak diisi, tugas diperlakukan sebagai Sedang dalam pengurutan (lihat bagian 6a dan 29).

### Deskripsi Tugas
Text area untuk detail tugas.

### Lampiran
Lihat bagian 10 untuk format, ukuran, dan aturan tautan.

### Tampilkan di Kalender
- User dapat memilih apakah tugas ditampilkan di kalender saat membuat tugas.
- Jika opsi dipilih, tugas tampil di kalender pada tanggal deadline.
- Jika tidak dipilih, tugas tidak tampil di kalender (default).

### Status Awal
Tugas baru selalu berstatus `To Do`.

------------------------------------------------------------------------

## 6a. Prioritas dan Deadline

### Prioritas Manual
- User memilih Prioritas atau Biasa secara langsung.
- Nilai ini disimpan sebagai `priority_manual`.
- Tugas dengan `priority_manual = true` tetap berprioritas sampai user mengubahnya.

### Prioritas Otomatis
- Prioritas otomatis aktif ketika waktu sekarang berada dalam 3 hari sebelum deadline, dan status tugas bukan Done.
- Tugas yang sudah overdue juga memenuhi kondisi ini selama status bukan Done.
- Tugas dengan status Done tidak pernah berstatus prioritas otomatis.

### Prioritas Efektif
Tugas dianggap berprioritas jika salah satu kondisi berikut terpenuhi:
- `priority_manual = true`, atau
- prioritas otomatis aktif (lihat di atas).

Label yang ditampilkan:
- "Prioritas" untuk prioritas manual.
- "Mendekati deadline" untuk prioritas otomatis.

Jika kedua kondisi terpenuhi, label "Prioritas" yang ditampilkan.

### Peran Tingkat Kesulitan
Tingkat kesulitan tidak mengubah apakah prioritas otomatis aktif. Waktu tetap menjadi acuan utama.

Tingkat kesulitan digunakan hanya sebagai faktor pengurutan sekunder pada daftar prioritas:
1. Tugas dengan prioritas efektif ditampilkan lebih dulu.
2. Diurutkan berdasarkan deadline paling dekat.
3. Jika deadline sama, tugas dengan tingkat kesulitan lebih tinggi ditampilkan lebih dulu.

Contoh: tugas mudah yang deadline-nya besok tetap berada di atas tugas sulit yang deadline-nya minggu depan, karena waktu lebih utama.

### Overdue
Overdue tetap dihitung otomatis (bagian 9) dan tidak mengubah nilai prioritas manual.

------------------------------------------------------------------------

## 7. Tugas Kelompok

Judul halaman: `Tugas Kelompok - JadwalStudio`

Halaman ini menampilkan daftar kelompok yang diikuti user. Setiap kelompok menampilkan tugas kelompok di dalamnya.

### Fitur
- Membuat kelompok (pilih nama kelompok dan satu mata pelajaran)
- Melihat anggota dan role
- Membuat dan membagikan link undangan
- Bergabung menggunakan link
- Mengundang anggota (owner)
- Menghapus anggota (owner, dengan batasan di bagian 8a)
- Membuat tugas kelompok
- Menugaskan tugas kepada anggota
- Melihat status tugas seluruh anggota
- Upload evidence dan menambahkan notes
- Melihat log kelompok
- Membuat event kelompok (owner)

### Struktur Kelompok
Satu kelompok memiliki:
- Nama kelompok
- Mata pelajaran (satu, dipilih saat kelompok dibuat)
- Owner
- Member
- Tugas kelompok
- Event kelompok
- Log kelompok

### Mata Pelajaran Kelompok
- Setiap kelompok memiliki tepat satu mata pelajaran.
- Mata pelajaran dipilih dari daftar mata pelajaran milik pembuat saat kelompok dibuat.
- Nama mata pelajaran disimpan sebagai bagian dari kelompok, sehingga seluruh anggota melihat mata pelajaran yang sama, tanpa bergantung pada daftar mata pelajaran pribadi pembuat.
- Owner dapat mengubah nama mata pelajaran kelompok.

### Tambah Tugas Kelompok
Field:
1. Judul Tugas (wajib)
2. Deadline (tanggal dan jam, wajib)
3. Prioritas (manual, default: Biasa)
4. Tingkat Kesulitan (opsional)
5. Deskripsi Tugas (opsional)
6. Lampiran (opsional)
7. Ditugaskan kepada (satu atau lebih anggota, wajib minimal satu)
8. Tampilkan di Kalender (opsional, default: tidak tampil). Jika dipilih, tugas tampil di kalender setiap anggota yang ditugaskan.

Aturan prioritas dan deadline sama dengan tugas individu (bagian 6a).

------------------------------------------------------------------------

## 8. Sistem Link Kelompok

Pembuat kelompok menjadi owner.

Owner dapat membagikan link undangan.

Flow:
`Buat Kelompok` -> `Bagikan Link` -> `User membuka Link` -> `User bergabung sebagai Member`

Link harus memiliki token unik.

Contoh konsep: `/join/{invite_token}`. Format URL mengikuti routing aplikasi.

### Kebijakan Expiration (MVP)
- Invite link tidak memiliki masa berlaku. Link berlaku selama kelompok masih ada dan link belum dibuat ulang.
- Hanya owner yang dapat membuat ulang link. Saat link baru dibuat, link lama otomatis tidak valid.
- Hanya satu invite_token aktif per kelompok.
- Expiration berbasis waktu berada di luar MVP (P2).

### Bergabung
- User yang sudah menjadi anggota tidak dapat bergabung lagi melalui link.
- User yang bergabung otomatis mendapat role member.
- Link tidak valid atau sudah dibuat ulang menampilkan pesan error.

------------------------------------------------------------------------

## 8a. Role dan Permission

### Role
Ada dua role di dalam kelompok:

| Role | Keterangan |
|---|---|
| owner | Pemilik kelompok. Satu per kelompok. Memiliki seluruh hak. |
| member | Anggota kelompok. |

Sumber role disimpan di tabel Group Members.

### Hak Owner
- Membagikan dan membuat ulang link undangan.
- Mengundang anggota baru melalui link.
- Menghapus anggota.
- Membuat, mengedit, dan menghapus tugas kelompok (semua tugas).
- Menugaskan tugas kepada anggota.
- Membuat, mengedit, dan menghapus event kelompok.
- Mengubah nama mata pelajaran kelompok.
- Mentransfer ownership kepada member.
- Menghapus kelompok.
- Seluruh hak member.

### Hak Member
- Melihat kelompok, anggota, seluruh tugas kelompok, dan log.
- Membuat tugas kelompok. Member hanya dapat mengedit atau menghapus tugas yang dibuatnya sendiri.
- Menugaskan anggota hanya pada tugas yang dibuatnya sendiri.
- Mengubah status, evidence, dan notes pada tugas yang ditugaskan kepadanya.
- Membuat log kelompok.
- Keluar dari kelompok (lihat bagian 8b).

Member tidak dapat:
- Membagikan atau membuat ulang link undangan.
- Menghapus anggota lain.
- Membuat atau mengubah event kelompok.
- Mentransfer ownership.
- Menghapus kelompok.

### Perubahan Role
Role di dalam kelompok hanya owner dan member. Perubahan role dilakukan melalui transfer ownership (lihat bagian 8b). Versi ini tidak memiliki role admin atau wakil ketua.

## 8b. Keluar, Transfer Ownership, dan Hapus Kelompok

### Member Keluar
- Member dapat keluar dari kelompok kapan saja setelah konfirmasi.
- Tugas kelompok tetap ada. Penugasan anggota yang keluar dihapus, dan tugas tersebut perlu ditugaskan ulang oleh owner.
- Event kelompok dan log kelompok tidak lagi tampil di kalender atau daftar anggota yang keluar.

### Owner Keluar
Owner tidak dapat keluar dari kelompok selama masih ada anggota lain, kecuali sudah mentransfer ownership.

Flow transfer:
1. Owner memilih anggota (member) sebagai owner baru.
2. Sistem menampilkan konfirmasi.
3. Setelah transfer berhasil, role owner lama menjadi member. (Lihat bagian 29.)
4. Owner lama kini dapat keluar dari kelompok.

### Hapus Kelompok
- Hanya owner yang dapat menghapus kelompok.
- Sistem menampilkan konfirmasi sebelum penghapusan.
- Penghapusan bersifat permanen dan menghapus seluruh tugas kelompok, lampiran, event kelompok, dan log kelompok.
- Seluruh anggota kehilangan akses. Event kelompok hilang dari kalender semua anggota.

### Owner Satu-satunya Anggota
Jika owner adalah satu-satunya anggota, owner tidak dapat keluar. Owner hanya dapat menghapus kelompok.

### Akun Owner
Owner tidak dapat menghapus akunnya sendiri selama masih menjadi owner aktif di kelompok mana pun. Fitur hapus akun berada di luar MVP.

------------------------------------------------------------------------

## 9. Tasks Database

Field utama:
- Judul tugas
- Assigned to (lihat tabel Task Members)
- Deadline (tanggal dan jam, NOT NULL)
- Prioritas manual (boolean)
- Tingkat kesulitan (opsional: mudah, sedang, sulit)
- Tampilkan di kalender (boolean, default: tidak)
- Status
- Evidence (file dan tautan)
- Notes
- Mata pelajaran (untuk tugas individu) atau referensi grup
- Created by
- Created at
- Updated at

### Status
Gunakan status:
- To Do
- In Progress
- Review
- Done

Overdue tidak disimpan sebagai status. Overdue dihitung otomatis dari deadline:

`deadline < waktu sekarang AND status != Done`

Tugas dengan status Done tidak dianggap overdue.

### Assigned To
- Tugas individu: tepat satu user (pembuatnya).
- Tugas kelompok: satu atau lebih anggota. Relasi disimpan melalui tabel Task Members.

### Zona Waktu
Deadline disimpan dalam format UTC dan ditampilkan sesuai zona waktu perangkat. Default untuk pengguna Indonesia adalah WIB (UTC+7).

------------------------------------------------------------------------

## 9a. Relasi Task Individu vs Task Kelompok

Tabel Tasks digunakan bersama untuk task individu dan task kelompok, dibedakan melalui field `group_id`.

### Task Individu
- `group_id` = null.
- Tepat satu baris di Task Members, dengan `user_id` yang sama dengan `created_by`.
- Baris Task Members dibuat otomatis saat task disimpan.
- Mata pelajaran mengacu pada Subjects milik user.

### Task Kelompok
- `group_id` terisi dengan id kelompok terkait.
- Mata pelajaran mengacu pada nama mata pelajaran kelompok, bukan Subjects pribadi pembuat.
- Task Members berisi satu atau lebih baris.
- Hanya anggota aktif dari `group_id` tersebut yang dapat menjadi Task Member.

### Aturan
- Task kelompok wajib memiliki minimal satu baris di Task Members.
- Task individu wajib memiliki tepat satu baris di Task Members, dan baris tersebut sama dengan `created_by`.

------------------------------------------------------------------------

## 10. Evidence (File dan Tautan)

Evidence adalah bagian dari Task.

### Lampiran File
Format yang didukung: PDF, JPG, PNG, DOCX.

Ukuran maksimal: 10 MB per file.

Foto dari kamera:
- User dapat langsung mengambil foto dari aplikasi untuk dilampirkan.
- Format HEIC dikonversi menjadi JPG sebelum diunggah.
- Foto yang melebihi 10 MB dikompres di sisi aplikasi sebelum diunggah. Jika setelah kompresi masih melebihi batas, sistem menolak unggahan dan menampilkan pesan error.

### Lampiran Tautan
- Tautan harus berupa URL dengan skema http atau https.
- Tautan ditampilkan sebagai tautan yang dapat dibuka.
- Setiap tugas dapat memiliki lebih dari satu tautan.

### Aturan
- Evidence dapat ditambahkan oleh pemilik tugas, assignee (sesuai bagian 8a), dan owner.
- Tidak membuat database Evidence sebagai entitas bisnis terpisah. Secara teknis, file disimpan di tabel Attachments yang terhubung dengan Task.

------------------------------------------------------------------------

## 11. Notes

Setiap Task dapat memiliki Notes.

Notes digunakan untuk:
- Catatan pengerjaan
- Instruksi tambahan
- Informasi dari guru
- Catatan anggota kelompok

Anggota yang dapat melihat tugas juga dapat menambahkan catatan pada tugas tersebut.

------------------------------------------------------------------------

## 12. Anggota

Field yang ditampilkan:
- Nama
- Role (owner, member)
- Kontak (email)
- Assigned Tasks
- Finished Tasks
- Contribution %

### Assigned Tasks
Jumlah tugas kelompok yang ditugaskan kepada anggota.

### Finished Tasks
Jumlah tugas kelompok yang ditugaskan kepada anggota dan berstatus Done.

### Contribution %
Rumus:

`Contribution % = (Finished Tasks / Assigned Tasks) x 100`

Jika Assigned Tasks = 0, Contribution % ditampilkan 0%.

Contoh: Assigned Tasks 10, Finished Tasks 8, Contribution 80%.

Semua anggota dapat melihat daftar anggota dan Contribution % seluruh anggota kelompok.

------------------------------------------------------------------------

## 13. Log

Log digunakan untuk mencatat riwayat meeting kelompok.

Field:
- Tanggal
- Attendees (anggota yang hadir)
- Keputusan (What was decided)
- Action items
- Next meeting date (opsional, berisi tanggal dan jam jika diisi)

### Hak
- Owner dan member dapat membuat log.
- Owner dapat mengedit atau menghapus semua log.
- Member hanya dapat mengedit atau menghapus log yang dibuatnya sendiri.

### Contoh
Meeting #01
Tanggal: 28 Agustus 2026
Attendees: Yusuf, Raka, Dimas
Keputusan: Membagi project menjadi UI, database, dan testing.
Action items: Yusuf -> UI, Raka -> Database, Dimas -> Testing
Next meeting: 30 Agustus 2026

Jika next meeting date diisi, sistem otomatis membuat event kelompok berjudul "Pertemuan Kelompok" dengan penanda default. Event tampil di kalender seluruh anggota aktif. Jika next meeting date diubah, event ikut diperbarui. Jika dikosongkan atau log dihapus, event ikut dihapus.

------------------------------------------------------------------------

## 14. Notifikasi dan Pengingat (Ditahan)

Seluruh fitur notifikasi dan pengingat ditahan dan akan dilanjutkan pada semester berikutnya, sesuai keputusan tim dev. Bagian ini tidak termasuk dalam cakupan versi ini.

Catatan untuk pengembangan berikutnya:
- Push notification menggunakan Firebase Cloud Messaging (FCM).
- Pengingat default adalah 3 hari sebelum dan 1 hari sebelum acara atau deadline.
- Notifikasi manual oleh owner dibatasi satu kali per tugas per anggota dalam 24 jam.
- Android 13 ke atas memerlukan izin POST_NOTIFICATIONS.

------------------------------------------------------------------------

## 16. User Flow

### 16.1 Tugas Individu
`Dashboard` -> `Quick Add Task` -> `Tugas Individu` -> `Isi Form (termasuk Deadline)` -> `Simpan Tugas` -> `Tugas masuk ke Mata Pelajaran` -> `Tugas tampil di daftar dan Prioritas (jika berlaku)`

### 16.2 Tugas Kelompok
`Dashboard` -> `Quick Add Task` -> `Tugas Kelompok` -> `Buat Kelompok (nama dan mata pelajaran)` -> `Bagikan Link` -> `Anggota Bergabung` -> `Owner Mengelola Anggota` -> `Buat Tugas dan Deadline` -> `Assign Anggota` -> `Tugas tampil pada Kelompok`

### 16.3 Mata Pelajaran
`Tugas - JadwalStudio` -> `Pilih Mata Pelajaran` -> `Daftar Tugas` -> `Pilih Tugas` -> `Detail Tugas` -> `Update Status / Evidence / Notes / Prioritas`

### 16.4 Jadwal Pelajaran
`Jadwal - JadwalStudio` -> `Pilih Tab Hari` -> `Tombol +` -> `Tambah Jadwal` -> `Pilih Mata Pelajaran dan Hari` -> `Isi Jam Mulai dan Jam Selesai` -> `(Opsional) Ruangan, Guru, Catatan` -> `Simpan Jadwal` -> `Jadwal tampil pada tab Hari terkait dan kalender`

Flow edit dan hapus:
`Jadwal - JadwalStudio` -> `Pilih Jadwal` -> `Ubah/Hapus` -> `Konfirmasi` -> `Jadwal ter-update / terhapus`

### 16.5 Event Pribadi
`Jadwal - JadwalStudio` -> `Kalender` -> `Pilih Tanggal` -> `Tambah Event` -> `Isi Judul, Jam, Catatan, Penanda` -> `Simpan` -> `Event tampil di kalender`

### 16.6 Event Kelompok
`Detail Kelompok` -> `Tambah Event Kelompok` -> `Pilih Tanggal dan Jam` -> `Pilih Penanda` -> `Simpan` -> `Event tampil di kalender seluruh anggota dengan penanda yang sama`

### 16.7 Transfer Ownership
`Detail Kelompok` -> `Kelola Owner` -> `Pilih Anggota` -> `Konfirmasi` -> `Ownership berpindah dan role owner lama menjadi member`

### 16.8 Hapus Kelompok
`Detail Kelompok` -> `Hapus Kelompok` -> `Konfirmasi` -> `Kelompok dan seluruh datanya terhapus`

------------------------------------------------------------------------

## 17. Business Rules

BR-01. Setiap tugas wajib memiliki judul.

BR-02. Setiap tugas individu wajib terhubung dengan mata pelajaran milik user.

BR-03. Deadline wajib diisi dan berisi tanggal serta jam yang valid.

BR-04. Sistem menandai tugas sebagai overdue jika deadline sudah lewat dan status bukan Done.

BR-05. Tugas dengan status Done tidak dianggap overdue dan tidak pernah berstatus prioritas otomatis.

BR-06. Tugas kelompok dapat memiliki lebih dari satu anggota.

BR-07. Hanya owner yang dapat menghapus anggota.

BR-08. Link undangan harus menggunakan token unik.

BR-09. User yang sudah menjadi anggota kelompok tidak dapat bergabung dua kali melalui link.

BR-10. Contribution % dihitung otomatis.

BR-11. Evidence terhubung dengan Task.

BR-12. Leaderboard tidak digunakan.

BR-13. Mata pelajaran dengan nama yang sama tidak boleh dibuat dua kali oleh user yang sama.

BR-14. User hanya dapat melihat data kelompok yang menjadi anggotanya.

BR-15. Owner tidak dapat keluar dari kelompok selama masih ada anggota lain, kecuali sudah mentransfer ownership.

BR-16. Invite link tidak memiliki masa berlaku pada MVP. Hanya satu invite_token aktif per kelompok.

BR-17. Task individu wajib memiliki tepat satu baris Task Member yang sama dengan `created_by`.

BR-18. Setiap jadwal pelajaran wajib memiliki Mata Pelajaran, Hari, Jam Mulai, dan Jam Selesai.

BR-19. Jam Selesai pada jadwal pelajaran harus lebih besar dari Jam Mulai.

BR-20. Sistem tidak boleh menyimpan dua jadwal pelajaran milik user yang sama pada hari yang sama jika rentang waktunya bertumpang tindih.

BR-21. Jadwal pelajaran hanya dapat dilihat, diubah, dan dihapus oleh pembuatnya.

BR-22. Prioritas otomatis aktif dalam 3 hari sebelum deadline, selama status bukan Done.

BR-23. Prioritas manual tetap berlaku sampai user mengubahnya.

BR-24. Tingkat kesulitan tidak mengubah apakah prioritas otomatis aktif. Kesulitan hanya digunakan sebagai faktor pengurutan sekunder.

BR-25. Deadline tugas wajib diisi (NOT NULL) untuk tugas individu maupun kelompok.

BR-26. Setiap kelompok memiliki tepat satu mata pelajaran.

BR-27. Role di dalam kelompok hanya owner dan member.

BR-28. Hanya owner yang dapat menghapus kelompok, dengan konfirmasi.

BR-29. Event kelompok hanya dapat dibuat, diubah, atau dihapus oleh owner.

BR-30. Event kelompok tampil di kalender setiap anggota aktif dengan penanda yang sama.

BR-31. Event pribadi hanya terlihat oleh pembuatnya.

BR-32. Event tidak divalidasi bentrok dengan event lain.

BR-33. Mata pelajaran yang masih dipakai oleh tugas individu atau jadwal pelajaran tidak dapat dihapus.

BR-34. Fitur notifikasi ditahan dan tidak berlaku pada versi ini.

BR-35. Anggota yang keluar dari kelompok kehilangan akses ke tugas, event, dan log kelompok tersebut.

BR-36. Tugas hanya tampil di kalender jika user memilih opsi tampilkan di kalender. Default tidak tampil.

BR-37. Next meeting date pada log yang diisi otomatis membuat atau memperbarui event kelompok.

BR-38. Pengingat ditahan dan tidak berlaku pada versi ini.

------------------------------------------------------------------------

## 18. Database Structure

### Users
- id
- name
- email
- password_hash
- role (nilai MVP: `student`)
- created_at
- updated_at

### Subjects
- id
- user_id
- name (unik per user_id, tidak case-sensitive)
- created_at
- updated_at

### Schedules (jadwal pelajaran)
- id
- user_id
- subject_id
- day (enum: senin, selasa, rabu, kamis, jumat, sabtu, minggu)
- start_time
- end_time
- room (nullable)
- teacher_name (nullable)
- notes (nullable)
- created_at
- updated_at

Validasi bentrok (BR-20) dicek berdasarkan `user_id` + `day` + irisan `start_time`-`end_time`.

### Events
- id
- scope (enum: personal, group)
- user_id (pembuat event pribadi, nullable untuk event kelompok)
- group_id (nullable, terisi untuk event kelompok)
- created_by
- title
- event_date
- start_time
- end_time (nullable)
- notes (nullable)
- marker (warna atau ikon)
- created_at
- updated_at

Event kelompok disimpan satu baris dengan `group_id`. Kalender setiap anggota mengambil event dari kelompok tempat ia menjadi anggota aktif.

### Tasks
- id
- subject_id (nullable, terisi untuk tugas individu)
- group_id (nullable)
- title
- description
- deadline (NOT NULL, timestamp dengan zona waktu)
- priority_manual (boolean)
- difficulty (nullable: mudah, sedang, sulit)
- show_in_calendar (boolean, default false)
- status (enum: to_do, in_progress, review, done)
- notes
- created_by
- created_at
- updated_at

### Task Members
- id
- task_id
- user_id
- created_at

### Attachments
- id
- task_id
- type (enum: file, link)
- file_name (untuk file)
- file_url_or_path (untuk file)
- link_url (untuk tautan)
- file_size (untuk file)
- uploaded_by
- created_at

### Groups
- id
- name
- subject_name (NOT NULL)
- owner_id
- invite_token (unik, satu aktif per kelompok)
- created_at
- updated_at

### Group Members
- id
- group_id
- user_id
- role (enum: owner, member)
- joined_at

Satu user hanya boleh memiliki satu baris aktif per group_id.

### Logs
- id
- group_id
- date
- attendees
- decisions
- action_items
- next_meeting_date (nullable)
- created_by
- created_at
- updated_at

### Reminders dan Notifications

Ditahan. Lihat bagian 14.

------------------------------------------------------------------------

## 19. Permission Matrix

| Fitur | Owner | Member |
|---|---|---|
| Melihat kelompok, anggota, tugas, dan log | Ya | Ya |
| Membagikan dan membuat ulang link undangan | Ya | Tidak |
| Mengundang anggota baru | Ya | Tidak |
| Menghapus anggota | Ya | Tidak |
| Membuat tugas kelompok | Ya | Ya |
| Mengedit atau menghapus tugas kelompok | Semua tugas | Tugas yang dibuat sendiri |
| Menugaskan anggota | Semua tugas | Tugas yang dibuat sendiri |
| Mengubah status, evidence, dan notes | Semua tugas | Tugas yang ditugaskan kepadanya |
| Upload evidence | Ya | Tugas yang ditugaskan kepadanya |
| Membuat log | Ya | Ya |
| Mengedit atau menghapus log | Semua log | Log yang dibuat sendiri |
| Membuat, mengedit, atau menghapus event kelompok | Ya | Tidak |
| Mengubah nama mata pelajaran kelompok | Ya | Tidak |
| Mentransfer ownership | Ya | Tidak |
| Menghapus kelompok | Ya | Tidak |
| Keluar dari kelompok | Hanya setelah transfer ownership, atau jika satu-satunya anggota (hapus kelompok) | Ya |

------------------------------------------------------------------------

## 20. Acceptance Criteria

### Authentication
- User dapat mendaftar dengan nama, email, dan password.
- Email duplikat ditolak sistem.
- User dapat login dengan email dan password yang valid.
- User dapat logout dan sesi menjadi tidak valid.
- Password tidak pernah disimpan dalam bentuk plaintext.

### Dashboard
- User dapat melihat Progres Tugas dan Completion %.
- User dapat melihat Upcoming Deadlines.
- User dapat melihat daftar Prioritas.
- Sistem menandai tugas overdue secara otomatis.
- Tugas overdue menggunakan indikator merah.
- User dapat membuat tugas melalui Quick Add Task.
- Tidak ada leaderboard.

### Mata Pelajaran
- User dapat membuka `Tugas - JadwalStudio` dan melihat daftar mata pelajaran.
- User dapat menambah, mengganti nama, dan menghapus mata pelajaran.
- User tidak dapat membuat nama mata pelajaran duplikat.
- User tidak dapat menghapus mata pelajaran yang masih dipakai tugas individu atau jadwal.

### Jadwal Pelajaran
- User dapat membuka `Jadwal - JadwalStudio`.
- User dapat melihat jadwal berdasarkan tab hari (Senin sampai Minggu).
- User dapat menambahkan jadwal dengan memilih Mata Pelajaran, Hari, Jam Mulai, dan Jam Selesai.
- User dapat mengisi Ruangan, Nama Guru, dan Catatan secara opsional.
- Sistem menolak jadwal jika Jam Selesai tidak lebih besar dari Jam Mulai.
- Sistem menolak jadwal yang bentrok dengan jadwal lain milik user pada hari yang sama.
- User dapat mengedit dan menghapus jadwal miliknya (dengan konfirmasi saat hapus).
- Jadwal baru langsung tampil pada tab hari yang sesuai.
- Empty state ditampilkan jika user belum memiliki jadwal.

### Kalender dan Event
- User dapat melihat kalender yang menampilkan jadwal pelajaran, event pribadi, dan event kelompok.
- User dapat membuat, mengedit, dan menghapus event pribadi.
- Owner dapat membuat event kelompok dengan tanggal, jam, dan penanda.
- Event kelompok tampil di kalender seluruh anggota aktif dengan penanda yang sama.
- Perubahan atau penghapusan event kelompok langsung terlihat oleh seluruh anggota.
- Anggota yang keluar tidak lagi melihat event kelompok tersebut.

### Tugas Individu
- User dapat membuat tugas individu dengan judul, mata pelajaran, dan deadline (tanggal dan jam).
- Sistem menolak penyimpanan jika deadline kosong.
- User dapat menentukan prioritas manual.
- User dapat mengisi tingkat kesulitan secara opsional.
- User dapat menambahkan deskripsi, file, dan tautan.
- User dapat menambahkan notes.
- User dapat memilih apakah tugas tampil di kalender (default: tidak).
- Tugas baru berstatus To Do.
- Prioritas otomatis aktif 3 hari sebelum deadline, selama status bukan Done.
- User dapat mengedit dan menghapus tugas miliknya (dengan konfirmasi saat hapus).

### Tugas Kelompok
- User dapat membuat kelompok dengan nama dan satu mata pelajaran.
- Owner dapat membagikan link undangan.
- Owner dapat membuat ulang link. Link lama otomatis tidak valid.
- User lain dapat bergabung menggunakan link dan menjadi member.
- Owner dapat mengundang anggota baru melalui link.
- Owner dapat menghapus anggota.
- Owner dapat mentransfer ownership.
- Owner dapat menghapus kelompok dengan konfirmasi.
- Member dapat keluar dari kelompok dengan konfirmasi.
- Owner tidak dapat keluar selama masih ada anggota lain tanpa transfer.
- Tugas kelompok dapat ditugaskan kepada satu atau lebih anggota.
- Semua anggota dapat melihat tugas kelompok dan status anggota.
- Member dapat mengubah status, evidence, dan notes pada tugas yang ditugaskan kepadanya.

### Anggota dan Log
- Anggota dapat melihat daftar anggota dengan role dan Contribution %.
- Contribution % bernilai 0% jika Assigned Tasks = 0.
- User dapat membuat log dengan tanggal, attendees, keputusan, dan action items.
- Next meeting date pada log bersifat opsional.

------------------------------------------------------------------------

## 21. UI Requirements

Ukuran desain utama: 390 x 884 px, mengacu pada Figma. Implementasi Android menyesuaikan kepadatan layar.

Elemen visual utama:
- Background cream.
- Sage green sebagai warna utama.
- Heading menggunakan gaya serif (Lora).
- Body dan input menggunakan sans-serif (Inter atau Poppins).
- Rounded cards dan input.
- Spacing konsisten.
- Bottom navigation tetap konsisten antar halaman utama.
- Warna merah hanya digunakan untuk kondisi penting seperti Overdue.

### Tambah Tugas
Field: Judul Tugas, Mata Pelajaran, Deadline (tanggal dan jam), Prioritas, Tingkat Kesulitan, Deskripsi, Lampiran (file dan tautan), Tampilkan di kalender, tombol Simpan Tugas.

### Halaman Jadwal
- Header dengan brand JadwalStudio.
- Tab hari berbentuk pill/chip (Senin sampai Minggu).
- Tampilan kalender sebagai tampilan kedua (desain perlu disiapkan).
- Empty state dengan ilustrasi kalender.
- Tombol mengambang bulat `+` warna sage green.
- Bottom navigation dengan tab Jadwal aktif.

### Tambah Jadwal
- Back button dan judul "Tambah Jadwal".
- Field Mata Pelajaran dengan placeholder "Pilih mata pelajaran".
- Field Hari berbentuk pill/chip.
- Field Jam Mulai dan Jam Selesai berdampingan dengan format Jam:Menit.
- Field Ruangan dan Nama Guru dengan ikon di kiri input.
- Field Catatan berupa textarea.
- Tombol `SIMPAN JADWAL` full-width sage green.
- Label field uppercase dengan tanda `*` merah untuk field wajib.

### Tambah Event
Field: Judul, Tanggal, Jam Mulai, Jam Selesai, Catatan, Penanda. Desain perlu disiapkan.

------------------------------------------------------------------------

## 22. Empty States

### Tidak ada tugas
- Ilustrasi sederhana.
- "Belum ada tugas."
- Tombol "Tambah Tugas."

### Tidak ada jadwal pelajaran
- Ilustrasi kalender.
- "Belum Ada Jadwal."
- "Kamu belum menambahkan jadwal pelajaran. Yuk, buat jadwal pertamamu sekarang!"
- Tombol mengambang `+` (Tambah Jadwal).

### Tidak ada event
- "Belum ada event."
- Tombol "Tambah Event."

### Tidak ada mata pelajaran
- "Belum ada mata pelajaran."
- Tombol "Tambahkan Mata Pelajaran."

### Tidak ada anggota kelompok
- "Belum ada anggota."
- Tombol "Bagikan Link Kelompok."

### Tidak ada log
- "Belum ada catatan meeting."
- Tombol "Tambah Log."

------------------------------------------------------------------------

## 23. Error Handling

Form harus memberikan feedback jika:
- Field wajib kosong.
- Deadline kosong atau tidak valid.
- Jam Selesai tidak lebih besar dari Jam Mulai.
- Jadwal bentrok dengan jadwal lain pada hari yang sama.
- Mata pelajaran tidak dapat dihapus karena masih dipakai.
- Nama mata pelajaran sudah ada.
- File terlalu besar setelah kompresi.
- Format file tidak didukung.
- Tautan tidak valid (bukan http atau https).
- Invite link tidak valid atau sudah dibuat ulang.
- User sudah menjadi anggota kelompok.
- User tidak memiliki izin.
- Owner tidak dapat keluar sebelum mentransfer ownership.
- Gagal menyimpan data.
- Gagal upload file.

Pesan error harus singkat dan jelas.

------------------------------------------------------------------------

## 24. Security Requirements

- Password disimpan menggunakan hashing yang aman. Password plaintext tidak boleh disimpan.
- Token sesi disimpan dengan aman di perangkat.
- Invite token harus unik dan sulit ditebak.
- User tidak boleh mengakses data kelompok yang bukan miliknya.
- Setiap aksi yang hanya boleh dilakukan owner divalidasi di backend.
- Setiap aksi yang berbeda antara owner dan member divalidasi di backend.
- Upload file divalidasi tipe dan ukurannya di backend.
- Tautan divalidasi formatnya di backend (http atau https).
- Permission tidak boleh dipercaya hanya dari frontend.
- Semua perubahan data divalidasi server-side.

------------------------------------------------------------------------

## 25. Performance Requirements

- Dashboard memuat data utama tanpa mengambil seluruh database.
- Query tugas individu dan tugas kelompok yang ditugaskan kepada user harus efisien.
- Gunakan pagination untuk daftar tugas yang besar.
- Kompresi foto dan upload file tidak boleh memblokir UI.
- Gunakan lazy loading untuk data yang tidak langsung diperlukan.
- Kalender hanya memuat event pada rentang bulan yang sedang ditampilkan.

------------------------------------------------------------------------

## 26. MVP Scope

Fitur wajib MVP:
1. Login dan Register
2. Dashboard
3. Tugas dan Mata Pelajaran (tambah, ubah nama, hapus)
4. Tambah Tugas Individu
5. Tambah Tugas Kelompok
6. Deadline (tanggal dan jam, wajib)
7. Prioritas manual dan otomatis
8. Tingkat kesulitan (opsional)
9. Status
10. Overdue
11. Kelompok dan role (owner, member)
12. Group Invite Link
13. Hapus dan keluar anggota
14. Transfer ownership
15. Hapus kelompok
16. Jadwal Pelajaran (tambah, lihat, ubah, hapus, Senin sampai Minggu)
17. Kalender dengan event pribadi dan event kelompok
18. Evidence (file dan tautan)
19. Notes
20. Contribution %
21. Log

Fitur di luar MVP:
- Voting (menunggu diskusi)
- Notifikasi dan pengingat (ditahan, dijadwalkan semester berikutnya)
- Role wakil ketua / admin (dihapus dari desain)
- Reset password otomatis
- Menyembunyikan event tertentu
- Expiration invite link berbasis waktu
- Izin granular per member di luar role
- Hapus akun
- Statistik lanjutan
- Search global
- Kalender lanjutan (tampilan minggu dan hari, sinkronisasi kalender eksternal)
- Activity feed
- Gamification
- Leaderboard
- Versi iOS dan web responsive

------------------------------------------------------------------------

## 27. Development Priority

### P0 - Wajib
- Authentication
- Dashboard
- Subjects (tambah, ubah nama, hapus dengan batasan)
- Tugas individu
- Tugas kelompok
- Kelompok
- Group Members dan role (owner, member)
- Invite Link
- Remove Member
- Transfer Ownership
- Hapus Kelompok dan keluar kelompok
- Deadline (wajib)
- Prioritas manual dan otomatis
- Tingkat kesulitan
- Status
- Overdue
- Jadwal Pelajaran (Halaman Jadwal dan Tambah Jadwal)
- Kalender dasar dengan event pribadi dan event kelompok

### P1 - Penting
- Notifikasi dan pengingat: ditahan, dijadwalkan semester berikutnya (lihat bagian 14)
- Evidence (file dan tautan)
- Notes
- Anggota (database anggota)
- Contribution %
- Upcoming Deadlines
- Completion %
- Log

### P2 - Pengembangan
- Expiration invite link
- Menyembunyikan event tertentu
- Reset password
- Search
- Advanced filtering
- Analytics
- Activity history
- Hapus akun

------------------------------------------------------------------------

## 28. Definition of Done

Sebuah fitur dianggap selesai jika:
- UI sesuai desain Figma atau pedoman Android bila ada perbedaan yang disepakati.
- Responsif pada layar Android umum dengan lebar sekitar 390 dp.
- Validasi frontend berjalan.
- Validasi backend berjalan.
- Data tersimpan dengan benar.
- Permission diterapkan di backend.
- Error state tersedia.
- Empty state tersedia.
- Loading state tersedia jika proses membutuhkan waktu.
- Acceptance criteria terpenuhi.
- Diuji di emulator atau perangkat Android.
- Tidak merusak fitur lain yang sudah ada.

------------------------------------------------------------------------

## 29. Keputusan yang Sudah Disepakati dan Status Fitur

Keputusan terbaru (v1.5):

1. Seluruh fitur notifikasi dan pengingat ditahan dan dilanjutkan pada semester berikutnya, sesuai hasil diskusi dengan tim dev.
2. Role wakil ketua (admin) dihapus. Seluruh fitur admin dimiliki owner.

Keputusan sebelumnya yang masih berlaku:

3. Tugas dapat ditampilkan di kalender melalui opsi saat membuat tugas. Default tidak tampil.
4. Tingkat kesulitan hanya memengaruhi urutan. Jendela prioritas otomatis tetap 3 hari sebelum deadline.
5. Owner lama menjadi member setelah transfer ownership.
6. Hanya owner yang dapat membagikan dan membuat ulang link undangan.
7. Mata pelajaran yang masih dipakai tidak dapat dihapus untuk saat ini.
8. Evidence dan Notes tetap P1.
9. Desain Figma untuk kalender dan form event sudah tersedia dan akan dibagikan oleh user. Desain tersebut belum dimasukkan ke dokumen ini.
10. Next meeting date pada log otomatis membuat event kelompok yang tampil di kalender seluruh anggota.
11. Tautan dapat digunakan sebagai evidence.
12. Owner dapat mengubah nama mata pelajaran kelompok.
13. Voting dan jadwal pertemuan ditahan. Fokus saat ini adalah garis besar fitur.
