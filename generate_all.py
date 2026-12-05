import html
import os
import subprocess

os.makedirs("docs_bab3", exist_ok=True)
DOWNLOADS_DIR = "/home/yusuf/Downloads"


def render_svg(svg_path, png_path, pdf_path=None, density=150):
    res = subprocess.run(
        ["magick", "-density", str(density), svg_path, png_path],
        capture_output=True,
        text=True,
    )
    if res.returncode != 0:
        res = subprocess.run(
            ["convert", "-density", str(density), svg_path, png_path],
            capture_output=True,
            text=True,
        )
    print(f"PNG {png_path}: exit={res.returncode}")
    if res.returncode != 0:
        print(res.stderr)

    if pdf_path:
        res_pdf = subprocess.run(
            ["magick", "-density", str(density), svg_path, pdf_path],
            capture_output=True,
            text=True,
        )
        print(f"PDF {pdf_path}: exit={res_pdf.returncode}")


# ==============================================================================
# 1. FLOWCHART MANUAL (As-Is Process) — TANPA TERMINATOR MULAI & SELESAI
# ==============================================================================
def build_flowchart_manual():
    svg = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1180 1420" width="1180" height="1420">
  <defs>
    <style>
      .title { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 22px; font-weight: bold; fill: #2C3E35; }
      .subtitle { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 13px; fill: #607268; }
      .lane-title { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 14px; font-weight: bold; fill: #FFFFFF; }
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
    <filter id="shadow" x="-5%" y="-5%" width="110%" height="110%">
      <feDropShadow dx="0" dy="2" stdDeviation="3" flood-opacity="0.08"/>
    </filter>
  </defs>

  <rect width="1180" height="1280" fill="#FBFBF9"/>

  <!-- Header Banner -->
  <rect x="30" y="20" width="1120" height="65" rx="8" fill="#E8EFEA" stroke="#C4D7CC" stroke-width="1.5"/>
  <text x="50" y="49" class="title">Gambar 3.2 Flowchart Manual (Prosedur Berjalan Sebelum JadwalStudio)</text>
  <text x="50" y="70" class="subtitle">Alur Kerja Konvensional Guru, Siswa/Ketua Kelompok, dan Anggota (Tanpa Sistem Terpusat)</text>

  <!-- Swimlanes -->
  <rect x="30" y="100" width="330" height="1085" fill="#FFFFFF" stroke="#DCE4DF" stroke-width="1.5"/>
  <rect x="30" y="100" width="330" height="42" fill="#5B7264"/>
  <text x="195" y="126" class="lane-title" text-anchor="middle">GURU / PENGAJAR</text>

  <rect x="360" y="100" width="460" height="1085" fill="#FFFFFF" stroke="#DCE4DF" stroke-width="1.5"/>
  <rect x="360" y="100" width="460" height="42" fill="#4B6355"/>
  <text x="590" y="126" class="lane-title" text-anchor="middle">SISWA / KETUA KELOMPOK</text>

  <rect x="820" y="100" width="330" height="1085" fill="#FFFFFF" stroke="#DCE4DF" stroke-width="1.5"/>
  <rect x="820" y="100" width="330" height="42" fill="#5B7264"/>
  <text x="985" y="126" class="lane-title" text-anchor="middle">ANGGOTA KELOMPOK</text>

  <!-- Langkah 1 langsung aktivitas (Tanpa MULAI) -->
  <rect x="65" y="168" width="260" height="74" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.6" filter="url(#shadow)"/>
  <text x="195" y="192" class="node-text node-bold" text-anchor="middle">Menyampaikan Jadwal Pelajaran,</text>
  <text x="195" y="210" class="node-text" text-anchor="middle">Materi &amp; Tugas Kelas Baru</text>
  <text x="195" y="228" class="desc-text" text-anchor="middle">(Lisan di kelas / papan tulis / chat WA)</text>

  <!-- Guru -> Siswa -->
  <path d="M 325 205 L 455 205" class="line" marker-end="url(#arrow)"/>

  <rect x="455" y="168" width="270" height="74" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.6" filter="url(#shadow)"/>
  <text x="590" y="192" class="node-text node-bold" text-anchor="middle">Mencatat Jadwal &amp; Tugas Manual</text>
  <text x="590" y="210" class="node-text" text-anchor="middle">di Buku Tulis / Catatan HP</text>
  <text x="590" y="228" class="desc-text" text-anchor="middle">(Tanpa cek NIS/NIP &amp; tanpa sinkron otomatis)</text>

  <path d="M 590 242 L 590 282" class="line" marker-end="url(#arrow)"/>

  <!-- Decision Jenis Tugas -->
  <polygon points="590,282 705,332 590,382 475,332" fill="#FFF8E7" stroke="#E0A93B" stroke-width="1.8" filter="url(#shadow)"/>
  <text x="590" y="328" class="node-text node-bold" text-anchor="middle">Jenis Penugasan</text>
  <text x="590" y="344" class="node-text node-bold" text-anchor="middle">yang Dikerjakan?</text>

  <!-- Cabang Kiri: Tugas Kelas / Individu -->
  <path d="M 475 332 L 425 332 L 425 415" class="line" marker-end="url(#arrow)"/>
  <text x="380" y="324" class="node-text node-bold" fill="#2E7D32">Individu / Kelas</text>

  <rect x="372" y="415" width="180" height="66" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="462" y="439" class="node-text node-bold" text-anchor="middle">Kerjakan Mandiri &amp;</text>
  <text x="462" y="456" class="node-text" text-anchor="middle">Kirim File via Chat WA</text>
  <text x="462" y="472" class="desc-text" text-anchor="middle">Tanpa pengingat bertahap</text>

  <path d="M 462 481 L 462 520" class="line" marker-end="url(#arrow)"/>

  <rect x="372" y="520" width="180" height="72" rx="6" fill="#FFEBEE" stroke="#EF9A9A" stroke-width="1.5"/>
  <text x="462" y="542" class="tag-text" text-anchor="middle">! Rawan Telat &amp; Bentrok</text>
  <text x="462" y="559" class="desc-text" text-anchor="middle">Tidak ada notif tugas baru</text>
  <text x="462" y="575" class="desc-text" text-anchor="middle">&amp; jadwal sering bertabrakan</text>

  <path d="M 462 592 L 462 1110 L 495 1110" class="line" marker-end="url(#arrow)"/>

  <!-- Cabang Kanan: Tugas Kelompok -->
  <path d="M 705 332 L 735 332 L 735 415" class="line" marker-end="url(#arrow)"/>
  <text x="720" y="324" class="node-text node-bold" fill="#1565C0">Kelompok</text>

  <rect x="595" y="415" width="210" height="66" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="700" y="438" class="node-text node-bold" text-anchor="middle">Buat Grup Chat WA Baru</text>
  <text x="700" y="456" class="node-text" text-anchor="middle">&amp; Bagi Tugas via Teks</text>
  <text x="700" y="472" class="desc-text" text-anchor="middle">Belum jelas siapa ditugaskan</text>

  <!-- Ketua -> Anggota -->
  <path d="M 805 448 L 860 448 L 860 510" class="line" marker-end="url(#arrow)"/>

  <rect x="850" y="510" width="270" height="64" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="985" y="534" class="node-text node-bold" text-anchor="middle">Gabung Grup &amp; Mengerjakan</text>
  <text x="985" y="551" class="node-text" text-anchor="middle">Bagian Masing-Masing</text>
  <text x="985" y="566" class="desc-text" text-anchor="middle">Tidak ada bar progres 0–100%</text>

  <path d="M 985 574 L 985 620" class="line" marker-end="url(#arrow)"/>

  <rect x="850" y="620" width="270" height="64" rx="6" fill="#FFF9C4" stroke="#FBC02D" stroke-width="1.5"/>
  <text x="985" y="643" class="node-text node-bold" text-anchor="middle" fill="#F57F17">Saling Tanya Status di Chat:</text>
  <text x="985" y="661" class="desc-text" text-anchor="middle" fill="#5D4037">"Bagian ini sudah berapa persen?"</text>
  <text x="985" y="676" class="desc-text" text-anchor="middle" fill="#5D4037">Ketua mengingatkan manual satu-satu</text>

  <path d="M 985 684 L 985 730" class="line" marker-end="url(#arrow)"/>

  <rect x="850" y="730" width="270" height="66" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="985" y="753" class="node-text node-bold" text-anchor="middle">Kirim Dokumentasi / Berkas</text>
  <text x="985" y="771" class="node-text" text-anchor="middle">via Chat WA / Link Acak</text>
  <text x="985" y="787" class="desc-text" text-anchor="middle">File tertimbun &amp; siapa pun bisa ubah</text>

  <!-- Anggota -> Ketua Review Manual -->
  <path d="M 850 763 L 690 763 L 690 830" class="line" marker-end="url(#arrow)"/>

  <rect x="575" y="830" width="230" height="68" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="690" y="853" class="node-text node-bold" text-anchor="middle">Cek Berkas &amp; Review Manual</text>
  <text x="690" y="871" class="node-text" text-anchor="middle">Apakah Sudah Sesuai?</text>
  <text x="690" y="887" class="desc-text" text-anchor="middle">Komentar revisi tercecer di obrolan</text>

  <path d="M 690 898 L 690 932" class="line" marker-end="url(#arrow)"/>

  <polygon points="690,932 785,972 690,1012 595,972" fill="#FFF8E7" stroke="#E0A93B" stroke-width="1.8" filter="url(#shadow)"/>
  <text x="690" y="968" class="node-text node-bold" text-anchor="middle">Hasil</text>
  <text x="690" y="984" class="node-text node-bold" text-anchor="middle">Diterima?</text>

  <!-- Ditolak Manual -> Anggota revisi -->
  <path d="M 785 972 L 985 972 L 985 796" class="line-accent" marker-end="url(#arrow)"/>
  <text x="885" y="964" class="tag-text" text-anchor="middle">Tolak / Revisi via Chat</text>

  <!-- Diterima -> Kompilasi -->
  <path d="M 690 1012 L 690 1075" class="line" marker-end="url(#arrow)"/>
  <text x="702" y="1045" class="node-text node-bold" fill="#2E7D32">Diterima</text>

  <!-- Konvergensi Serahkan Tugas -->
  <rect x="495" y="1075" width="290" height="68" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.6" filter="url(#shadow)"/>
  <text x="640" y="1099" class="node-text node-bold" text-anchor="middle">Kompilasi Manual &amp; Serahkan</text>
  <text x="640" y="1117" class="node-text" text-anchor="middle">Berkas Tugas ke Guru</text>
  <text x="640" y="1133" class="desc-text" text-anchor="middle">(Rawan salah versi file &amp; pergantian ketua tak tercatat)</text>

  <!-- Siswa -> Guru -->
  <path d="M 495 1109 L 325 1109" class="line" marker-end="url(#arrow)"/>

  <!-- Langkah terakhir langsung aktivitas (Tanpa SELESAI) -->
  <rect x="65" y="1070" width="260" height="78" rx="6" fill="#E8EFEA" stroke="#5B7264" stroke-width="1.8" filter="url(#shadow)"/>
  <text x="195" y="1097" class="node-text node-bold" text-anchor="middle">Menerima Berkas dari Chat,</text>
  <text x="195" y="1115" class="node-text" text-anchor="middle">Memeriksa Kelengkapan &amp; Mencatat</text>
  <text x="195" y="1133" class="node-text" text-anchor="middle">Nilai Siswa Secara Manual</text>

  <!-- Footnote -->
  <rect x="30" y="1202" width="1120" height="54" rx="6" fill="#FFF3E0" stroke="#FFE0B2"/>
  <text x="48" y="1225" class="desc-text" fill="#E65100">
    <tspan font-weight="bold">Kelemahan Prosedur Manual:</tspan> Tidak ada pemisahan peran terstruktur (Guru vs Siswa vs Ketua/Anggota), tidak ada notif tugas baru maupun pengingat eksak,
  </text>
  <text x="48" y="1243" class="desc-text" fill="#E65100">
    jadwal bentrok tak terdeteksi, siapa yang ditugaskan tak terkunci, serta alur review/catatan revisi dari ketua maupun guru bercampur di chat.
  </text>
</svg>"""
    svg = svg.replace('viewBox="0 0 1180 1420" width="1180" height="1420"', 'viewBox="0 0 1180 1280" width="1180" height="1280"')
    svg_path = "docs_bab3/3.2_diagram_flowchart_manual.svg"
    png_path = "docs_bab3/3.2_diagram_flowchart_manual.png"
    with open(svg_path, "w", encoding="utf-8") as f:
        f.write(svg)
    render_svg(svg_path, png_path)


# ==============================================================================
# 2. FLOWCHART SISTEM (To-Be Process — JadwalStudio v1.2.8 Multi-Role)
# ==============================================================================
def build_flowchart_sistem():
    svg = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1560 2060" width="1560" height="2060">
  <defs>
    <style>
      .title { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 24px; font-weight: bold; fill: #2C3E35; }
      .subtitle { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 13px; fill: #607268; }
      .lane-title { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 14px; font-weight: bold; fill: #FFFFFF; }
      .node-text { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 12px; fill: #263238; }
      .node-bold { font-weight: bold; }
      .desc-text { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 11px; fill: #546E7A; }
      .line { stroke: #546E7A; stroke-width: 1.9; fill: none; }
      .line-accent { stroke: #2E7D32; stroke-width: 2.0; fill: none; }
      .line-warn { stroke: #C62828; stroke-width: 1.9; stroke-dasharray: 5,4; fill: none; }
      .line-blue { stroke: #1E3A8A; stroke-width: 2.0; fill: none; }
      .badge-yes { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 11px; font-weight: bold; fill: #2E7D32; }
      .badge-no { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 11px; font-weight: bold; fill: #C62828; }
      .badge-blue { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; font-size: 11px; font-weight: bold; fill: #1E3A8A; }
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
    <marker id="arr-blue" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
      <path d="M 0 1 L 10 5 L 0 9 z" fill="#1E3A8A" />
    </marker>
    <filter id="shadow" x="-5%" y="-5%" width="110%" height="110%">
      <feDropShadow dx="0" dy="2" stdDeviation="3" flood-opacity="0.08"/>
    </filter>
  </defs>

  <rect width="1560" height="2060" fill="#FBFBF9"/>

  <!-- Banner -->
  <rect x="30" y="20" width="1500" height="68" rx="8" fill="#E8EFEA" stroke="#C4D7CC" stroke-width="1.5"/>
  <text x="50" y="50" class="title">Gambar 3.3 Flowchart Sistem JadwalStudio v1.2.8 (Multi-Role: Guru, Ketua &amp; Anggota)</text>
  <text x="50" y="72" class="subtitle">Alur Sistem Terpadu: Auth NIS/NIP, Ruang Kelas Guru, Tugas &amp; Progres Bar 0–100%, Review Ketua (Pending/Accept/Deny/Batal), Notifikasi Latar Belakang &amp; Getar</text>

  <!-- 4 Swimlanes -->
  <rect x="30" y="105" width="330" height="1865" fill="#FFFFFF" stroke="#DCE4DF" stroke-width="1.5"/>
  <rect x="30" y="105" width="330" height="44" fill="#3D5A80"/>
  <text x="195" y="132" class="lane-title" text-anchor="middle">GURU (PENGAJAR)</text>

  <rect x="360" y="105" width="380" height="1865" fill="#FFFFFF" stroke="#DCE4DF" stroke-width="1.5"/>
  <rect x="360" y="105" width="380" height="44" fill="#5B7264"/>
  <text x="550" y="132" class="lane-title" text-anchor="middle">SISWA (MANDIRI / KETUA / ANGGOTA)</text>

  <rect x="740" y="105" width="440" height="1865" fill="#FFFFFF" stroke="#DCE4DF" stroke-width="1.5"/>
  <rect x="740" y="105" width="440" height="44" fill="#4B6355"/>
  <text x="960" y="132" class="lane-title" text-anchor="middle">APLIKASI ANDROID (CLIENT &amp; BACKGROUND SERVICE)</text>

  <rect x="1180" y="105" width="350" height="1865" fill="#FFFFFF" stroke="#DCE4DF" stroke-width="1.5"/>
  <rect x="1180" y="105" width="350" height="44" fill="#3D5346"/>
  <text x="1355" y="132" class="lane-title" text-anchor="middle">SUPABASE CLOUD (AUTH, RLS, RPC &amp; STORAGE)</text>

  <!-- 1. MULAI (Siswa/Guru membuka aplikasi) -->
  <rect x="460" y="170" width="180" height="44" rx="22" fill="#E0EBE4" stroke="#5B7264" stroke-width="2" filter="url(#shadow)"/>
  <text x="550" y="197" class="node-text node-bold" text-anchor="middle" fill="#2E4236">MULAI</text>
  <path d="M 550 214 L 550 245" class="line" marker-end="url(#arr)"/>

  <!-- Buka App -->
  <rect x="430" y="245" width="240" height="52" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="550" y="268" class="node-text node-bold" text-anchor="middle">Buka Aplikasi JadwalStudio</text>
  <text x="550" y="285" class="desc-text" text-anchor="middle">Guru atau Siswa masuk ke Splash</text>

  <path d="M 670 271 L 820 271" class="line" marker-end="url(#arr)"/>

  <!-- Client cek sesi & update -->
  <rect x="820" y="242" width="280" height="58" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="960" y="265" class="node-text node-bold" text-anchor="middle">Cek Sesi (KeyStore AES-256)</text>
  <text x="960" y="283" class="desc-text" text-anchor="middle">+ Cek Auto-Update (app_versions)</text>

  <path d="M 960 300 L 960 332" class="line" marker-end="url(#arr)"/>

  <!-- Decision Sesi Valid -->
  <polygon points="960,332 1065,372 960,412 855,372" fill="#FFF8E7" stroke="#E0A93B" stroke-width="1.8" filter="url(#shadow)"/>
  <text x="960" y="368" class="node-text node-bold" text-anchor="middle">Token Valid /</text>
  <text x="960" y="384" class="node-text node-bold" text-anchor="middle">Auto-Refresh OK?</text>

  <!-- Tidak -> Input NIS/NIP/Email -->
  <path d="M 855 372 L 550 372 L 550 425" class="line" marker-end="url(#arr)"/>
  <text x="690" y="364" class="badge-no">Tidak (Login / Daftar)</text>

  <rect x="420" y="425" width="260" height="62" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="550" y="448" class="node-text node-bold" text-anchor="middle">Input NIS / NIP / Email &amp; Sandi</text>
  <text x="550" y="466" class="desc-text" text-anchor="middle">Auto-deteksi Identitas Sekolah (SMKN 8)</text>
  <text x="550" y="480" class="desc-text" text-anchor="middle">menentukan Role: teacher atau student</text>

  <path d="M 680 456 L 1225 456" class="line" marker-end="url(#arr)"/>

  <rect x="1225" y="424" width="260" height="64" rx="6" fill="#EDE7F6" stroke="#7E57C2" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="1355" y="446" class="node-text node-bold" text-anchor="middle" fill="#4527A0">Supabase Auth + lookup_school_identity()</text>
  <text x="1355" y="464" class="desc-text" text-anchor="middle" fill="#512DA8">Terbitkan JWT + Refresh Token + Simpan Role</text>
  <text x="1355" y="480" class="desc-text" text-anchor="middle" fill="#512DA8">&amp; Auto-Sinkron Jadwal SMKN 8</text>

  <path d="M 1355 488 L 1355 520 L 1105 520" class="line" marker-end="url(#arr)"/>
  <path d="M 960 412 L 960 492" class="line" marker-end="url(#arr)"/>
  <text x="972" y="438" class="badge-yes">Ya</text>

  <!-- Load state & start BackgroundSyncService -->
  <rect x="815" y="492" width="290" height="68" rx="6" fill="#E8F5E9" stroke="#4CAF50" stroke-width="1.6" filter="url(#shadow)"/>
  <text x="960" y="514" class="node-text node-bold" text-anchor="middle" fill="#1B5E20">Panggil RPC get_app_state() &amp;</text>
  <text x="960" y="531" class="node-text node-bold" text-anchor="middle" fill="#1B5E20">Aktifkan BackgroundSyncService</text>
  <text x="960" y="548" class="desc-text" text-anchor="middle">Polling 3.5s/5s + Alarm Eksak + Getaran Brutal _v3</text>

  <path d="M 1105 526 L 1225 526" class="line" marker-end="url(#arr)"/>
  <rect x="1225" y="498" width="260" height="56" rx="6" fill="#EDE7F6" stroke="#7E57C2" stroke-width="1.5"/>
  <text x="1355" y="522" class="node-text node-bold" text-anchor="middle" fill="#4527A0">Query State Terfilter RLS</text>
  <text x="1355" y="539" class="desc-text" text-anchor="middle" fill="#512DA8">Jadwal, Tugas, Kelompok &amp; Kelas Guru</text>

  <path d="M 960 560 L 960 595" class="line" marker-end="url(#arr)"/>

  <!-- Decision Role -->
  <polygon points="960,595 1070,637 960,679 850,637" fill="#FFF8E7" stroke="#E0A93B" stroke-width="1.8" filter="url(#shadow)"/>
  <text x="960" y="633" class="node-text node-bold" text-anchor="middle">Cek Role Akun</text>
  <text x="960" y="649" class="node-text node-bold" text-anchor="middle">(teacher / student)?</text>

  <!-- ==================== CABANG ROLE GURU ==================== -->
  <path d="M 850 637 L 195 637 L 195 700" class="line-blue" marker-end="url(#arr-blue)"/>
  <text x="290" y="628" class="badge-blue">Role = teacher (Guru)</text>

  <rect x="60" y="700" width="270" height="72" rx="6" fill="#EBF3FF" stroke="#3D5A80" stroke-width="1.6" filter="url(#shadow)"/>
  <text x="195" y="723" class="node-text node-bold" text-anchor="middle" fill="#1E3A8A">Dashboard Guru &amp; Kelola Kelas</text>
  <text x="195" y="741" class="desc-text" text-anchor="middle">- Buat Kelas (Kode CLS... / Deep Link)</text>
  <text x="195" y="757" class="desc-text" text-anchor="middle">- Kelola Jadwal Mengajar &amp; Mapel</text>

  <path d="M 195 772 L 195 815" class="line-blue" marker-end="url(#arr-blue)"/>

  <rect x="60" y="815" width="270" height="72" rx="6" fill="#FFFFFF" stroke="#3D5A80" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="195" y="838" class="node-text node-bold" text-anchor="middle">Tambah Tugas Kelas Guru</text>
  <text x="195" y="856" class="desc-text" text-anchor="middle">Judul, Deadline, Pengingat Kustom,</text>
  <text x="195" y="872" class="desc-text" text-anchor="middle">&amp; Lampiran Materi ke classroom_files</text>

  <path d="M 330 872 L 1225 872" class="line-blue" marker-end="url(#arr-blue)"/>

  <rect x="1225" y="815" width="260" height="72" rx="6" fill="#EDE7F6" stroke="#7E57C2" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="1355" y="838" class="node-text node-bold" text-anchor="middle" fill="#4527A0">Simpan classrooms / classroom_tasks</text>
  <text x="1355" y="856" class="desc-text" text-anchor="middle" fill="#512DA8">Broadcast Sync Real-Time ke Murid</text>
  <text x="1355" y="872" class="desc-text" text-anchor="middle" fill="#512DA8">anggota kelas (classroom_members)</text>

  <!-- Supabase kirim Tugas Baru -> Client Murid Notif -->
  <path d="M 1225 872 L 960 872 L 960 920" class="line-accent" marker-end="url(#arr-green)"/>
  <rect x="815" y="920" width="290" height="62" rx="6" fill="#FFF8E1" stroke="#FFA000" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="960" y="942" class="node-text node-bold" text-anchor="middle" fill="#B45309">Deteksi Tugas Baru / Pengingat Kustom</text>
  <text x="960" y="959" class="desc-text" text-anchor="middle">Notif Heads-Up di Dalam/Luar Aplikasi + Getar Brutal</text>
  <text x="960" y="974" class="desc-text" text-anchor="middle">(Hari / Jam / Menit &amp; Tugas Kelas Baru)</text>

  <!-- Guru Cek Pengumpulan Murid -->
  <path d="M 195 887 L 195 1010" class="line-blue" marker-end="url(#arr-blue)"/>
  <rect x="60" y="1010" width="270" height="76" rx="6" fill="#EBF3FF" stroke="#3D5A80" stroke-width="1.6" filter="url(#shadow)"/>
  <text x="195" y="1034" class="node-text node-bold" text-anchor="middle" fill="#1E3A8A">Lihat &amp; Buka Pengumpulan Siswa</text>
  <text x="195" y="1052" class="desc-text" text-anchor="middle">Unduh file classroom_submissions</text>
  <text x="195" y="1068" class="desc-text" text-anchor="middle">via FileProvider (classroom_downloads/)</text>

  <!-- ==================== CABANG ROLE SISWA ==================== -->
  <path d="M 960 679 L 960 705 L 675 705" class="line-accent" marker-end="url(#arr-green)"/>
  <text x="775" y="696" class="badge-yes">Role = student (Siswa)</text>

  <rect x="415" y="675" width="260" height="64" rx="6" fill="#E8F5E9" stroke="#4CAF50" stroke-width="1.6" filter="url(#shadow)"/>
  <text x="545" y="698" class="node-text node-bold" text-anchor="middle" fill="#1B5E20">Dashboard Siswa</text>
  <text x="545" y="715" class="desc-text" text-anchor="middle">Ringkasan % Kelompok, Nama Tugas, Status,</text>
  <text x="545" y="730" class="desc-text" text-anchor="middle">Deadline Terdekat &amp; Tugas Kelas Guru</text>

  <path d="M 545 739 L 545 772" class="line" marker-end="url(#arr)"/>

  <!-- Siswa: Gabung & Kumpul Tugas Kelas / Jadwal & Tugas Individu -->
  <rect x="395" y="772" width="310" height="82" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="550" y="795" class="node-text node-bold" text-anchor="middle">Jadwal, Tugas Individu &amp; Tugas Kelas</text>
  <text x="550" y="813" class="desc-text" text-anchor="middle">- Tambah Jadwal (Validasi Anti-Bentrok)</text>
  <text x="550" y="829" class="desc-text" text-anchor="middle">- Join Kode CLS... &amp; Kumpul/Edit Tugas Kelas</text>
  <text x="550" y="845" class="desc-text" text-anchor="middle">- Atur Pengingat Kustom (Minggu/Hari/Jam/Menit)</text>

  <path d="M 550 854 L 550 1015" class="line" marker-end="url(#arr)"/>
  <!-- Siswa kumpul tugas kelas terbaca Guru -->
  <path d="M 395 813 L 350 813 L 350 1048 L 330 1048" class="line-blue" marker-end="url(#arr-blue)"/>

  <!-- ==================== MODUL KELOMPOK & REVIEW v1.2.8 ==================== -->
  <rect x="390" y="1015" width="320" height="84" rx="6" fill="#FFFFFF" stroke="#2E4841" stroke-width="1.7" filter="url(#shadow)"/>
  <text x="550" y="1039" class="node-text node-bold" text-anchor="middle" fill="#2E4841">Kolaborasi Kelompok (Owner &amp; Member)</text>
  <text x="550" y="1057" class="desc-text" text-anchor="middle">- Buat Grup / Gabung Link &amp; Transfer Owner (RPC)</text>
  <text x="550" y="1073" class="desc-text" text-anchor="middle">- Ketua Wajib Pilih Anggota Assignee Saat Buat Tugas</text>
  <text x="550" y="1089" class="desc-text" text-anchor="middle">- Anggota/Ketua Non-Assignee Hanya View Saja</text>

  <path d="M 550 1099 L 550 1135" class="line" marker-end="url(#arr)"/>

  <!-- Assignee geser slider & upload doc -->
  <rect x="390" y="1135" width="320" height="86" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="550" y="1158" class="node-text node-bold" text-anchor="middle">Assignee Geser Progres Bar &amp; Dokumentasi</text>
  <text x="550" y="1176" class="desc-text" text-anchor="middle">0%: Belum dikerjakan | 1–99%: In Progress | 100%: Selesai</text>
  <text x="550" y="1192" class="desc-text" text-anchor="middle">+ Upload Dokumentasi (PDF/JPG/DOCX) + Track History</text>
  <text x="550" y="1208" class="desc-text" text-anchor="middle">Ketua dapat kirim Peringatan (Warn) -&gt; Notif Anggota</text>

  <path d="M 710 1178 L 820 1178" class="line" marker-end="url(#arr)"/>

  <!-- Cek Simpan di 100%? -->
  <polygon points="960,1135 1070,1178 960,1221 850,1178" fill="#FFF8E7" stroke="#E0A93B" stroke-width="1.8" filter="url(#shadow)"/>
  <text x="960" y="1174" class="node-text node-bold" text-anchor="middle">Simpan Perubahan</text>
  <text x="960" y="1190" class="node-text node-bold" text-anchor="middle">di Progres 100%?</text>

  <!-- < 100% -->
  <path d="M 960 1135 L 960 1070 L 1225 1070" class="line" marker-end="url(#arr)"/>
  <text x="1030" y="1062" class="desc-text" font-weight="bold">Belum (0–99%)</text>

  <!-- 100% -> Pending & Notif Ketua -->
  <path d="M 1070 1178 L 1225 1178" class="line-accent" marker-end="url(#arr-green)"/>
  <text x="1092" y="1169" class="badge-yes">Ya (100%)</text>

  <rect x="1225" y="1040" width="260" height="62" rx="6" fill="#EDE7F6" stroke="#7E57C2" stroke-width="1.5"/>
  <text x="1355" y="1064" class="node-text node-bold" text-anchor="middle" fill="#4527A0">Update tasks &amp; task_warnings</text>
  <text x="1355" y="1082" class="desc-text" text-anchor="middle" fill="#512DA8">Simpan % ke DB + Push Lampiran ke Storage</text>

  <rect x="1225" y="1142" width="260" height="72" rx="6" fill="#FFF8E1" stroke="#FFA000" stroke-width="1.6" filter="url(#shadow)"/>
  <text x="1355" y="1165" class="node-text node-bold" text-anchor="middle" fill="#B45309">Status = Pending + Notif Ketua</text>
  <text x="1355" y="1183" class="desc-text" text-anchor="middle">Set approval_status='pending', submitted_by</text>
  <text x="1355" y="1199" class="desc-text" text-anchor="middle">&amp; kirim notif getar ke HP Ketua</text>

  <!-- Review Ketua Flow -->
  <path d="M 1355 1214 L 1355 1280 L 710 1280" class="line" marker-end="url(#arr)"/>

  <rect x="390" y="1250" width="320" height="76" rx="6" fill="#FFFFFF" stroke="#2E4841" stroke-width="1.6" filter="url(#shadow)"/>
  <text x="550" y="1273" class="node-text node-bold" text-anchor="middle">Ketua Review Tugas (Pending) &amp; Note Ketua</text>
  <text x="550" y="1291" class="desc-text" text-anchor="middle">Hanya Ketua yang dapat edit "Note Ketua"</text>
  <text x="550" y="1307" class="desc-text" text-anchor="middle">(Anggota hanya lihat) &amp; pilih Accept atau Deny</text>

  <path d="M 710 1288 L 850 1335" class="line" marker-end="url(#arr)"/>

  <polygon points="960,1295 1070,1338 960,1381 850,1338" fill="#FFF8E7" stroke="#E0A93B" stroke-width="1.8" filter="url(#shadow)"/>
  <text x="960" y="1334" class="node-text node-bold" text-anchor="middle">Keputusan</text>
  <text x="960" y="1350" class="node-text node-bold" text-anchor="middle">Ketua?</text>

  <!-- ACCEPT -->
  <path d="M 1070 1338 L 1225 1338" class="line-accent" marker-end="url(#arr-green)"/>
  <text x="1105" y="1329" class="badge-yes">Accept</text>

  <rect x="1225" y="1300" width="260" height="80" rx="6" fill="#E8F5E9" stroke="#2E7D32" stroke-width="1.6" filter="url(#shadow)"/>
  <text x="1355" y="1322" class="node-text node-bold" text-anchor="middle" fill="#1B5E20">Status = Diterima (Approved)</text>
  <text x="1355" y="1340" class="desc-text" text-anchor="middle">RPC review_group_task('accept')</text>
  <text x="1355" y="1356" class="desc-text" text-anchor="middle">Kunci progres + Notif Anggota Disetujui</text>
  <text x="1355" y="1371" class="desc-text" text-anchor="middle">(Tombol Batal -&gt; kembali ke Pending)</text>

  <!-- DENY -->
  <path d="M 960 1381 L 960 1455 L 1225 1455" class="line-warn" marker-end="url(#arr-red)"/>
  <text x="1030" y="1446" class="badge-no">Deny (Tolak + Note Ketua)</text>

  <rect x="1225" y="1416" width="260" height="78" rx="6" fill="#FFEBEE" stroke="#C62828" stroke-width="1.6" filter="url(#shadow)"/>
  <text x="1355" y="1439" class="node-text node-bold" text-anchor="middle" fill="#B91C1C">Status = Ditolak, Progres Turun 0%</text>
  <text x="1355" y="1457" class="desc-text" text-anchor="middle">RPC review_group_task('deny', note)</text>
  <text x="1355" y="1473" class="desc-text" text-anchor="middle">Simpan Note Ketua + Notif Perbaikan</text>
  <text x="1355" y="1487" class="desc-text" text-anchor="middle">ke Anggota agar dikerjakan ulang</text>

  <!-- Loop back after Deny to Anggota -->
  <path d="M 1225 1470 L 375 1470 L 375 1178 L 390 1178" class="line-warn" marker-end="url(#arr-red)"/>

  <!-- ==================== LOG RAPAT & KALENDER ==================== -->
  <path d="M 550 1326 L 550 1560" class="line" marker-end="url(#arr)"/>
  <rect x="390" y="1560" width="320" height="66" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="550" y="1583" class="node-text node-bold" text-anchor="middle">Log Rapat Kelompok &amp; Kalender Event</text>
  <text x="550" y="1601" class="desc-text" text-anchor="middle">Notulen rapat + Auto-Event next_meeting_date</text>
  <text x="550" y="1617" class="desc-text" text-anchor="middle">tersinkron ke tabel group_logs</text>

  <path d="M 710 1593 L 1225 1593" class="line" marker-end="url(#arr)"/>
  <rect x="1225" y="1562" width="260" height="62" rx="6" fill="#EDE7F6" stroke="#7E57C2" stroke-width="1.5"/>
  <text x="1355" y="1587" class="node-text node-bold" text-anchor="middle" fill="#4527A0">Simpan group_logs &amp; Sinkron Kalender</text>
  <text x="1355" y="1606" class="desc-text" text-anchor="middle" fill="#512DA8">Kontribusi &amp; progres langsung diperbarui</text>

  <!-- ==================== LOGOUT & SELESAI ==================== -->
  <path d="M 550 1626 L 550 1690" class="line" marker-end="url(#arr)"/>
  <path d="M 195 1086 L 195 1720 L 420 1720" class="line" marker-end="url(#arr)"/>

  <rect x="420" y="1690" width="260" height="60" rx="6" fill="#FFFFFF" stroke="#5B7264" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="550" y="1713" class="node-text node-bold" text-anchor="middle">Keluar Akun (Logout)</text>
  <text x="550" y="1731" class="desc-text" text-anchor="middle">Guru / Siswa menekan tombol keluar</text>

  <path d="M 680 1720 L 825 1720" class="line" marker-end="url(#arr)"/>
  <rect x="825" y="1688" width="270" height="64" rx="6" fill="#FFFFFF" stroke="#4B6355" stroke-width="1.5" filter="url(#shadow)"/>
  <text x="960" y="1711" class="node-text node-bold" text-anchor="middle">Hapus Sesi KeyStore &amp; Cache Lokal</text>
  <text x="960" y="1729" class="desc-text" text-anchor="middle">Hentikan BackgroundSyncService + Batalkan</text>
  <text x="960" y="1744" class="desc-text" text-anchor="middle">Alarm Latar Belakang &amp; Revoke Session</text>

  <path d="M 960 1752 L 960 1800" class="line" marker-end="url(#arr)"/>
  <rect x="870" y="1800" width="180" height="46" rx="23" fill="#E0EBE4" stroke="#5B7264" stroke-width="2" filter="url(#shadow)"/>
  <text x="960" y="1828" class="node-text node-bold" text-anchor="middle" fill="#2E4236">SELESAI</text>

  <!-- Footer -->
  <rect x="30" y="1988" width="1500" height="54" rx="6" fill="#E8F5E9" stroke="#C8E6C9"/>
  <text x="50" y="2011" class="desc-text" fill="#1B5E20">
    <tspan font-weight="bold">Arsitektur Sistem v1.2.8:</tspan> Autentikasi multi-role (teacher &amp; student) tervalidasi school_directory (NIS/NIP), eksekusi transaksi sensitif via RPC SECURITY DEFINER
  </text>
  <text x="50" y="2029" class="desc-text" fill="#1B5E20">
    (transfer_group_ownership, review_group_task, join_classroom_by_code), penyimpanan file aman lewat FileProvider, serta BackgroundSyncService + Getar Brutal di luar aplikasi.
  </text>
</svg>"""
    svg_path = "docs_bab3/3.3_diagram_flowchart_sistem.svg"
    png_path = "docs_bab3/3.3_diagram_flowchart_sistem.png"
    with open(svg_path, "w", encoding="utf-8") as f:
        f.write(svg)
    render_svg(svg_path, png_path)


# ==============================================================================
# 3. CONCEPTUAL DATA MODEL (CDM v1.2.8 — Multi-Role + Classroom + Review Ketua)
# ==============================================================================
def build_cdm_v128():
    W, H = 3100, 2320
    BG = "#F9F8F5"
    BORDER_COLOR = "#D1DCD6"
    TEXT_MAIN = "#1C1B18"
    TEXT_MUTED = "#5C6460"
    LINE_COLOR = "#3B5A50"

    entities = {
        "USERS": {
            "x": 95, "y": 150, "w": 465,
            "title": "USERS / PROFILES (Multi-Role) ★",
            "header_color": "#2E4841",
            "fields": [
                ("PK", "id", "UUID", "ID unik pengguna (Auth UID)"),
                ("", "name", "TEXT", "Nama lengkap siswa / guru"),
                ("UQ", "email", "TEXT", "Email login unik"),
                ("ATTR", "role", "ENUM", "'student' | 'teacher' (auto NIS/NIP) ★"),
                ("UQ", "identity_number", "TEXT", "NIS siswa atau NIP guru SMKN 8 ★"),
                ("", "class_name", "TEXT", "Kelas / mapel pengampu ★"),
                ("", "photo_url", "TEXT", "Foto profil pengguna"),
            ],
        },
        "SCHOOL_DIRECTORY": {
            "x": 95, "y": 540, "w": 465,
            "title": "SCHOOL_DIRECTORY (Direktori Sekolah) ★",
            "header_color": "#1E3A8A",
            "fields": [
                ("PK", "id", "UUID", "Primary key direktori"),
                ("UQ", "identity_number", "TEXT", "Nomor bersih NIS / NIP"),
                ("", "raw_identity", "TEXT", "Format asli NIP/NIS sekolah"),
                ("", "role", "ENUM", "'student' | 'teacher'"),
                ("", "full_name", "TEXT", "Nama resmi sekolah"),
                ("", "class_or_subject", "TEXT", "Kelas siswa / mapel guru"),
            ],
        },
        "SUBJECTS": {
            "x": 95, "y": 900, "w": 465,
            "title": "SUBJECTS (Mata Pelajaran)",
            "header_color": "#3B5A50",
            "fields": [
                ("PK", "id", "UUID", "Primary key mapel"),
                ("FK", "user_id", "UUID", "Pemilik mapel (-> USERS)"),
                ("", "name", "TEXT", "Nama mata pelajaran"),
                ("", "created_at", "TIMESTAMPTZ", "Waktu dibuat"),
            ],
        },
        "SCHEDULES": {
            "x": 95, "y": 1190, "w": 465,
            "title": "SCHEDULES (Jadwal Mingguan)",
            "header_color": "#3B5A50",
            "fields": [
                ("PK", "id", "UUID", "Primary key jadwal"),
                ("FK", "user_id", "UUID", "Pemilik jadwal (-> USERS)"),
                ("FK", "subject_id", "UUID", "Mapel terkait (-> SUBJECTS)"),
                ("", "day", "TEXT", "Senin..Minggu"),
                ("", "start_time", "TEXT", "Jam mulai (validasi anti-bentrok)"),
                ("", "end_time", "TEXT", "Jam selesai"),
                ("", "room", "TEXT", "Ruang kelas / lab"),
                ("", "teacher", "TEXT", "Nama guru / kelas diajar"),
                ("", "note", "TEXT", "Catatan jadwal"),
            ],
        },
        "CLASSROOMS": {
            "x": 760, "y": 150, "w": 520,
            "title": "CLASSROOMS (Kelas Guru) ★",
            "header_color": "#3D5A80",
            "fields": [
                ("PK", "id", "UUID", "Primary key kelas guru"),
                ("FK", "teacher_id", "UUID", "Guru pembuat kelas (-> USERS)"),
                ("", "name", "TEXT", "Nama kelas (misal XI PPLG 1)"),
                ("", "subject_name", "TEXT", "Mata pelajaran kelas"),
                ("", "description", "TEXT", "Deskripsi kelas"),
                ("UQ", "invite_code", "TEXT", "Kode undangan CLSxxxxxx"),
            ],
        },
        "CLASSROOM_MEMBERS": {
            "x": 1440, "y": 150, "w": 480,
            "title": "CLASSROOM_MEMBERS (Siswa Kelas) ★",
            "header_color": "#3D5A80",
            "fields": [
                ("FK", "classroom_id", "UUID", "Kelas (-> CLASSROOMS)"),
                ("FK", "student_id", "UUID", "Siswa anggota (-> USERS)"),
                ("ATTR", "joined_at", "TIMESTAMPTZ", "Waktu bergabung kelas"),
                ("UQ", "(classroom_id, student_id)", "COMPOSITE", "1 siswa per kelas"),
            ],
        },
        "CLASSROOM_TASKS": {
            "x": 760, "y": 490, "w": 520,
            "title": "CLASSROOM_TASKS (Tugas Kelas Guru) ★",
            "header_color": "#3D5A80",
            "fields": [
                ("PK", "id", "UUID", "Primary key tugas kelas"),
                ("FK", "classroom_id", "UUID", "Kelas induk (-> CLASSROOMS)"),
                ("FK", "created_by", "UUID", "Guru pembuat (-> USERS)"),
                ("", "title", "TEXT", "Judul tugas kelas"),
                ("", "deadline", "TEXT", "Deadline tanggal & jam"),
                ("", "reminder_offsets", "TEXT", "Pengingat kustom (menit)"),
                ("", "attachments", "JSONB", "Daftar lampiran materi guru"),
            ],
        },
        "CLASSROOM_SUBMISSIONS": {
            "x": 1440, "y": 460, "w": 520,
            "title": "CLASSROOM_SUBMISSIONS (Pengumpulan Murid) ★",
            "header_color": "#3D5A80",
            "fields": [
                ("PK", "id", "UUID", "Primary key pengumpulan"),
                ("FK", "classroom_task_id", "UUID", "Tugas kelas (-> CLASSROOM_TASKS)"),
                ("FK", "student_id", "UUID", "Murid pengumpul (-> USERS)"),
                ("", "submission_name", "TEXT", "Judul / nama kiriman"),
                ("", "notes", "TEXT", "Catatan pengerjaan siswa"),
                ("", "file_name", "TEXT", "Nama file di classroom_files"),
                ("", "file_url", "TEXT", "URL unduhan dokumen siswa"),
                ("", "edit_count", "INT", "Jumlah revisi kiriman"),
            ],
        },
        "GROUPS": {
            "x": 2520, "y": 150, "w": 500,
            "title": "GROUPS (Kelompok Belajar)",
            "header_color": "#2E4841",
            "fields": [
                ("PK", "id", "UUID", "Primary key kelompok"),
                ("FK", "owner_id", "UUID", "Ketua aktif (-> USERS)"),
                ("", "name", "TEXT", "Nama kelompok belajar"),
                ("", "description", "TEXT", "Deskripsi / topik projek"),
                ("UQ", "invite_code", "TEXT", "Kode / link jadwalstudio://join/..."),
                ("", "created_at", "TIMESTAMPTZ", "Waktu dibentuk"),
            ],
        },
        "GROUP_MEMBERS": {
            "x": 2000, "y": 150, "w": 390,
            "title": "GROUP_MEMBERS (Peran Tim)",
            "header_color": "#1E3A8A",
            "fields": [
                ("FK", "group_id", "UUID", "Kelompok (-> GROUPS)"),
                ("FK", "user_id", "UUID", "Pengguna (-> USERS)"),
                ("ATTR", "role", "ENUM", "'owner' | 'member' (transfer RPC)"),
                ("ATTR", "joined_at", "TIMESTAMPTZ", "Waktu bergabung"),
            ],
        },
        "TASKS": {
            "x": 760, "y": 980, "w": 640,
            "title": "TASKS (Tugas Individu & Kelompok + Review) ★",
            "header_color": "#2E4841",
            "fields": [
                ("PK", "id", "UUID", "Primary key tugas"),
                ("FK", "subject_id", "UUID", "Mapel tugas (-> SUBJECTS)"),
                ("FK", "group_id", "UUID (NULL)", "Terisi jika tugas kelompok (-> GROUPS)"),
                ("FK", "created_by", "UUID", "Pembuat awal (-> USERS)"),
                ("FK", "submitted_by", "UUID (NULL)", "Assignee penyelesai 100% ★"),
                ("", "title", "TEXT", "Judul tugas"),
                ("", "deadline", "TEXT", "Deadline tanggal & jam"),
                ("", "progress", "INT (0..100)", "Slider: 0% Belum | 1–99% In Progress | 100% Selesai ★"),
                ("", "status", "TEXT", "'To Do' | 'In Progress' | 'Done'"),
                ("ATTR", "approval_status", "ENUM", "'none' | 'pending' | 'approved' | 'rejected' ★"),
                ("", "leader_note", "TEXT", "Note Ketua (edit Ketua, view Anggota) ★"),
                ("", "reminder_offsets", "TEXT", "Offset pengingat (minggu/hari/jam/menit)"),
                ("", "submitted_at / reviewed_at", "TIMESTAMPTZ", "Timestamp submit 100% & Accept/Deny ★"),
            ],
        },
        "TASK_MEMBERS": {
            "x": 1540, "y": 980, "w": 460,
            "title": "TASK_MEMBERS (Hak Edit Progres & Docs) ★",
            "header_color": "#1E3A8A",
            "fields": [
                ("FK", "task_id", "UUID", "Tugas kelompok (-> TASKS)"),
                ("FK", "user_id", "UUID", "Anggota/Ketua ditugaskan (-> USERS)"),
                ("UQ", "(task_id, user_id)", "COMPOSITE", "Hanya assignee bisa geser % & upload"),
            ],
        },
        "TASK_WARNINGS": {
            "x": 1540, "y": 1240, "w": 460,
            "title": "TASK_WARNINGS (Warn Ketua ke Anggota) ★",
            "header_color": "#B91C1C",
            "fields": [
                ("PK", "id", "UUID", "Primary key peringatan"),
                ("FK", "task_id", "UUID", "Tugas terkait (-> TASKS)"),
                ("FK", "group_id", "UUID", "Kelompok terkait (-> GROUPS)"),
                ("FK", "sender_id", "UUID", "Ketua pengirim warn (-> USERS)"),
                ("FK", "target_user_id", "UUID", "Anggota penerima warn (-> USERS)"),
                ("", "message", "TEXT", "Isi pesan peringatan"),
                ("", "read_at", "TIMESTAMPTZ", "Waktu dibaca anggota"),
            ],
        },
        "ATTACHMENTS": {
            "x": 760, "y": 1620, "w": 520,
            "title": "ATTACHMENTS (Dokumentasi Tugas)",
            "header_color": "#3B5A50",
            "fields": [
                ("PK", "id", "UUID", "Primary key lampiran"),
                ("FK", "task_id", "UUID", "Tugas terkait (-> TASKS)"),
                ("FK", "uploaded_by", "UUID", "Pengunggah (assignee) (-> USERS)"),
                ("", "name", "TEXT", "Nama berkas (PDF/JPG/PNG/DOCX)"),
                ("", "mime", "TEXT", "Tipe MIME berkas"),
                ("", "size", "INT", "Ukuran file (maks 10MB)"),
                ("", "storage_path", "TEXT", "Path pada Supabase bucket attachments"),
            ],
        },
        "GROUP_LOGS": {
            "x": 2480, "y": 980, "w": 520,
            "title": "GROUP_LOGS (Notulensi Rapat Kelompok)",
            "header_color": "#3B5A50",
            "fields": [
                ("PK", "id", "UUID", "Primary key notulensi"),
                ("FK", "group_id", "UUID", "Kelompok (-> GROUPS)"),
                ("FK", "created_by", "UUID", "Pembuat log (-> USERS)"),
                ("", "date", "TEXT", "Tanggal rapat"),
                ("", "attendees", "TEXT", "Daftar anggota hadir"),
                ("", "decisions", "TEXT", "Keputusan pertemuan"),
                ("", "action_items", "TEXT", "Tindak lanjut tim"),
                ("", "next_meeting_date", "TEXT", "Jadwal rapat berikut (auto event)"),
            ],
        },
        "SYSTEM_TEMPLATES_RELEASES": {
            "x": 2480, "y": 1460, "w": 520,
            "title": "TEMPLATES & APP_VERSIONS ★",
            "header_color": "#475569",
            "fields": [
                ("PK", "school_schedule_templates", "ENTITY", "Master jadwal SMKN 8 (target_type, key, day)"),
                ("PK", "app_versions", "ENTITY", "Metadata OTA update (version_code, apk_url)"),
                ("", "is_mandatory", "BOOLEAN", "Paksa update versi terbaru di klien"),
            ],
        },
    }

    connectors = [
        # Users relationships
        {"from": (325, 422), "to": (325, 540), "card_from": "1", "card_to": "0..1", "label": "cocok NIS/NIP", "color": "#1E3A8A"},
        {"from": (325, 780), "to": (325, 900), "card_from": "0..N", "card_to": "1", "label": "auto mapel"},
        {"from": (325, 1080), "to": (325, 1190), "card_from": "1", "card_to": "0..N", "label": "dijadwalkan"},
        {"from": (180, 422), "to": (180, 1190), "card_from": "1", "card_to": "0..N", "label": "milik user", "bend": [(48, 422), (48, 1190)]},
        {"from": (560, 220), "to": (760, 220), "card_from": "1", "card_to": "0..N", "label": "guru buat kelas", "color": "#3D5A80"},
        {"from": (560, 340), "to": (760, 1080), "card_from": "1", "card_to": "0..N", "label": "buat / submit tugas", "bend": [(650, 340), (650, 1080)]},
        # Classrooms
        {"from": (1280, 230), "to": (1440, 230), "card_from": "1", "card_to": "0..N", "label": "beranggotakan siswa", "color": "#3D5A80"},
        {"from": (1020, 390), "to": (1020, 490), "card_from": "1", "card_to": "0..N", "label": "memuat tugas kelas", "color": "#3D5A80"},
        {"from": (1280, 620), "to": (1440, 620), "card_from": "1", "card_to": "0..N", "label": "dikumpulkan siswa", "color": "#3D5A80"},
        # Groups
        {"from": (2520, 240), "to": (2390, 240), "card_from": "1", "card_to": "1..N", "label": "punya anggota", "color": "#1E3A8A"},
        {"from": (560, 175), "to": (2195, 150), "card_from": "1", "card_to": "0..N", "label": "gabung anggota (user_id)", "color": "#1E3A8A", "bend": [(640, 130), (2195, 130)]},
        {"from": (560, 155), "to": (2770, 150), "card_from": "1", "card_to": "0..N", "label": "owner kelompok (transfer RPC)", "color": "#D97706", "bend": [(640, 102), (2770, 102)]},
        {"from": (2770, 390), "to": (2740, 980), "card_from": "1", "card_to": "0..N", "label": "catat log rapat"},
        {"from": (2520, 320), "to": (1400, 1120), "card_from": "0..1", "card_to": "0..N", "label": "memuat tugas kelompok", "bend": [(2220, 320), (2220, 1120)]},
        # Tasks <-> Subject, TaskMembers, Warnings, Attachments
        {"from": (560, 990), "to": (760, 1030), "card_from": "1", "card_to": "0..N", "label": "kelompok mapel"},
        {"from": (1400, 1050), "to": (1540, 1050), "card_from": "1", "card_to": "1..N", "label": "wajib ditugaskan ★", "color": "#1E3A8A", "highlight": True},
        {"from": (1400, 1340), "to": (1540, 1340), "card_from": "1", "card_to": "0..N", "label": "menerima warn ★", "color": "#B91C1C"},
        {"from": (1020, 1444), "to": (1020, 1620), "card_from": "1", "card_to": "0..N", "label": "dokumentasi bukti"},
    ]

    svg = []
    svg.append(f'<svg width="{W}" height="{H}" viewBox="0 0 {W} {H}" xmlns="http://www.w3.org/2000/svg" font-family="Plus Jakarta Sans, Segoe UI, sans-serif">')
    svg.append('''
    <defs>
      <filter id="shadow" x="-5%" y="-5%" width="110%" height="110%">
        <feDropShadow dx="0" dy="4" stdDeviation="8" flood-color="#000000" flood-opacity="0.07" />
      </filter>
      <marker id="arrow" viewBox="0 0 10 10" refX="7" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
        <path d="M 0 1 L 10 5 L 0 9 z" fill="#3B5A50"/>
      </marker>
      <marker id="arrow-blue" viewBox="0 0 10 10" refX="7" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
        <path d="M 0 1 L 10 5 L 0 9 z" fill="#1E3A8A"/>
      </marker>
    </defs>
    ''')
    svg.append(f'<rect width="{W}" height="{H}" fill="{BG}"/>')
    svg.append('''
    <g transform="translate(70, 30)">
      <text x="0" y="34" font-size="34" font-weight="700" fill="#1C1B18">JadwalStudio — Conceptual Data Model (CDM v1.2.8)</text>
      <text x="0" y="64" font-size="16" font-weight="500" fill="#5C6460">Pemodelan Konseptual Lengkap: Multi-Role (Guru &amp; Siswa), Kelas Guru, Tugas Kelompok + Progres Review (Pending/Accept/Deny/Batal), Note Ketua &amp; Warn</text>
      <rect x="2420" y="8" width="540" height="40" rx="8" fill="#DEF7EC" stroke="#31C48D"/>
      <text x="2690" y="34" font-size="14" font-weight="700" fill="#03543F" text-anchor="middle">SYNC LIVE SKEMA SUPABASE POSTGRESQL (v1.2.8)</text>
    </g>
    ''')

    for c in connectors:
        p1, p2 = c["from"], c["to"]
        col = c.get("color", LINE_COLOR)
        marker = "url(#arrow-blue)" if col == "#1E3A8A" else "url(#arrow)"
        stroke_w = "3.4" if c.get("highlight") else "2.2"
        if "bend" in c:
            bends = c["bend"]
            d = f"M {p1[0]} {p1[1]} " + " ".join(f"L {bx} {by}" for bx, by in bends) + f" L {p2[0]} {p2[1]}"
            mid_x = (bends[0][0] + bends[-1][0]) / 2
            mid_y = (bends[0][1] + bends[-1][1]) / 2
        else:
            d = f"M {p1[0]} {p1[1]} L {p2[0]} {p2[1]}"
            mid_x = (p1[0] + p2[0]) / 2
            mid_y = (p1[1] + p2[1]) / 2

        svg.append(f'<path d="{d}" stroke="{col}" stroke-width="{stroke_w}" fill="none" marker-end="{marker}"/>')
        lbl = html.escape(c["label"])
        pill_w = len(c["label"]) * 7.6 + 18
        svg.append(f'''
        <g transform="translate({mid_x - pill_w / 2}, {mid_y - 12})">
          <rect width="{pill_w}" height="24" rx="4" fill="#FFFFFF" stroke="{col}" stroke-width="1.2" opacity="0.96"/>
          <text x="{pill_w / 2}" y="16" font-size="11.5" font-weight="600" fill="{col}" text-anchor="middle">{lbl}</text>
        </g>''')
        svg.append(f'<text x="{p1[0] + 8}" y="{p1[1] - 8}" font-size="12" font-weight="700" fill="{col}">{html.escape(c["card_from"])}</text>')
        svg.append(f'<text x="{p2[0] - 26}" y="{p2[1] - 8}" font-size="12" font-weight="700" fill="{col}">{html.escape(c["card_to"])}</text>')

    row_h, hdr_h = 32, 48
    for ent in entities.values():
        x, y, w = ent["x"], ent["y"], ent["w"]
        fields = ent["fields"]
        total_h = hdr_h + len(fields) * row_h + 12
        svg.append(f'<g transform="translate({x}, {y})" filter="url(#shadow)">')
        svg.append(f'<rect width="{w}" height="{total_h}" rx="10" fill="#FFFFFF" stroke="{BORDER_COLOR}" stroke-width="2"/>')
        hcol = ent["header_color"]
        svg.append(f'<path d="M 0 10 Q 0 0 10 0 L {w - 10} 0 Q {w} 0 {w} 10 L {w} {hdr_h} L 0 {hdr_h} Z" fill="{hcol}"/>')
        svg.append(f'<text x="16" y="31" font-size="15.5" font-weight="700" fill="#FFFFFF">{html.escape(ent["title"])}</text>')
        for idx, (f_type, f_name, f_datatype, _) in enumerate(fields):
            ry = hdr_h + idx * row_h
            bg_strip = "#FBFBF9" if idx % 2 == 1 else "#FFFFFF"
            svg.append(f'<rect x="1" y="{ry}" width="{w - 2}" height="{row_h}" fill="{bg_strip}"/>')
            badge_color, badge_fg = "#E5E7EB", "#374151"
            if f_type == "PK":
                badge_color, badge_fg = "#FEF3C7", "#92400E"
            elif "FK" in f_type:
                badge_color, badge_fg = "#DBEAFE", "#1E40AF"
            elif f_type == "UQ":
                badge_color, badge_fg = "#F3E8FF", "#6B21A8"
            elif f_type == "ATTR":
                badge_color, badge_fg = "#D1FAE5", "#065F46"
            if f_type:
                svg.append(f'<rect x="12" y="{ry + 6}" width="44" height="19" rx="4" fill="{badge_color}"/>')
                svg.append(f'<text x="34" y="{ry + 20}" font-size="10" font-weight="800" fill="{badge_fg}" text-anchor="middle">{html.escape(f_type)}</text>')
            weight = "700" if f_type == "PK" else "600"
            svg.append(f'<text x="64" y="{ry + 21}" font-size="13" font-weight="{weight}" fill="{TEXT_MAIN}">{html.escape(f_name)}</text>')
            svg.append(f'<text x="{w - 14}" y="{ry + 21}" font-size="11.5" font-weight="500" fill="{TEXT_MUTED}" text-anchor="end">{html.escape(f_datatype)}</text>')
        svg.append('</g>')

    # Legend Box at Bottom
    svg.append('''
    <g transform="translate(70, 1980)" filter="url(#shadow)">
      <rect width="2930" height="270" rx="12" fill="#FFFFFF" stroke="#3B5A50" stroke-width="2"/>
      <path d="M 0 12 Q 0 0 12 0 L 2918 0 Q 2930 0 2930 12 L 2930 42 L 0 42 Z" fill="#2E4841"/>
      <text x="22" y="28" font-size="16" font-weight="700" fill="#FFFFFF">PEMBARUAN ARSITEKTUR CDM v1.2.8 (MULTI-ROLE GURU &amp; SISWA, CLASSROOM, PROGRESS APPROVAL &amp; LEADER NOTE)</text>

      <g transform="translate(24, 62)">
        <text x="0" y="20" font-size="14" font-weight="700" fill="#1E3A8A">1. Multi-Role Guru &amp; Siswa + School Directory</text>
        <text x="0" y="42" font-size="12.5" fill="#374151">• USERS menyimpan role ('student'|'teacher'), identity_number (NIS/NIP), dan class_name.</text>
        <text x="0" y="62" font-size="12.5" fill="#374151">• SCHOOL_DIRECTORY otomatis mendeteksi role &amp; mengisi templat jadwal SMKN 8 (SCHOOL_SCHEDULE_TEMPLATES).</text>
      </g>

      <g transform="translate(760, 62)">
        <text x="0" y="20" font-size="14" font-weight="700" fill="#3D5A80">2. Modul Ruang Kelas Guru (Classroom)</text>
        <text x="0" y="42" font-size="12.5" fill="#374151">• CLASSROOMS (kode CLS...) menampung CLASSROOM_MEMBERS, CLASSROOM_TASKS, dan CLASSROOM_SUBMISSIONS.</text>
        <text x="0" y="62" font-size="12.5" fill="#374151">• Siswa mendapat notifikasi latar belakang saat guru merilis tugas baru; guru dapat membuka berkas pengumpulan siswa.</text>
      </g>

      <g transform="translate(1520, 62)">
        <text x="0" y="20" font-size="14" font-weight="700" fill="#2E4841">3. Progres Slider, Assignee Lock &amp; Review Ketua</text>
        <text x="0" y="42" font-size="12.5" fill="#374151">• TASK_MEMBERS menentukan hak geser progres 0–100% &amp; upload dokumentasi (ketua hanya jika ikut ditugaskan).</text>
        <text x="0" y="62" font-size="12.5" fill="#374151">• Simpan 100% -&gt; approval_status='pending' + notif Ketua; Accept -&gt; 'approved' (Batal ke Pending); Deny -&gt; 0% ('rejected').</text>
        <text x="0" y="82" font-size="12.5" fill="#374151">• Kolom leader_note ("Note Ketua") hanya dapat diedit Ketua kelompok; anggota hanya melihat instruksi perbaikannya.</text>
      </g>

      <g transform="translate(2280, 62)">
        <text x="0" y="20" font-size="14" font-weight="700" fill="#B91C1C">4. Warn, Transfer Ownership &amp; OTA Update</text>
        <text x="0" y="42" font-size="12.5" fill="#374151">• TASK_WARNINGS mengirim peringatan Ketua ke assignee terkait + notifikasi getar brutal.</text>
        <text x="0" y="62" font-size="12.5" fill="#374151">• GROUP_MEMBERS mendukung transfer kepemilikan atomik (owner ke member) via RPC.</text>
        <text x="0" y="82" font-size="12.5" fill="#374151">• APP_VERSIONS mengelola rilis OTA APK wajib langsung di aplikasi.</text>
      </g>
    </g>''')

    svg.append('</svg>')
    svg_str = "\n".join(svg)

    repo_svg = "docs_bab3/3.7_diagram_cdm_jadwalstudio.svg"
    repo_png = "docs_bab3/3.7_diagram_cdm_jadwalstudio.png"
    with open(repo_svg, "w", encoding="utf-8") as f:
        f.write(svg_str)
    dl_svg = os.path.join(DOWNLOADS_DIR, "CDM_JadwalStudio_v1.2.8.svg")
    dl_png = os.path.join(DOWNLOADS_DIR, "CDM_JadwalStudio_v1.2.8.png")
    dl_pdf = os.path.join(DOWNLOADS_DIR, "CDM_JadwalStudio_v1.2.8.pdf")
    dl_hd = os.path.join(DOWNLOADS_DIR, "CDM_JadwalStudio_HD.png")
    render_svg(repo_svg, repo_png, dl_pdf, density=135)

    for src, dst in [(repo_svg, dl_svg), (repo_png, dl_png), (repo_png, dl_hd)]:
        if os.path.exists(src):
            with open(src, "rb") as rf, open(dst, "wb") as wf:
                wf.write(rf.read())
            print(f"Copied -> {dst}")


if __name__ == "__main__":
    build_flowchart_manual()
    build_flowchart_sistem()
    build_cdm_v128()
    print("Done generating Flowchart Manual, Flowchart Sistem, and CDM v1.2.8!")
