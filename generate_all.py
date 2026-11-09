import subprocess
import os

os.makedirs("docs_bab3", exist_ok=True)

def convert_to_png(svg_path, png_path, density=150):
    cmd = ["magick", "-density", str(density), svg_path, png_path]
    res = subprocess.run(cmd, capture_output=True, text=True)
    if res.returncode != 0:
        cmd = ["convert", "-density", str(density), svg_path, png_path]
        res = subprocess.run(cmd, capture_output=True, text=True)
    print(f"Generated {png_path} (exit {res.returncode})")

# -------------------------------------------------------------
# 1. FLOWCHART MANUAL (As-Is Process)
# -------------------------------------------------------------
svg_manual = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1100 1480" width="1100" height="1480">
  <defs>
    <style>
      .title { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 22px; font-weight: bold; fill: #2C3E35; }
      .subtitle { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 13px; fill: #607268; }
      .lane-title { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 15px; font-weight: bold; fill: #FFFFFF; }
      .node-text { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 12px; fill: #263238; }
      .node-bold { font-weight: bold; }
      .desc-text { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 11px; fill: #546E7A; }
      .tag-text { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 11px; font-weight: bold; fill: #C62828; }
      .line { stroke: #546E7A; stroke-width: 1.8; fill: none; }
      .line-accent { stroke: #D32F2F; stroke-width: 1.8; stroke-dasharray: 4,4; fill: none; }
    </style>
    <marker id="arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
      <path d="M 0 1 L 10 5 L 0 9 z" fill="#546E7A" />
    </marker>
    <marker id="arrow-red" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
      <path d="M 0 1 L 10 5 L 0 9 z" fill="#D32F2F" />
    </marker>
    <filter id="shadow" x="-5%" y="-5%" width="110%" height="110%">
      <feDropShadow dx="0" dy="2" stdDeviation="3" flood-opacity="0.08"/>
    </filter>
  </defs>

  <!-- Background -->
  <rect width="1100" height="1480" fill="#FBFBF9"/>

  <!-- Header Header Banner -->
  <rect x="30" y="25" width="1040" height="65" rx="8" fill="#E8EFEA" stroke="#C4D7CC" stroke-width="1.5"/>
  <text x="50" y="55" class="title">Gambar 3.2 Flowchart Manual (Prosedur Berjalan Saat Ini)</text>
  <text x="50" y="75" class="subtitle">Sistem Pengelolaan Jadwal Pelajaran dan Tugas Sebelum Implementasi JadwalStudio</text>

  <!-- Swimlanes Backgrounds -->
  <!-- Lane 1: Guru / Dosen -->
  <rect x="30" y="110" width="310" height="1330" fill="#FFFFFF" stroke="#DCE4DF" stroke-width="1.5"/>
  <rect x="30" y="110" width="310" height="42" fill="#5B7264"/>
  <text x="185" y="136" class="lane-title" text-anchor="middle">GURU / DOSEN</text>

  <!-- Lane 2: Siswa (Pengguna Utama) -->
  <rect x="340" y="110" width="420" height="1330" fill="#FFFFFF" stroke="#DCE4DF" stroke-width="1.5"/>
  <rect x="340" y="110" width="420" height="42" fill="#4B6355"/>
  <text x="550" y="136" class="lane-title" text-anchor="middle">SISWA / MAHASISWA (MANDIRI / KETUA)</text>

  <!-- Lane 3: Rekan Kelompok -->
  <rect x="760" y="110" width="310" height="1330" fill="#FFFFFF" stroke="#DCE4DF" stroke-width="1.5"/>
  <rect x="760" y="110" width="310" height="42" fill="#5B7264"/>
  <text x="915" y="136" class="lane-title" text-anchor="middle">ANGGOTA KELOMPOK</text>

  <!-- Swimlane Content -->

  <!-- 1. Start (Guru) -->
  <rect x="95" y="180" width="180" height="46" rx="23" fill="#E0EBE4" stroke="#5B7264" stroke-width="2" filter="url(#shadow)"/>
  <text x="185" y="208" class="node-text node-bold" text-anchor="middle" fill="#2E4236">MULAI</text>

  <!-- Line Guru start to info -->
  <path d="M 185 226 L 185 255" class="line" marker-end="url(#arrow)"/>

  <!-- 2. Process Guru: Memberikan Jadwal & Tugas -->
  <rect x="70" y="255" width="230" height="70" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="185" y="278" class="node-text node-bold" text-anchor="middle">Memberikan Materi,</text>
  <text x="185" y="296" class="node-text" text-anchor="middle">Jadwal &amp; Instruksi Tugas</text>
  <text x="185" y="313" class="desc-text" text-anchor="middle">(Lisan di kelas / broadcast WA)</text>

  <!-- Line from Guru to Siswa Receive -->
  <path d="M 300 290 L 440 290" class="line" marker-end="url(#arrow)"/>

  <!-- 3. Siswa: Catat Manual -->
  <rect x="440" y="255" width="220" height="70" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="550" y="278" class="node-text node-bold" text-anchor="middle">Mencatat Jadwal &amp; Tugas</text>
  <text x="550" y="296" class="node-text" text-anchor="middle">di Catatan Manual</text>
  <text x="550" y="313" class="desc-text" text-anchor="middle">(Buku agenda / memo HP pribadi)</text>

  <!-- Line down to Decision -->
  <path d="M 550 325 L 550 365" class="line" marker-end="url(#arrow)"/>

  <!-- 4. Decision: Jenis Tugas? -->
  <polygon points="550,365 650,410 550,455 450,410" fill="#FFF8E7" stroke="#E0A93B" stroke-width="1.8" filter="url(#shadow)"/>
  <text x="550" y="407" class="node-text node-bold" text-anchor="middle">Jenis</text>
  <text x="550" y="423" class="node-text node-bold" text-anchor="middle">Tugas?</text>

  <!-- Decision Labels -->
  <text x="410" y="405" class="node-text node-bold" fill="#2E7D32">Individu</text>
  <text x="665" y="405" class="node-text node-bold" fill="#1565C0">Kelompok</text>

  <!-- BRANCH A: TUGAS INDIVIDU -->
  <path d="M 450 410 L 390 410 L 390 490" class="line" marker-end="url(#arrow)"/>

  <rect x="350" y="490" width="160" height="60" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="430" y="515" class="node-text node-bold" text-anchor="middle">Pengerjaan Mandiri</text>
  <text x="430" y="533" class="desc-text" text-anchor="middle">Tanpa pengingat otomatis</text>

  <path d="M 430 550 L 430 595" class="line" marker-end="url(#arrow)"/>

  <!-- Problem Callout Individu -->
  <rect x="350" y="595" width="160" height="65" rx="6" fill="#FFEBEE" stroke="#EF9A9A" stroke-width="1.5"/>
  <text x="430" y="618" class="tag-text" text-anchor="middle">! Rawan Lupa Deadline</text>
  <text x="430" y="636" class="desc-text" text-anchor="middle">Jadwal bentrok &amp; catatan</text>
  <text x="430" y="650" class="desc-text" text-anchor="middle">sering terabaikan</text>

  <path d="M 430 660 L 430 1140 L 490 1140" class="line" marker-end="url(#arrow)"/>

  <!-- BRANCH B: TUGAS KELOMPOK -->
  <path d="M 650 410 L 710 410 L 710 470" class="line" marker-end="url(#arrow)"/>

  <!-- B1: Buat Grup WA -->
  <rect x="610" y="470" width="200" height="60" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="710" y="495" class="node-text node-bold" text-anchor="middle">Membuat Grup WA Baru</text>
  <text x="710" y="513" class="node-text" text-anchor="middle">&amp; Undang Anggota</text>

  <!-- Line to Anggota -->
  <path d="M 810 500 L 830 500 L 830 550 L 860 550" class="line" marker-end="url(#arrow)"/>

  <rect x="830" y="550" width="170" height="50" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="915" y="572" class="node-text node-bold" text-anchor="middle">Bergabung ke Grup WA</text>
  <text x="915" y="588" class="desc-text" text-anchor="middle">Konfirmasi keikutsertaan</text>

  <!-- Diskusi pembagian tugas -->
  <path d="M 915 600 L 915 640 L 660 640" class="line" marker-end="url(#arrow)"/>

  <rect x="540" y="660" width="220" height="70" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="650" y="683" class="node-text node-bold" text-anchor="middle">Diskusi Pembagian Tugas</text>
  <text x="650" y="701" class="node-text" text-anchor="middle">via Obrolan Chat Text</text>
  <text x="650" y="718" class="desc-text" text-anchor="middle">(Rawan salah paham &amp; tidak rapi)</text>

  <!-- Anggota kerja masing2 -->
  <path d="M 650 730 L 650 770 L 915 770 L 915 800" class="line" marker-end="url(#arrow)"/>

  <rect x="820" y="800" width="190" height="65" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="915" y="823" class="node-text node-bold" text-anchor="middle">Pengerjaan Masing-Masing</text>
  <text x="915" y="841" class="node-text" text-anchor="middle">Tanpa Tracking Status</text>
  <text x="915" y="857" class="desc-text" text-anchor="middle">(Tidak tahu siapa yang aktif)</text>

  <!-- Saling tanya status -->
  <path d="M 915 865 L 915 900" class="line" marker-end="url(#arrow)"/>

  <rect x="820" y="900" width="190" height="55" rx="6" fill="#FFF9C4" stroke="#FBC02D" stroke-width="1.5"/>
  <text x="915" y="922" class="node-text node-bold" text-anchor="middle" fill="#F57F17">Saling Tanya di Grup:</text>
  <text x="915" y="940" class="desc-text" text-anchor="middle" fill="#5D4037">"Bagian lu udah selesai?"</text>

  <!-- Kirim file tercecer -->
  <path d="M 915 955 L 915 990" class="line" marker-end="url(#arrow)"/>

  <rect x="820" y="990" width="190" height="65" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="915" y="1013" class="node-text node-bold" text-anchor="middle">Kirim File via Chat WA</text>
  <text x="915" y="1031" class="node-text" text-anchor="middle">atau Link Google Drive</text>
  <text x="915" y="1047" class="desc-text" text-anchor="middle">(File tertumpuk obrolan)</text>

  <!-- Kembali ke Siswa/Ketua untuk kompilasi -->
  <path d="M 820 1022 L 670 1022 L 670 1070" class="line" marker-end="url(#arrow)"/>

  <rect x="560" y="1070" width="220" height="70" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="670" y="1093" class="node-text node-bold" text-anchor="middle">Kompilasi Manual</text>
  <text x="670" y="1111" class="node-text" text-anchor="middle">Menggabungkan File Anggota</text>
  <text x="670" y="1127" class="desc-text" text-anchor="middle">(Rawan revisi &amp; duplikasi versi)</text>

  <!-- Konvergensi Tugas Akhir -->
  <path d="M 670 1140 L 670 1175 L 590 1175" class="line"/>
  <path d="M 490 1140 L 490 1175 L 590 1175" class="line"/>
  <path d="M 590 1175 L 590 1210" class="line" marker-end="url(#arrow)"/>

  <rect x="480" y="1210" width="220" height="60" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="590" y="1234" class="node-text node-bold" text-anchor="middle">Menyerahkan Hasil Tugas</text>
  <text x="590" y="1252" class="node-text" text-anchor="middle">ke Guru / Dosen</text>

  <!-- Penyerahan ke Guru -->
  <path d="M 480 1240 L 290 1240" class="line" marker-end="url(#arrow)"/>

  <rect x="80" y="1210" width="210" height="60" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="185" y="1234" class="node-text node-bold" text-anchor="middle">Menerima &amp; Menilai</text>
  <text x="185" y="1252" class="node-text" text-anchor="middle">Hasil Pengerjaan Tugas</text>

  <!-- Selesai -->
  <path d="M 185 1270 L 185 1320" class="line" marker-end="url(#arrow)"/>

  <rect x="95" y="1320" width="180" height="46" rx="23" fill="#E0EBE4" stroke="#5B7264" stroke-width="2" filter="url(#shadow)"/>
  <text x="185" y="1348" class="node-text node-bold" text-anchor="middle" fill="#2E4236">SELESAI</text>

  <!-- Pain point summary footnote box -->
  <rect x="40" y="1390" width="1020" height="40" rx="6" fill="#FFF3E0" stroke="#FFE0B2"/>
  <text x="50" y="1415" class="desc-text" fill="#E65100">
    <tspan font-weight="bold">Kelemahan Sistem Berjalan:</tspan> Informasi jadwal sering bentrok, deadline terlupakan karena notulen di grup tertimbun chat, pembagian tugas tidak transparan, dan bukti pengerjaan tersebar tanpa validasi terpusat.
  </text>
</svg>"""

with open("docs_bab3/3.2_diagram_flowchart_manual.svg", "w") as f:
    f.write(svg_manual)

convert_to_png("docs_bab3/3.2_diagram_flowchart_manual.svg", "docs_bab3/3.2_diagram_flowchart_manual.png", 150)

# -------------------------------------------------------------
# 2. FLOWCHART SISTEM (To-Be Process - JadwalStudio)
# -------------------------------------------------------------
svg_sistem = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1180 1860" width="1180" height="1860">
  <defs>
    <style>
      .title { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 22px; font-weight: bold; fill: #2C3E35; }
      .subtitle { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 13px; fill: #607268; }
      .lane-title { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 15px; font-weight: bold; fill: #FFFFFF; }
      .node-text { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 12px; fill: #263238; }
      .node-bold { font-weight: bold; }
      .desc-text { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 11px; fill: #546E7A; }
      .line { stroke: #546E7A; stroke-width: 1.8; fill: none; }
      .line-accent { stroke: #2E7D32; stroke-width: 1.8; fill: none; }
      .line-warn { stroke: #C62828; stroke-width: 1.8; stroke-dasharray: 4,4; fill: none; }
      .badge-yes { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 11px; font-weight: bold; fill: #2E7D32; }
      .badge-no { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 11px; font-weight: bold; fill: #C62828; }
    </style>
    <marker id="arr" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
      <path d="M 0 1 L 10 5 L 0 9 z" fill="#546E7A" />
    </marker>
    <marker id="arr-green" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
      <path d="M 0 1 L 10 5 L 0 9 z" fill="#2E7D32" />
    </marker>
    <marker id="arr-red" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
      <path d="M 0 1 L 10 5 L 0 9 z" fill="#C62828" />
    </marker>
    <filter id="shadow" x="-5%" y="-5%" width="110%" height="110%">
      <feDropShadow dx="0" dy="2" stdDeviation="3" flood-opacity="0.08"/>
    </filter>
  </defs>

  <!-- Background -->
  <rect width="1180" height="1860" fill="#FBFBF9"/>

  <!-- Banner Header -->
  <rect x="30" y="20" width="1120" height="65" rx="8" fill="#E8EFEA" stroke="#C4D7CC" stroke-width="1.5"/>
  <text x="50" y="48" class="title">Gambar 3.3 Flowchart Sistem JadwalStudio (Usulan Sistem Baru)</text>
  <text x="50" y="68" class="subtitle">Alur Kerja Terpadu: Autentikasi, Manajemen Jadwal, Tugas Individu, Kolaborasi Kelompok &amp; Kalender</text>

  <!-- Swimlanes Backgrounds -->
  <!-- Lane 1: Siswa / Pengguna -->
  <rect x="30" y="100" width="340" height="1720" fill="#FFFFFF" stroke="#DCE4DF" stroke-width="1.5"/>
  <rect x="30" y="100" width="340" height="42" fill="#5B7264"/>
  <text x="200" y="126" class="lane-title" text-anchor="middle">PENGGUNA (SISWA / MAHASISWA)</text>

  <!-- Lane 2: Aplikasi Mobile JadwalStudio (Kotlin/Compose) -->
  <rect x="370" y="100" width="460" height="1720" fill="#FFFFFF" stroke="#DCE4DF" stroke-width="1.5"/>
  <rect x="370" y="100" width="460" height="42" fill="#4B6355"/>
  <text x="600" y="126" class="lane-title" text-anchor="middle">APLIKASI ANDROID (JADWALSTUDIO CLIENT)</text>

  <!-- Lane 3: Backend & Database (Supabase Cloud) -->
  <rect x="830" y="100" width="320" height="1720" fill="#FFFFFF" stroke="#DCE4DF" stroke-width="1.5"/>
  <rect x="830" y="100" width="320" height="42" fill="#3D5346"/>
  <text x="990" y="126" class="lane-title" text-anchor="middle">BACKEND &amp; SUPABASE DATABASE</text>

  <!-- 1. Start -->
  <rect x="110" y="165" width="180" height="45" rx="22" fill="#E0EBE4" stroke="#5B7264" stroke-width="2" filter="url(#shadow)"/>
  <text x="200" y="193" class="node-text node-bold" text-anchor="middle" fill="#2E4236">MULAI</text>

  <path d="M 200 210 L 200 245" class="line" marker-end="url(#arr)"/>

  <!-- User opens app -->
  <rect x="90" y="245" width="220" height="50" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="200" y="267" class="node-text node-bold" text-anchor="middle">Buka Aplikasi JadwalStudio</text>
  <text x="200" y="284" class="desc-text" text-anchor="middle">Inisialisasi Splash &amp; Session</text>

  <path d="M 310 270 L 480 270" class="line" marker-end="url(#arr)"/>

  <!-- App checks session in KeyStore -->
  <rect x="480" y="245" width="240" height="50" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="600" y="267" class="node-text node-bold" text-anchor="middle">Cek Token Sesi Terenkripsi</text>
  <text x="600" y="284" class="desc-text" text-anchor="middle">(AndroidKeyStore AES-256)</text>

  <path d="M 600 295 L 600 330" class="line" marker-end="url(#arr)"/>

  <!-- Decision: Sesi Valid? -->
  <polygon points="600,330 690,365 600,400 510,365" fill="#FFF8E7" stroke="#E0A93B" stroke-width="1.8" filter="url(#shadow)"/>
  <text x="600" y="362" class="node-text node-bold" text-anchor="middle">Sesi Aktif</text>
  <text x="600" y="376" class="node-text node-bold" text-anchor="middle">&amp; Valid?</text>

  <!-- Tidak valid -> Form Login -->
  <path d="M 510 365 L 200 365 L 200 420" class="line" marker-end="url(#arr)"/>
  <text x="320" y="358" class="badge-no">Tidak</text>

  <rect x="85" y="420" width="230" height="60" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="200" y="443" class="node-text node-bold" text-anchor="middle">Input Akun (Login / Register)</text>
  <text x="200" y="461" class="desc-text" text-anchor="middle">Email &amp; Password</text>

  <!-- Send credentials to Supabase Auth -->
  <path d="M 315 450 L 890 450" class="line" marker-end="url(#arr)"/>

  <rect x="890" y="420" width="200" height="60" rx="6" fill="#EDE7F6" stroke="#7E57C2" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="990" y="443" class="node-text node-bold" text-anchor="middle" fill="#4527A0">Supabase Auth</text>
  <text x="990" y="461" class="desc-text" text-anchor="middle" fill="#512DA8">Verifikasi &amp; Terbitkan JWT</text>

  <!-- Token back to app -->
  <path d="M 990 480 L 990 520 L 730 520" class="line" marker-end="url(#arr)"/>

  <!-- Decision Sesi Valid = Ya connects down to load app state -->
  <path d="M 600 400 L 600 500" class="line" marker-end="url(#arr)"/>
  <text x="610" y="425" class="badge-yes">Ya</text>

  <!-- Load App State RPC -->
  <rect x="470" y="500" width="260" height="65" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="600" y="523" class="node-text node-bold" text-anchor="middle">Request get_app_state()</text>
  <text x="600" y="541" class="desc-text" text-anchor="middle">Ambil Data Jadwal, Tugas, Kelompok</text>

  <path d="M 730 535 L 890 535" class="line" marker-end="url(#arr)"/>

  <rect x="890" y="510" width="200" height="60" rx="6" fill="#EDE7F6" stroke="#7E57C2" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="990" y="533" class="node-text node-bold" text-anchor="middle" fill="#4527A0">Query RPC Supabase</text>
  <text x="990" y="551" class="desc-text" text-anchor="middle" fill="#512DA8">Filter RLS per user_id</text>

  <path d="M 990 570 L 990 610 L 730 610" class="line" marker-end="url(#arr)"/>

  <!-- Tampilkan Dashboard -->
  <rect x="470" y="590" width="260" height="70" rx="6" fill="#E8F5E9" stroke="#4CAF50" stroke-width="1.8" filter="url(#shadow)"/>
  <text x="600" y="613" class="node-text node-bold" text-anchor="middle" fill="#1B5E20">Tampilkan Dashboard</text>
  <text x="600" y="630" class="desc-text" text-anchor="middle">- Progres % &amp; Upcoming Deadlines</text>
  <text x="600" y="645" class="desc-text" text-anchor="middle">- Hitung Otomatis Overdue (Merah)</text>

  <path d="M 470 625 L 315 625" class="line" marker-end="url(#arr)"/>

  <!-- User Navigates Menu -->
  <rect x="85" y="595" width="230" height="60" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="200" y="618" class="node-text node-bold" text-anchor="middle">Pilih Menu Aksi di Aplikasi</text>
  <text x="200" y="636" class="desc-text" text-anchor="middle">(Bottom Bar / Quick Add)</text>

  <!-- Router Line Down -->
  <path d="M 200 655 L 200 700" class="line" marker-end="url(#arr)"/>

  <!-- Decision: Menu Mana? -->
  <polygon points="200,700 290,740 200,780 110,740" fill="#FFF8E7" stroke="#E0A93B" stroke-width="1.8" filter="url(#shadow)"/>
  <text x="200" y="736" class="node-text node-bold" text-anchor="middle">Pilihan</text>
  <text x="200" y="750" class="node-text node-bold" text-anchor="middle">Fitur?</text>

  <!-- ==================== FITUR 1: JADWAL PELAJARAN ==================== -->
  <path d="M 290 740 L 400 740 L 400 800" class="line" marker-end="url(#arr)"/>
  <text x="320" y="732" class="desc-text" font-weight="bold" fill="#37474F">1. Jadwal</text>

  <rect x="85" y="800" width="230" height="65" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="200" y="823" class="node-text node-bold" text-anchor="middle">Input Form Jadwal</text>
  <text x="200" y="840" class="desc-text" text-anchor="middle">Hari, Mapel, Jam Mulai-Selesai,</text>
  <text x="200" y="854" class="desc-text" text-anchor="middle">Ruangan &amp; Nama Guru</text>

  <path d="M 315 832 L 470 832" class="line" marker-end="url(#arr)"/>

  <!-- Validasi Jam & Bentrok -->
  <polygon points="600,805 700,845 600,885 500,845" fill="#FFF8E7" stroke="#E0A93B" stroke-width="1.8" filter="url(#shadow)"/>
  <text x="600" y="840" class="node-text node-bold" text-anchor="middle">Validasi Bentrok</text>
  <text x="600" y="855" class="node-text node-bold" text-anchor="middle">&amp; Jam Selesai &gt; Mulai?</text>

  <!-- Jika Bentrok -> Error -->
  <path d="M 600 805 L 600 770 L 450 770" class="line-warn" marker-end="url(#arr-red)"/>
  <text x="610" y="785" class="badge-no">Bentrok / Salah</text>

  <rect x="340" y="755" width="110" height="30" rx="4" fill="#FFEBEE" stroke="#FFCDD2"/>
  <text x="395" y="774" class="desc-text" font-weight="bold" fill="#C62828" text-anchor="middle">Pesan Error</text>

  <!-- Jika Valid -> Simpan Jadwal ke Supabase -->
  <path d="M 700 845 L 890 845" class="line-accent" marker-end="url(#arr-green)"/>
  <text x="735" y="838" class="badge-yes">Valid</text>

  <rect x="890" y="820" width="200" height="50" rx="6" fill="#EDE7F6" stroke="#7E57C2" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="990" y="842" class="node-text node-bold" text-anchor="middle" fill="#4527A0">Insert / Update Schedules</text>
  <text x="990" y="858" class="desc-text" text-anchor="middle" fill="#512DA8">Tampil di Hari &amp; Kalender</text>

  <!-- ==================== FITUR 2: TUGAS INDIVIDU ==================== -->
  <path d="M 200 780 L 200 930" class="line" marker-end="url(#arr)"/>
  <text x="210" y="890" class="desc-text" font-weight="bold" fill="#37474F">2. Tugas Pribadi</text>

  <rect x="85" y="930" width="230" height="70" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="200" y="952" class="node-text node-bold" text-anchor="middle">Input Tugas Individu</text>
  <text x="200" y="969" class="desc-text" text-anchor="middle">- Judul, Mapel, Deadline (Wajib)</text>
  <text x="200" y="984" class="desc-text" text-anchor="middle">- Prioritas &amp; Evidence (File/Link)</text>

  <path d="M 315 965 L 470 965" class="line" marker-end="url(#arr)"/>

  <!-- Client checks priority rule -->
  <rect x="470" y="935" width="260" height="60" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="600" y="958" class="node-text node-bold" text-anchor="middle">Kalkulasi Prioritas Otomatis</text>
  <text x="600" y="976" class="desc-text" text-anchor="middle">Tandai jika deadline &lt; 3 hari</text>

  <path d="M 730 965 L 890 965" class="line" marker-end="url(#arr)"/>

  <rect x="890" y="935" width="200" height="60" rx="6" fill="#EDE7F6" stroke="#7E57C2" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="990" y="958" class="node-text node-bold" text-anchor="middle" fill="#4527A0">Insert Tasks &amp; Attachments</text>
  <text x="990" y="976" class="desc-text" text-anchor="middle" fill="#512DA8">Status Awal 'To Do'</text>

  <!-- User updates task progress -->
  <path d="M 990 995 L 990 1055 L 315 1055" class="line" marker-end="url(#arr)"/>

  <rect x="85" y="1025" width="230" height="60" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="200" y="1048" class="node-text node-bold" text-anchor="middle">Update Status &amp; Evidence</text>
  <text x="200" y="1066" class="desc-text" text-anchor="middle">(To Do -> In Progress -> Done)</text>

  <!-- ==================== FITUR 3: KOLABORASI KELOMPOK ==================== -->
  <path d="M 110 740 L 45 740 L 45 1160 L 85 1160" class="line" marker-end="url(#arr)"/>
  <text x="50" y="800" class="desc-text" font-weight="bold" fill="#37474F" transform="rotate(-90 50,800)">3. Tugas Kelompok</text>

  <rect x="85" y="1135" width="230" height="65" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="200" y="1158" class="node-text node-bold" text-anchor="middle">Buat Kelompok / Gabung</text>
  <text x="200" y="1175" class="desc-text" text-anchor="middle">Pilih 1 Mapel (Role: Owner)</text>
  <text x="200" y="1189" class="desc-text" text-anchor="middle">atau Join via Link (Role: Member)</text>

  <path d="M 315 1168 L 470 1168" class="line" marker-end="url(#arr)"/>

  <!-- Link Token Generation -->
  <rect x="470" y="1140" width="260" height="60" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="600" y="1163" class="node-text node-bold" text-anchor="middle">Sistem Generate Deep Link</text>
  <text x="600" y="1181" class="desc-text" text-anchor="middle">jadwalstudio://join/&lt;token&gt;</text>

  <path d="M 730 1168 L 890 1168" class="line" marker-end="url(#arr)"/>

  <rect x="890" y="1140" width="200" height="60" rx="6" fill="#EDE7F6" stroke="#7E57C2" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="990" y="1163" class="node-text node-bold" text-anchor="middle" fill="#4527A0">Insert Groups &amp; Members</text>
  <text x="990" y="1181" class="desc-text" text-anchor="middle" fill="#512DA8">Role: Owner / Member</text>

  <!-- Pembagian Tugas Kelompok -->
  <path d="M 990 1200 L 990 1250 L 315 1250" class="line" marker-end="url(#arr)"/>

  <rect x="85" y="1225" width="230" height="65" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="200" y="1248" class="node-text node-bold" text-anchor="middle">Delegasi Tugas Kelompok</text>
  <text x="200" y="1265" class="desc-text" text-anchor="middle">Owner / Pembuat Task meng-assign</text>
  <text x="200" y="1279" class="desc-text" text-anchor="middle">ke 1 atau lebih anggota tim</text>

  <path d="M 315 1258 L 470 1258" class="line" marker-end="url(#arr)"/>

  <!-- Update status by member & contribution calc -->
  <rect x="470" y="1230" width="260" height="60" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="600" y="1253" class="node-text node-bold" text-anchor="middle">Kalkulasi Kontribusi Anggota</text>
  <text x="600" y="1271" class="desc-text" text-anchor="middle">% = (Finished Tasks / Assigned) * 100</text>

  <path d="M 730 1258 L 890 1258" class="line" marker-end="url(#arr)"/>

  <rect x="890" y="1230" width="200" height="60" rx="6" fill="#EDE7F6" stroke="#7E57C2" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="990" y="1253" class="node-text node-bold" text-anchor="middle" fill="#4527A0">Sync Task Members</text>
  <text x="990" y="1271" class="desc-text" text-anchor="middle" fill="#512DA8">Status Done &amp; Bukti Pengerjaan</text>

  <!-- ==================== FITUR 4: NOTULENSI & KALENDER ==================== -->
  <path d="M 990 1290 L 990 1345 L 315 1345" class="line" marker-end="url(#arr)"/>

  <rect x="85" y="1320" width="230" height="60" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="200" y="1343" class="node-text node-bold" text-anchor="middle">Pencatatan Log Meeting</text>
  <text x="200" y="1361" class="desc-text" text-anchor="middle">Tanggal, Hasil &amp; Next Meeting Date</text>

  <path d="M 315 1350 L 470 1350" class="line" marker-end="url(#arr)"/>

  <rect x="470" y="1320" width="260" height="65" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="600" y="1343" class="node-text node-bold" text-anchor="middle">Auto-Generate Event Kalender</text>
  <text x="600" y="1361" class="desc-text" text-anchor="middle">Jika next meeting terisi, buat event</text>
  <text x="600" y="1375" class="desc-text" text-anchor="middle">serentak di kalender semua anggota</text>

  <path d="M 730 1350 L 890 1350" class="line" marker-end="url(#arr)"/>

  <rect x="890" y="1325" width="200" height="55" rx="6" fill="#EDE7F6" stroke="#7E57C2" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="990" y="1348" class="node-text node-bold" text-anchor="middle" fill="#4527A0">Insert Logs &amp; Events</text>
  <text x="990" y="1366" class="desc-text" text-anchor="middle" fill="#512DA8">Sinkron ke Semua Anggota</text>

  <!-- ==================== LOGOUT / EXIT ==================== -->
  <path d="M 200 1380 L 200 1440" class="line" marker-end="url(#arr)"/>

  <rect x="85" y="1440" width="230" height="60" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="200" y="1463" class="node-text node-bold" text-anchor="middle">Opsi Keluar / Logout</text>
  <text x="200" y="1481" class="desc-text" text-anchor="middle">Hapus Token Sesi dari Perangkat</text>

  <path d="M 315 1470 L 470 1470" class="line" marker-end="url(#arr)"/>

  <rect x="470" y="1445" width="260" height="50" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="600" y="1467" class="node-text node-bold" text-anchor="middle">Clear Session Cache &amp; KeyStore</text>
  <text x="600" y="1483" class="desc-text" text-anchor="middle">Reset State Navigasi ke Auth</text>

  <path d="M 600 1495 L 600 1545" class="line" marker-end="url(#arr)"/>

  <!-- End node -->
  <rect x="510" y="1545" width="180" height="46" rx="23" fill="#E0EBE4" stroke="#5B7264" stroke-width="2" filter="url(#shadow)"/>
  <text x="600" y="1573" class="node-text node-bold" text-anchor="middle" fill="#2E4236">SELESAI</text>

  <!-- Footer explanation note -->
  <rect x="40" y="1650" width="1100" height="55" rx="6" fill="#E8F5E9" stroke="#C8E6C9"/>
  <text x="60" y="1675" class="desc-text" fill="#1B5E20">
    <tspan font-weight="bold">Keterangan Arsitektur Sistem:</tspan> Seluruh data tersimpan secara terpusat di Supabase PostgreSQL dengan pengamanan Row Level Security (RLS). Aplikasi Android Jetpack Compose memanfaatkan cache lokal terenkripsi (AtomicFile) untuk performa responsif dan validasi bentrok jadwal di sisi client/server.
  </text>
</svg>"""

with open("docs_bab3/3.3_diagram_flowchart_sistem.svg", "w") as f:
    f.write(svg_sistem)

convert_to_png("docs_bab3/3.3_diagram_flowchart_sistem.svg", "docs_bab3/3.3_diagram_flowchart_sistem.png", 150)

# -------------------------------------------------------------
# 3. TIME SCHEDULE (Gantt Chart Visual)
# -------------------------------------------------------------
svg_schedule = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1140 760" width="1140" height="760">
  <defs>
    <style>
      .title { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 20px; font-weight: bold; fill: #2C3E35; }
      .subtitle { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 13px; fill: #607268; }
      .th { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 12px; font-weight: bold; fill: #FFFFFF; }
      .th-sub { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 11px; font-weight: bold; fill: #D7E3DC; }
      .td-text { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 12px; fill: #263238; }
      .td-bold { font-weight: bold; }
      .pic-badge { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 10px; font-weight: bold; fill: #37474F; }
      .bar-label { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 10px; font-weight: bold; fill: #FFFFFF; }
      .grid-line { stroke: #ECEFF1; stroke-width: 1; }
      .row-alt { fill: #FAFAFA; }
      .row-base { fill: #FFFFFF; }
    </style>
    <filter id="shadow" x="-5%" y="-5%" width="110%" height="110%">
      <feDropShadow dx="0" dy="2" stdDeviation="2" flood-opacity="0.08"/>
    </filter>
  </defs>

  <!-- Background -->
  <rect width="1140" height="760" fill="#FBFBF9"/>

  <!-- Banner Header -->
  <rect x="25" y="20" width="1090" height="60" rx="8" fill="#E8EFEA" stroke="#C4D7CC" stroke-width="1.5"/>
  <text x="45" y="46" class="title">Tabel 3.1 &amp; Diagram Time Schedule Pelaksanaan Proyek JadwalStudio</text>
  <text x="45" y="66" class="subtitle">Metodologi SDLC Waterfall (16 Minggu / 4 Bulan: September - Desember 2026)</text>

  <!-- Table Header Base -->
  <rect x="25" y="100" width="1090" height="60" fill="#4B6355" rx="6 6 0 0"/>

  <!-- Main Table Columns -->
  <!-- Col 1: No (40px) -->
  <!-- Col 2: Tahapan Aktivitas (290px) -->
  <!-- Col 3: PIC (100px) -->
  <!-- Col 4: Bulan September M1-M4 (160px) -->
  <!-- Col 5: Bulan Oktober M5-M8 (160px) -->
  <!-- Col 6: Bulan November M9-M12 (160px) -->
  <!-- Col 7: Bulan Desember M13-M16 (160px) -->

  <!-- Top Header Row -->
  <text x="45" y="135" class="th" text-anchor="middle">NO</text>
  <text x="210" y="135" class="th" text-anchor="middle">TAHAPAN AKTIVITAS (WBS)</text>
  <text x="390" y="135" class="th" text-anchor="middle">PIC / TIM</text>

  <line x1="70" y1="100" x2="70" y2="160" stroke="#60786A" stroke-width="1"/>
  <line x1="345" y1="100" x2="345" y2="160" stroke="#60786A" stroke-width="1"/>
  <line x1="435" y1="100" x2="435" y2="160" stroke="#60786A" stroke-width="1"/>

  <!-- Month Headers -->
  <rect x="435" y="100" width="170" height="30" fill="#3E5448"/>
  <text x="520" y="120" class="th" text-anchor="middle">SEPTEMBER 2026</text>
  <line x1="605" y1="100" x2="605" y2="160" stroke="#60786A" stroke-width="1"/>

  <rect x="605" y="100" width="170" height="30" fill="#374B40"/>
  <text x="690" y="120" class="th" text-anchor="middle">OKTOBER 2026</text>
  <line x1="775" y1="100" x2="775" y2="160" stroke="#60786A" stroke-width="1"/>

  <rect x="775" y="100" width="170" height="30" fill="#3E5448"/>
  <text x="860" y="120" class="th" text-anchor="middle">NOVEMBER 2026</text>
  <line x1="945" y1="100" x2="945" y2="160" stroke="#60786A" stroke-width="1"/>

  <rect x="945" y="100" width="170" height="30" fill="#374B40"/>
  <text x="1030" y="120" class="th" text-anchor="middle">DESEMBER 2026</text>

  <!-- Sub Header: Week Columns (M1 - M16) -->
  <line x1="435" y1="130" x2="1115" y2="130" stroke="#60786A" stroke-width="1"/>

  <!-- Weeks loop -->
  <!-- W1: 435 to 477.5 (42.5px each) -->
"""

# add 16 week header markers
week_x = 435
w_width = 42.5
weeks_svg = ""
for i in range(1, 17):
    mid = week_x + (w_width / 2)
    weeks_svg += f'<text x="{mid}" y="150" class="th-sub" text-anchor="middle">M{i}</text>\n'
    if i < 16:
        weeks_svg += f'<line x1="{week_x + w_width}" y1="130" x2="{week_x + w_width}" y2="160" stroke="#60786A" stroke-width="1"/>\n'
    week_x += w_width

svg_schedule += weeks_svg

# Rows of Tasks
tasks = [
    ("1", "Analisis Kebutuhan & Riset Pelajar", "Cindy", 1, 3, "#5B7264"),
    ("2", "Perancangan UI/UX Figma & PRD", "Yusuf", 3, 5, "#4B6355"),
    ("3", "Pemodelan Sistem (Flowchart, DFD, Use Case)", "Bilqis, Cindy", 4, 7, "#607268"),
    ("4", "Desain Basis Data & Skema Supabase (ERD, PDM)", "Rasya", 5, 8, "#3E5448"),
    ("5", "Implementasi Frontend Android (Jetpack Compose)", "Yusuf", 7, 12, "#2E7D32"),
    ("6", "Integrasi Backend Supabase, Auth & KeyStore", "Yusuf, Rasya", 9, 13, "#1565C0"),
    ("7", "Pengujian Sistem (Blackbox & UAT User)", "Bilqis, Cindy", 13, 15, "#E65100"),
    ("8", "Perbaikan Bug, Polish UI & Auto-Update", "Yusuf", 14, 16, "#4E342E"),
    ("9", "Penyusunan Laporan Bab 1-5 & Dokumentasi", "Semua Tim", 14, 16, "#37474F")
]

row_y = 160
row_h = 55
rows_svg = ""

for idx, (num, name, pic, start_w, end_w, bar_color) in enumerate(tasks):
    bg = "#F7FAF8" if idx % 2 == 1 else "#FFFFFF"
    rows_svg += f'<!-- Row {num} -->\n'
    rows_svg += f'<rect x="25" y="{row_y}" width="1090" height="{row_h}" fill="{bg}" stroke="#E0E6E2" stroke-width="1"/>\n'
    
    # Texts
    rows_svg += f'<text x="45" y="{row_y + 32}" class="td-text td-bold" text-anchor="middle">{num}</text>\n'
    rows_svg += f'<text x="80" y="{row_y + 32}" class="td-text td-bold">{name}</text>\n'
    
    # PIC badge
    rows_svg += f'<rect x="350" y="{row_y + 16}" width="80" height="24" rx="12" fill="#EAECEE"/>\n'
    rows_svg += f'<text x="390" y="{row_y + 32}" class="pic-badge" text-anchor="middle">{pic}</text>\n'
    
    # Grid vertical lines in the Gantt area
    for w in range(16):
        gx = 435 + (w * 42.5)
        rows_svg += f'<line x1="{gx}" y1="{row_y}" x2="{gx}" y2="{row_y + row_h}" class="grid-line"/>\n'
    
    # Gantt bar
    bar_x = 435 + ((start_w - 1) * 42.5) + 3
    bar_len = ((end_w - start_w + 1) * 42.5) - 6
    rows_svg += f'<rect x="{bar_x}" y="{row_y + 15}" width="{bar_len}" height="26" rx="13" fill="{bar_color}" filter="url(#shadow)"/>\n'
    rows_svg += f'<text x="{bar_x + (bar_len / 2)}" y="{row_y + 32}" class="bar-label" text-anchor="middle">M{start_w}-M{end_w}</text>\n'
    
    row_y += row_h

svg_schedule += rows_svg

# Legend / Notes at bottom
svg_schedule += f"""
  <rect x="25" y="{row_y + 15}" width="1090" height="55" rx="6" fill="#F0F4F1" stroke="#D1DDD5"/>
  <text x="45" y="{row_y + 37}" class="td-text td-bold" fill="#2E4236">Catatan Time Schedule:</text>
  <text x="45" y="{row_y + 55}" class="desc-text">
    Proyek dikerjakan secara paralel kolaboratif selama 1 semester (16 minggu) dengan checkpoint mingguan. Bagian backend Supabase dan frontend Android diintegrasikan bertahap pada fase tengah (M7-M13).
  </text>
</svg>"""

with open("docs_bab3/3.13_time_schedule_gantt.svg", "w") as f:
    f.write(svg_schedule)

convert_to_png("docs_bab3/3.13_time_schedule_gantt.svg", "docs_bab3/3.13_time_schedule_gantt.png", 150)

print("All diagrams and PNGs generated successfully!")
