import html
import os
import subprocess

os.makedirs("docs_bab3", exist_ok=True)
DOWNLOADS_DIR = "/home/yusuf/Downloads"


def render_svg(svg_path, png_path, pdf_path=None, density=180):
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
# HELPER SHAPES UNTUK FLOWCHART KLASIK HITAM-PUTIH (FIGJAM / CLASSIC STYLE)
# ==============================================================================
def fc_defs():
    return """  <defs>
    <style>
      .fc-box { fill: #FFFFFF; stroke: #1E293B; stroke-width: 1.6; }
      .fc-term { fill: #FFFFFF; stroke: #1E293B; stroke-width: 1.8; }
      .fc-group { fill: none; stroke: #E2E8F0; stroke-width: 1.4; }
      .fc-group-title { font-family: 'Inter', 'Segoe UI', Arial, sans-serif; font-size: 16px; font-weight: 500; fill: #0F172A; }
      .fc-txt { font-family: 'Inter', 'Segoe UI', Arial, sans-serif; font-size: 12px; fill: #0F172A; text-anchor: middle; }
      .fc-lbl { font-family: 'Inter', 'Segoe UI', Arial, sans-serif; font-size: 11px; fill: #334155; text-anchor: middle; }
      .fc-line { stroke: #1E293B; stroke-width: 1.5; fill: none; stroke-linejoin: round; stroke-linecap: round; }
    </style>
    <marker id="fc-arrow" viewBox="0 0 10 10" refX="8.5" refY="5" markerWidth="6.5" markerHeight="6.5" orient="auto-start-reverse">
      <path d="M 1 1.5 L 8.5 5 L 1 8.5" fill="none" stroke="#1E293B" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/>
    </marker>
  </defs>"""


def fc_text_lines(cx, cy, lines, cls="fc-txt", line_h=15):
    start_y = cy - ((len(lines) - 1) * line_h) / 2 + 4
    out = []
    for i, line in enumerate(lines):
        out.append(f'<text x="{cx}" y="{start_y + i * line_h}" class="{cls}">{html.escape(line)}</text>')
    return "\n  ".join(out)


def fc_rect(cx, cy, w, h, lines):
    x, y = cx - w / 2, cy - h / 2
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="4" class="fc-box"/>\n  {fc_text_lines(cx, cy, lines)}'


def fc_term(cx, cy, w, h, label):
    x, y = cx - w / 2, cy - h / 2
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{h/2}" class="fc-term"/>\n  <text x="{cx}" y="{cy + 4}" class="fc-txt">{html.escape(label)}</text>'


def fc_io(cx, cy, w, h, lines, skew=18):
    x0, y0 = cx - w / 2, cy - h / 2
    x1, y1 = cx + w / 2, cy + h / 2
    pts = f"{x0 + skew},{y0} {x1 + skew},{y0} {x1 - skew},{y1} {x0 - skew},{y1}"
    return f'<polygon points="{pts}" class="fc-box"/>\n  {fc_text_lines(cx, cy, lines)}'


def fc_diamond(cx, cy, w, h, lines):
    pts = f"{cx},{cy - h/2} {cx + w/2},{cy} {cx},{cy + h/2} {cx - w/2},{cy}"
    return f'<polygon points="{pts}" class="fc-box"/>\n  {fc_text_lines(cx, cy, lines, line_h=14)}'


def fc_path(d, label=None, lx=0, ly=0):
    s = f'<path d="{d}" class="fc-line" marker-end="url(#fc-arrow)"/>'
    if label:
        tw = len(label) * 6.5 + 10
        s += f'\n  <rect x="{lx - tw/2}" y="{ly - 9}" width="{tw}" height="16" fill="#FFFFFF"/>'
        s += f'\n  <text x="{lx}" y="{ly + 3}" class="fc-lbl">{html.escape(label)}</text>'
    return s


# ==============================================================================
# 1. FLOWCHART MANUAL — GAYA KLASIK HITAM PUTIH (TANPA MULAI & SELESAI)
# ==============================================================================
def build_flowchart_manual():
    W, H = 700, 1340
    parts = [
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">',
        fc_defs(),
        f'<rect width="{W}" height="{H}" fill="#FFFFFF"/>',
    ]

    cx = 350
    # Tanpa MULAI! Langsung masuk ke aktivitas awal manual
    parts.append(fc_rect(cx, 65, 280, 62, ["guru menyampaikan jadwal,", "materi & tugas baru di kelas / chat"]))
    parts.append(fc_path(f"M {cx} 96 L {cx} 138"))

    parts.append(fc_io(cx, 178, 250, 78, ["siswa mencatat jadwal", "& tugas secara manual", "di buku / catatan hp"]))
    parts.append(fc_path(f"M {cx} 217 L {cx} 262"))

    parts.append(fc_diamond(cx, 322, 180, 118, ["jenis tugas:", "individu / kelas", "atau kelompok?"]))

    # Cabang Kiri: Individu / Kelas
    lx = 170
    parts.append(fc_path(f"M {cx - 90} 322 L {lx} 322 L {lx} 422", "individu / kelas", 215, 322))
    parts.append(fc_rect(lx, 456, 220, 66, ["mengerjakan mandiri tanpa", "pengingat deadline otomatis"]))
    parts.append(fc_path(f"M {lx} 489 L {lx} 540"))
    parts.append(fc_rect(lx, 574, 220, 66, ["mengirim file tugas ke guru", "via chat WA (rawan tenggelam)"]))

    # Cabang Kanan: Kelompok
    rx = 525
    parts.append(fc_path(f"M {cx + 90} 322 L {rx} 322 L {rx} 422", "kelompok", 482, 322))
    parts.append(fc_rect(rx, 456, 225, 66, ["ketua bagi tugas via chat WA", "(semua bisa ubah & tanpa log)"]))
    parts.append(fc_path(f"M {rx} 489 L {rx} 540"))
    parts.append(fc_rect(rx, 574, 225, 66, ["anggota kerja tanpa bar", "progres 0–100% & saling tanya"]))
    parts.append(fc_path(f"M {rx} 607 L {rx} 656"))
    parts.append(fc_rect(rx, 690, 225, 66, ["kirim dokumentasi ke chat,", "ketua review & catatan di WA"]))
    parts.append(fc_path(f"M {rx} 723 L {rx} 768"))
    parts.append(fc_diamond(rx, 818, 155, 98, ["disetujui", "ketua?"]))

    # Revisi loop kelompok
    parts.append(fc_path(f"M {rx + 77.5} 818 L 665 818 L 665 690 L {rx + 112.5} 690", "tolak / revisi", 640, 756))

    # Gabung sebelum cek tepat waktu
    parts.append(f'<path d="M {lx} 607 L {lx} 908 L {cx} 908" class="fc-line"/>')
    parts.append(f'<path d="M {rx} 867 L {rx} 908 L {cx} 908" class="fc-line"/>')
    parts.append(f'<rect x="{rx - 30}" y="878" width="56" height="16" fill="#FFFFFF"/>')
    parts.append(f'<text x="{rx}" y="890" class="fc-lbl">diterima</text>')
    parts.append(fc_path(f"M {cx} 908 L {cx} 944"))

    parts.append(fc_diamond(cx, 1002, 165, 114, ["selesai", "tepat waktu?"]))

    # Tidak tepat waktu
    parts.append(fc_path(f"M {cx - 82.5} 1002 L 195 1002 L 195 1068", "tidak", 220, 1002))
    parts.append(fc_rect(195, 1102, 200, 62, ["tugas terlambat /", "overdue"]))

    # Ya tepat waktu -> langsung gabung ke menyerahkan tugas
    parts.append(f'<path d="M {cx + 82.5} 1002 L 455 1002 L 455 1152 L {cx} 1152" class="fc-line"/>')
    parts.append(f'<rect x="442" y="1062" width="26" height="16" fill="#FFFFFF"/>')
    parts.append(f'<text x="455" y="1074" class="fc-lbl">ya</text>')
    parts.append(f'<path d="M 195 1133 L 195 1152 L {cx} 1152" class="fc-line"/>')
    parts.append(fc_path(f"M {cx} 1152 L {cx} 1184"))

    parts.append(fc_rect(cx, 1216, 255, 62, ["menyerahkan kompilasi berkas", "tugas ke guru"]))
    parts.append(fc_path(f"M {cx} 1247 L {cx} 1278"))

    # Aktivitas akhir tanpa SELESAI
    parts.append(fc_rect(cx, 1306, 255, 56, ["guru memeriksa kelengkapan", "& mencatat nilai secara manual"]))

    parts.append("</svg>")
    svg_path = "docs_bab3/3.2_diagram_flowchart_manual.svg"
    png_path = "docs_bab3/3.2_diagram_flowchart_manual.png"
    with open(svg_path, "w", encoding="utf-8") as f:
        f.write("\n".join(parts))
    render_svg(svg_path, png_path, density=180)


# ==============================================================================
# 2. FLOWCHART SISTEM — GAYA KLASIK HITAM PUTIH (MULTI-ROLE + v1.2.8)
# ==============================================================================
def build_flowchart_sistem():
    W, H = 1480, 1980
    parts = [
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">',
        fc_defs(),
        f'<rect width="{W}" height="{H}" fill="#FFFFFF"/>',
    ]

    # Left container: Auth, Role Guru (Kelas), & Role Siswa (Jadwal / Individu)
    parts.append('<rect x="35" y="30" width="760" height="1915" rx="6" class="fc-group"/>')
    parts.append('<text x="275" y="58" class="fc-group-title">auth, guru (kelas) &amp; individu</text>')

    # Right container: Kolaborasi Kelompok, Progres Slider, Review Ketua & Notifikasi
    parts.append('<rect x="825" y="30" width="620" height="1915" rx="6" class="fc-group"/>')
    parts.append('<text x="850" y="58" class="fc-group-title">kelompok, progres &amp; review ketua</text>')

    # ---- KOLOM KIRI: AUTH & ROLE ----
    ax = 215
    parts.append(fc_term(ax, 105, 130, 46, "mulai"))
    parts.append(fc_path(f"M {ax} 128 L {ax} 156"))
    parts.append(fc_rect(ax, 186, 200, 56, ["buka aplikasi jadwalstudio", "+ cek auto update OTA"]))
    parts.append(fc_path(f"M {ax} 214 L {ax} 245"))
    parts.append(fc_diamond(ax, 298, 150, 104, ["sesi token", "valid / login", "atau register?"]))

    # Cabang register / login -> input NIS/NIP
    parts.append(fc_path(f"M {ax - 75} 298 L 95 298 L 95 430", "register", 95, 355))
    parts.append(fc_io(95, 466, 110, 72, ["input nama,", "NIS/NIP,", "email & pass"]))
    parts.append(fc_path(f"M 95 502 L 95 552 L {ax} 552 L {ax} 574"))

    parts.append(fc_path(f"M {ax} 350 L {ax} 430", "login", ax, 390))
    parts.append(fc_io(ax, 466, 120, 72, ["input NIS/NIP", "atau email", "& password"]))
    parts.append(fc_path(f"M {ax} 502 L {ax} 574"))

    parts.append(fc_rect(ax, 608, 220, 66, ["validasi auth + deteksi role", "otomatis (school_directory)", "& sinkron jadwal SMKN 8"]))
    parts.append(fc_path(f"M {ax} 641 L {ax} 675"))
    parts.append(fc_diamond(ax + 170, 466, 130, 92, ["validasi", "berhasil?"]))
    parts.append(f'<path d="M {ax + 110} 608 L {ax + 170} 608 L {ax + 170} 512" class="fc-line" marker-end="url(#fc-arrow)"/>')

    # Tidak -> error -> kembali ke input login/register
    parts.append(fc_path(f"M {ax + 235} 466 L 560 466 L 560 545", "tidak", 520, 466))
    parts.append(fc_rect(560, 578, 145, 64, ["tampil pesan error", "(NIS/NIP/sandi salah)"]))
    parts.append(f'<path d="M 560 610 L 560 662 L 215 662 L 215 502" class="fc-line" marker-end="url(#fc-arrow)"/>')

    # Ya -> masuk dashboard + BackgroundSyncService
    parts.append(fc_path(f"M {ax + 170} 420 L {ax + 170} 360 L 560 360 L 560 715", "ya", 520, 360))
    parts.append(fc_rect(560, 750, 210, 68, ["panggil get_app_state() &", "aktifkan BackgroundSyncService", "(getar brutal + alarm eksak)"]))
    parts.append(fc_path(f"M 560 784 L 560 822"))
    parts.append(fc_diamond(560, 875, 145, 102, ["cek role:", "guru atau", "siswa?"]))

    # ---- SUB-CABANG GURU ----
    gx = 175
    parts.append(fc_path(f"M 487.5 875 L {gx} 875 L {gx} 965", "guru (teacher)", 320, 875))
    parts.append(fc_rect(gx, 998, 220, 64, ["dashboard guru: kelola mapel,", "jadwal & buat kelas (kode CLS)"]))
    parts.append(fc_path(f"M {gx} 1030 L {gx} 1072"))
    parts.append(fc_io(gx, 1110, 200, 74, ["input tugas kelas:", "judul, deadline, reminder", "& lampiran materi"]))
    parts.append(fc_path(f"M {gx} 1147 L {gx} 1188"))
    parts.append(fc_rect(gx, 1222, 220, 66, ["simpan classroom_tasks &", "kirim notif tugas baru ke", "perangkat semua murid kelas"]))
    parts.append(fc_path(f"M {gx} 1255 L {gx} 1300"))
    parts.append(fc_rect(gx, 1334, 220, 66, ["pantau pengumpulan murid", "& buka file submission via", "FileProvider (classroom_downloads)"]))

    # ---- SUB-CABANG SISWA ----
    sx = 560
    parts.append(fc_path(f"M {sx} 926 L {sx} 968", "siswa (student)", sx, 945))
    parts.append(fc_rect(sx, 1002, 235, 66, ["dashboard siswa: progres %,", "nama tugas, status, tugas kelas", "& indikator overdue"]))
    parts.append(fc_path(f"M {sx} 1035 L {sx} 1074"))
    parts.append(fc_diamond(sx, 1126, 150, 102, ["pilih fitur:", "jadwal atau", "tugas / kelas?"]))

    # Kiri siswa: Jadwal + Validasi Bentrok
    jx = 375
    parts.append(fc_path(f"M {sx - 75} 1126 L {jx} 1126 L {jx} 1212", "jadwal", 430, 1126))
    parts.append(fc_io(jx, 1246, 165, 66, ["input mapel,", "hari, jam mulai", "& jam selesai"]))
    parts.append(fc_path(f"M {jx} 1279 L {jx} 1320"))
    parts.append(fc_diamond(jx, 1370, 135, 96, ["validasi", "bentrok jam?"]))
    parts.append(fc_path(f"M {jx - 67.5} 1370 L 295 1370 L 295 1442", "bentrok", 295, 1405))
    parts.append(fc_rect(295, 1474, 135, 58, ["tampil pesan error", "& tolak simpan"]))
    parts.append(f'<path d="M 295 1503 L 295 1532 L {jx} 1532 L {jx} 1279" class="fc-line"/>')

    parts.append(fc_path(f"M {jx} 1418 L {jx} 1555", "aman", jx, 1485))
    parts.append(fc_rect(jx, 1588, 175, 64, ["jadwal tersimpan + pengingat", "15 menit sebelum mulai"]))

    # Kanan siswa: Tugas Individu / Kelas + Custom Reminder
    tx = 640
    parts.append(fc_path(f"M {sx + 75} 1126 L {tx} 1126 L {tx} 1212", "tugas / kelas", 640, 1152))
    parts.append(fc_rect(tx, 1246, 205, 66, ["join kode CLS / tambah tugas", "& pilih pengingat kustom", "(minggu / hari / jam / menit)"]))
    parts.append(fc_path(f"M {tx} 1279 L {tx} 1320"))
    parts.append(fc_rect(tx, 1354, 205, 66, ["kumpulkan / edit tugas kelas", "(bisa edit catatan tanpa wajib", "upload ulang file)"]))
    parts.append(fc_path(f"M {tx} 1387 L {tx} 1435"))
    parts.append(fc_rect(tx, 1468, 205, 64, ["terima notif luar aplikasi +", "getar brutal saat deadline /", "guru merilis tugas kelas baru"]))

    # Merge kiri ke selesai (bawah kiri)
    parts.append(f'<path d="M {gx} 1367 L {gx} 1815 L 430 1815" class="fc-line"/>')
    parts.append(f'<path d="M {jx} 1620 L {jx} 1815 L 430 1815" class="fc-line"/>')
    parts.append(f'<path d="M {tx} 1500 L {tx} 1815 L 430 1815" class="fc-line"/>')
    parts.append(fc_path("M 430 1815 L 430 1852"))
    parts.append(fc_term(430, 1880, 135, 46, "selesai"))

    # ---- KOLOM KANAN: KELOMPOK, PROGRES SLIDER, REVIEW KETUA ----
    kx = 1075
    parts.append(fc_term(kx, 105, 130, 46, "mulai"))
    parts.append(fc_path(f"M {kx} 128 L {kx} 158"))
    parts.append(fc_rect(kx, 188, 210, 56, ["buka menu kelompok belajar"]))
    parts.append(fc_path(f"M {kx} 216 L {kx} 248"))
    parts.append(fc_diamond(kx, 296, 155, 96, ["buat grup atau", "gabung link?"]))

    # Gabung (Member) vs Buat (Owner)
    parts.append(fc_path(f"M {kx - 77.5} 296 L 940 296 L 940 375", "gabung (member)", 950, 326))
    parts.append(fc_rect(940, 408, 175, 62, ["klik link / kode undangan", "dan masuk sebagai member"]))

    parts.append(fc_path(f"M {kx + 77.5} 296 L 1255 296 L 1255 375", "buat (owner)", 1220, 326))
    parts.append(fc_io(1255, 408, 195, 64, ["input nama kelompok,", "deskripsi & generate", "jadwalstudio://join/..."]))

    # Gabung ke masuk detail kelompok
    parts.append(f'<path d="M 940 439 L 940 478 L {kx} 478" class="fc-line"/>')
    parts.append(f'<path d="M 1255 440 L 1255 478 L {kx} 478" class="fc-line"/>')
    parts.append(fc_path(f"M {kx} 478 L {kx} 508"))

    parts.append(fc_rect(kx, 540, 290, 62, ["kelola anggota (opsi transfer owner", "ke anggota lain via RPC atomik)"]))
    parts.append(fc_path(f"M {kx} 571 L {kx} 605"))

    parts.append(fc_io(kx, 642, 275, 72, ["ketua buat tugas kelompok &", "WAJIB pilih minimal 1 assignee", "(ketua bisa pilih diri sendiri)"]))
    parts.append(fc_path(f"M {kx} 678 L {kx} 714"))

    parts.append(fc_diamond(kx, 766, 175, 102, ["pengguna termasuk", "daftar yang", "ditugaskan?"]))

    # Bukan assignee -> view only / warn
    parts.append(fc_path(f"M {kx + 87.5} 766 L 1315 766 L 1315 840", "tidak", 1255, 766))
    parts.append(fc_rect(1315, 880, 210, 78, ["mode lihat saja (view-only);", "khusus ketua bisa kirim Warn", "& edit/simpan Note Ketua"]))

    # Ya assignee -> geser slider & upload doc
    parts.append(fc_path(f"M {kx} 817 L {kx} 856", "ya", kx, 834))
    parts.append(fc_rect(kx, 896, 265, 78, ["geser slider progres 0–100%", "(0%: Belum dikerjakan, 1–99%:", "In Progress, 100%: Selesai)", "+ upload dokumentasi bukti"]))
    parts.append(fc_path(f"M {kx} 935 L {kx} 975"))

    parts.append(fc_diamond(kx, 1024, 170, 96, ["tekan simpan", "di progres", "100%?"]))

    # <100%
    parts.append(fc_path(f"M {kx - 85} 1024 L 915 1024 L 915 1106", "belum (0–99%)", 920, 1060))
    parts.append(fc_rect(915, 1140, 155, 66, ["progres % tersimpan,", "terlihat di tugas", "& dashboard"]))
    parts.append(f'<path d="M 837.5 1140 L 845 1140 L 845 1756 L 910 1756" class="fc-line" marker-end="url(#fc-arrow)"/>')
    parts.pop()
    parts.append(f'<path d="M 915 1173 L 915 1756 L 910 1756" class="fc-line"/>')
    parts.pop()
    parts.append(f'<path d="M 915 1173 L 915 1756 L 910 1756" class="fc-line" marker-end="url(#fc-arrow)"/>')

    # 100% -> Pending + Notif Ketua
    parts.append(fc_path(f"M {kx + 85} 1024 L 1275 1024 L 1275 1106", "ya (100%)", 1230, 1024))
    parts.append(fc_rect(1275, 1142, 235, 70, ["status tugas menjadi Pending", "+ kirim notifikasi getar brutal", "ke HP ketua kelompok"]))
    parts.append(fc_path(f"M 1275 1177 L 1275 1230"))

    # Ketua review
    parts.append(fc_rect(1275, 1268, 240, 74, ["ketua buka review tugas, cek", "dokumentasi, & isi Note Ketua", "(anggota hanya bisa melihat)"]))
    parts.append(fc_path(f"M 1275 1305 L 1275 1348"))

    parts.append(fc_diamond(1275, 1400, 160, 102, ["keputusan", "review ketua:", "accept / deny?"]))

    # ACCEPT -> Diterima + tombol Batal
    ax2 = 1045
    parts.append(fc_path(f"M 1195 1400 L {ax2} 1400 L {ax2} 1480", "accept", 1120, 1400))
    parts.append(fc_rect(ax2, 1518, 225, 74, ["status Diterima + notif ke", "anggota penyelesai tugas", "(ketua punya tombol Batal)"]))
    parts.append(fc_path(f"M {ax2} 1555 L {ax2} 1595"))
    parts.append(fc_diamond(ax2, 1640, 140, 88, ["ketua tekan", "tombol batal?"]))
    parts.append(fc_path(f"M {ax2 - 70} 1640 L 890 1640 L 890 1268 L 1155 1268", "ya -> pending", 890, 1455))

    # DENY -> Progres 0% + Notif + Note Ketua (route cleanly around right side BELOW view-only box)
    parts.append(fc_path(f"M 1275 1451 L 1275 1518", "deny", 1275, 1482))
    parts.append(fc_rect(1275, 1555, 240, 72, ["status Ditolak, progres turun", "ke 0% + simpan Note Ketua", "+ notif perbaikan ke anggota"]))
    parts.append(f'<path d="M 1395 1555 L 1435 1555 L 1435 948 L 1185 948 L 1185 935" class="fc-line" marker-end="url(#fc-arrow)"/>')

    # Catat Log Rapat -> Selesai
    parts.append(fc_path(f"M {ax2} 1684 L {ax2} 1720", "tidak", ax2, 1700))
    parts.append(fc_rect(ax2, 1756, 260, 70, ["catat notulensi rapat (group_logs)", "& auto-generate event kalender", "jika next_meeting_date terisi"]))
    parts.append(fc_path(f"M {ax2} 1791 L {ax2} 1848"))
    parts.append(fc_term(ax2, 1876, 135, 46, "selesai"))

    parts.append("</svg>")
    svg_path = "docs_bab3/3.3_diagram_flowchart_sistem.svg"
    png_path = "docs_bab3/3.3_diagram_flowchart_sistem.png"
    with open(svg_path, "w", encoding="utf-8") as f:
        f.write("\n".join(parts))
    render_svg(svg_path, png_path, density=160)


# ==============================================================================
# 3. CDM v1.2.8 — GAYA ERASER.IO KLASIK (BG KREM, HEADER BIRU MUDA, CROW'S FOOT)
# ==============================================================================
def build_cdm_v128():
    W, H = 3100, 2120
    BG = "#FFFDF7"
    HDR_BLUE = "#B3E0FF"
    BORDER = "#CBD5E1"
    GRID = "#E2E8F0"
    LINE_COL = "#475569"

    entities = {
        "USERS": {
            "x": 145, "y": 140, "w": 465,
            "title": "USERS / PROFILES",
            "fields": [
                ("uuid", "id", "PK", "ID akun pengguna"),
                ("string", "name", "", "Nama lengkap"),
                ("string", "email", "UQ", "Email unik"),
                ("enum", "role", "", "student / teacher"),
                ("string", "identity_number", "UQ", "NIS / NIP SMKN 8"),
                ("string", "class_name", "", "Kelas / mapel guru"),
                ("string", "photo_url", "", "Foto profil"),
            ],
        },
        "SCHOOL_DIRECTORY": {
            "x": 145, "y": 540, "w": 465,
            "title": "SCHOOL_DIRECTORY",
            "fields": [
                ("uuid", "id", "PK", "ID data sekolah"),
                ("string", "identity_number", "UQ", "Nomor bersih NIS/NIP"),
                ("string", "raw_identity", "", "Format asli sekolah"),
                ("enum", "role", "", "student / teacher"),
                ("string", "full_name", "", "Nama resmi"),
                ("string", "class_or_subject", "", "Kelas / mapel"),
            ],
        },
        "SUBJECTS": {
            "x": 145, "y": 900, "w": 465,
            "title": "SUBJECTS",
            "fields": [
                ("uuid", "id", "PK", "ID mata pelajaran"),
                ("uuid", "user_id", "FK", "Pemilik mapel"),
                ("string", "name", "", "Nama mapel"),
            ],
        },
        "SCHEDULES": {
            "x": 145, "y": 1150, "w": 465,
            "title": "SCHEDULES",
            "fields": [
                ("uuid", "id", "PK", "ID jadwal"),
                ("uuid", "user_id", "FK", "Pemilik jadwal"),
                ("uuid", "subject_id", "FK", "Mapel terkait"),
                ("string", "day", "", "Hari (Senin..Minggu)"),
                ("string", "start_time", "", "Jam mulai"),
                ("string", "end_time", "", "Jam selesai"),
                ("string", "room", "", "Ruang / lab"),
                ("string", "teacher", "", "Nama pengajar"),
            ],
        },
        "CLASSROOMS": {
            "x": 830, "y": 140, "w": 480,
            "title": "CLASSROOMS",
            "fields": [
                ("uuid", "id", "PK", "ID ruang kelas guru"),
                ("uuid", "teacher_id", "FK", "Guru pengampu"),
                ("string", "name", "", "Nama kelas"),
                ("string", "subject_name", "", "Nama mapel"),
                ("string", "invite_code", "UQ", "Kode kelas CLS..."),
            ],
        },
        "CLASSROOM_MEMBERS": {
            "x": 1490, "y": 140, "w": 460,
            "title": "CLASSROOM_MEMBERS",
            "fields": [
                ("uuid", "classroom_id", "FK", "Kelas guru"),
                ("uuid", "student_id", "FK", "Siswa bergabung"),
                ("datetime", "joined_at", "", "Waktu gabung"),
            ],
        },
        "CLASSROOM_TASKS": {
            "x": 830, "y": 460, "w": 480,
            "title": "CLASSROOM_TASKS",
            "fields": [
                ("uuid", "id", "PK", "ID tugas kelas"),
                ("uuid", "classroom_id", "FK", "Kelas induk"),
                ("uuid", "created_by", "FK", "Guru pembuat"),
                ("string", "title", "", "Judul tugas kelas"),
                ("string", "deadline", "", "Deadline pengumpulan"),
                ("string", "reminder_offsets", "", "Offset pengingat (menit)"),
                ("json", "attachments", "", "Lampiran materi guru"),
            ],
        },
        "CLASSROOM_SUBMISSIONS": {
            "x": 1490, "y": 460, "w": 490,
            "title": "CLASSROOM_SUBMISSIONS",
            "fields": [
                ("uuid", "id", "PK", "ID pengumpulan"),
                ("uuid", "classroom_task_id", "FK", "Tugas kelas"),
                ("uuid", "student_id", "FK", "Murid pengumpul"),
                ("string", "submission_name", "", "Nama kiriman"),
                ("string", "notes", "", "Catatan siswa"),
                ("string", "file_name", "", "Nama berkas"),
                ("int", "edit_count", "", "Jumlah revisi"),
            ],
        },
        "GROUP_MEMBERS": {
            "x": 2095, "y": 140, "w": 410,
            "title": "GROUP_MEMBERS",
            "fields": [
                ("uuid", "group_id", "FK", "ID kelompok"),
                ("uuid", "user_id", "FK", "ID anggota"),
                ("enum", "role", "", "owner / member"),
                ("datetime", "joined_at", "", "Waktu gabung"),
            ],
        },
        "GROUPS": {
            "x": 2620, "y": 140, "w": 410,
            "title": "GROUPS",
            "fields": [
                ("uuid", "id", "PK", "ID kelompok"),
                ("uuid", "owner_id", "FK", "Ketua aktif"),
                ("string", "name", "", "Nama kelompok"),
                ("text", "description", "", "Deskripsi projek"),
                ("string", "invite_code", "UQ", "Kode undangan"),
            ],
        },
        "LOGS": {
            "x": 2590, "y": 540, "w": 440,
            "title": "GROUP_LOGS",
            "fields": [
                ("uuid", "id", "PK", "ID notulensi"),
                ("uuid", "group_id", "FK", "Kelompok"),
                ("uuid", "created_by", "FK", "Pembuat log"),
                ("string", "date", "", "Tanggal rapat"),
                ("text", "attendees", "", "Daftar hadir"),
                ("text", "decisions", "", "Keputusan"),
                ("text", "action_items", "", "Tindak lanjut"),
                ("string", "next_meeting_date", "", "Jadwal rapat lanjut"),
            ],
        },
        "TASKS": {
            "x": 830, "y": 980, "w": 570,
            "title": "TASKS",
            "fields": [
                ("uuid", "id", "PK", "ID tugas"),
                ("uuid", "subject_id", "FK", "Mapel tugas"),
                ("uuid", "group_id", "FK", "Khusus kelompok"),
                ("uuid", "created_by", "FK", "Pembuat tugas"),
                ("uuid", "submitted_by", "FK", "Penyelesai 100%"),
                ("string", "title", "", "Judul tugas"),
                ("text", "description", "", "Deskripsi"),
                ("string", "deadline", "", "Deadline wajib"),
                ("int", "progress", "", "0..100% slider"),
                ("string", "status", "", "To Do/In Progress/Done"),
                ("enum", "approval_status", "", "none/pending/approved/rejected"),
                ("text", "leader_note", "", "Note Ketua (read-only anggota)"),
                ("string", "reminder_offsets", "", "Minggu/Hari/Jam/Menit"),
            ],
        },
        "TASK_MEMBERS": {
            "x": 1610, "y": 980, "w": 440,
            "title": "TASK_MEMBERS",
            "fields": [
                ("uuid", "task_id", "FK", "Tugas kelompok"),
                ("uuid", "user_id", "FK", "Assignee wajib (hak edit)"),
            ],
        },
        "TASK_WARNINGS": {
            "x": 1610, "y": 1190, "w": 460,
            "title": "TASK_WARNINGS",
            "fields": [
                ("uuid", "id", "PK", "ID peringatan"),
                ("uuid", "task_id", "FK", "Tugas terkait"),
                ("uuid", "group_id", "FK", "Kelompok"),
                ("uuid", "sender_id", "FK", "Ketua pengirim warn"),
                ("uuid", "target_user_id", "FK", "Anggota penerima"),
                ("text", "message", "", "Pesan peringatan"),
                ("datetime", "read_at", "", "Waktu dibaca"),
            ],
        },
        "ATTACHMENTS": {
            "x": 830, "y": 1620, "w": 520,
            "title": "ATTACHMENTS",
            "fields": [
                ("uuid", "id", "PK", "ID lampiran"),
                ("uuid", "task_id", "FK", "Tugas terkait"),
                ("uuid", "uploaded_by", "FK", "Pengunggah bukti"),
                ("string", "name", "", "Nama file"),
                ("string", "mime", "", "Tipe berkas"),
                ("int", "size", "", "Ukuran bytes"),
                ("string", "storage_path", "", "Path Supabase bucket"),
            ],
        },
        "TEMPLATES_APP": {
            "x": 2540, "y": 1060, "w": 490,
            "title": "TEMPLATES & APP_VERSIONS",
            "fields": [
                ("entity", "school_schedule_templates", "", "Master jadwal kelas/guru SMKN 8"),
                ("entity", "app_versions", "", "Versi rilis OTA aplikasi APK"),
                ("boolean", "is_mandatory", "", "Status paksa update versi"),
            ],
        },
    }

    row_h, hdr_h = 34, 42

    def box_h(ent):
        return hdr_h + len(ent["fields"]) * row_h

    # Crow's foot helper markers (pure monochrome line art like Eraser.io)
    svg = [
        f'<svg width="{W}" height="{H}" viewBox="0 0 {W} {H}" xmlns="http://www.w3.org/2000/svg">',
        f'''  <defs>
    <style>
      .t-hdr {{ font-family: 'Inter', 'Segoe UI', Arial, sans-serif; font-size: 13.5px; font-weight: 700; fill: #0F172A; text-anchor: middle; }}
      .t-type {{ font-family: 'Inter', 'Segoe UI', Arial, sans-serif; font-size: 11px; fill: #64748B; }}
      .t-name {{ font-family: 'Inter', 'Segoe UI', Arial, sans-serif; font-size: 11.5px; font-weight: 500; fill: #0F172A; }}
      .t-key {{ font-family: 'Inter', 'Segoe UI', Arial, sans-serif; font-size: 11px; font-weight: 600; fill: #334155; text-anchor: middle; }}
      .t-note {{ font-family: 'Inter', 'Segoe UI', Arial, sans-serif; font-size: 10.5px; fill: #475569; }}
      .rel-line {{ stroke: {LINE_COL}; stroke-width: 1.5; fill: none; stroke-linejoin: round; }}
      .rel-lbl {{ font-family: 'Inter', 'Segoe UI', Arial, sans-serif; font-size: 10.5px; fill: #1E293B; text-anchor: middle; }}
    </style>
    <marker id="one-bar" viewBox="0 0 12 14" refX="6" refY="7" markerWidth="10" markerHeight="12" orient="auto">
      <line x1="6" y1="1" x2="6" y2="13" stroke="{LINE_COL}" stroke-width="1.6"/>
      <line x1="2" y1="1" x2="2" y2="13" stroke="{LINE_COL}" stroke-width="1.6"/>
    </marker>
    <marker id="many-zero" viewBox="0 0 22 14" refX="18" refY="7" markerWidth="18" markerHeight="12" orient="auto">
      <circle cx="5" cy="7" r="3.5" fill="{BG}" stroke="{LINE_COL}" stroke-width="1.4"/>
      <path d="M 10 7 L 20 1.5 M 10 7 L 20 7 M 10 7 L 20 12.5" stroke="{LINE_COL}" stroke-width="1.5" fill="none"/>
    </marker>
    <marker id="many-one" viewBox="0 0 18 14" refX="16" refY="7" markerWidth="15" markerHeight="12" orient="auto">
      <line x1="5" y1="1" x2="5" y2="13" stroke="{LINE_COL}" stroke-width="1.5"/>
      <path d="M 7 7 L 17 1.5 M 7 7 L 17 7 M 7 7 L 17 12.5" stroke="{LINE_COL}" stroke-width="1.5" fill="none"/>
    </marker>
    <filter id="card-shadow" x="-3%" y="-3%" width="106%" height="106%">
      <feDropShadow dx="0" dy="2" stdDeviation="3" flood-color="#0F172A" flood-opacity="0.06"/>
    </filter>
  </defs>''',
        f'<rect width="{W}" height="{H}" fill="{BG}"/>',
    ]

    connectors = [
        # USERS -> SCHOOL_DIRECTORY (1 : 0..N)
        {"d": "M 375 420 L 375 540", "end": "many-zero", "lbl": "verifikasi NIS/NIP", "lx": 375, "ly": 480},
        # USERS -> SUBJECTS (1 : 0..N)
        {"d": "M 145 320 L 82 320 L 82 970 L 145 970", "end": "many-zero", "lbl": "memiliki mapel", "lx": 82, "ly": 740},
        # USERS -> SCHEDULES (1 : 0..N)
        {"d": "M 145 280 L 58 280 L 58 1260 L 145 1260", "end": "many-zero", "lbl": "membuat jadwal", "lx": 58, "ly": 1070},
        # SUBJECTS -> SCHEDULES (1 : 0..N)
        {"d": "M 375 1044 L 375 1150", "end": "many-zero", "lbl": "dijadwalkan", "lx": 375, "ly": 1097},
        # USERS -> CLASSROOMS (1 : 0..N)
        {"d": "M 610 220 L 830 220", "end": "many-zero", "lbl": "guru buat kelas", "lx": 720, "ly": 220},
        # CLASSROOMS -> CLASSROOM_MEMBERS (1 : 0..N)
        {"d": "M 1310 215 L 1490 215", "end": "many-zero", "lbl": "beranggotakan", "lx": 1400, "ly": 215},
        # CLASSROOMS -> CLASSROOM_TASKS (1 : 0..N)
        {"d": "M 1070 352 L 1070 460", "end": "many-zero", "lbl": "memuat tugas kelas", "lx": 1070, "ly": 406},
        # CLASSROOM_TASKS -> CLASSROOM_SUBMISSIONS (1 : 0..N)
        {"d": "M 1310 600 L 1490 600", "end": "many-zero", "lbl": "dikumpulkan siswa", "lx": 1400, "ly": 600},
        # USERS -> GROUPS (owner) & GROUP_MEMBERS
        {"d": "M 610 165 L 675 165 L 675 82 L 2300 82 L 2300 140", "end": "many-zero", "lbl": "bergabung kelompok", "lx": 1450, "ly": 82},
        {"d": "M 610 150 L 655 150 L 655 46 L 2825 46 L 2825 140", "end": "many-zero", "lbl": "membentuk (owner)", "lx": 1740, "ly": 46},
        # GROUPS -> GROUP_MEMBERS (1 : 1..N)
        {"d": "M 2620 215 L 2505 215", "end": "many-one", "lbl": "memiliki", "lx": 2562, "ly": 215},
        # GROUPS -> LOGS (1 : 0..N)
        {"d": "M 2825 352 L 2825 540", "end": "many-zero", "lbl": "mencatat rapat", "lx": 2825, "ly": 446},
        # GROUPS -> TASKS (0..1 : 0..N)
        {"d": "M 2620 310 L 2260 310 L 2260 1120 L 1400 1120", "end": "many-zero", "lbl": "memuat tugas kelompok", "lx": 2260, "ly": 760},
        # SUBJECTS -> TASKS (1 : 0..N)
        {"d": "M 610 970 L 720 970 L 720 1045 L 830 1045", "end": "many-zero", "lbl": "mapel tugas", "lx": 720, "ly": 1005},
        # USERS -> TASKS (created_by)
        {"d": "M 610 340 L 690 340 L 690 1130 L 830 1130", "end": "many-zero", "lbl": "membuat tugas", "lx": 690, "ly": 740},
        # TASKS -> TASK_MEMBERS (1 : 1..N)
        {"d": "M 1400 1035 L 1610 1035", "end": "many-one", "lbl": "wajib ditugaskan", "lx": 1505, "ly": 1035},
        # TASKS -> TASK_WARNINGS (1 : 0..N)
        {"d": "M 1400 1300 L 1610 1300", "end": "many-zero", "lbl": "peringatan (warn)", "lx": 1505, "ly": 1300},
        # TASKS -> ATTACHMENTS (1 : 0..N)
        {"d": "M 1090 1464 L 1090 1620", "end": "many-zero", "lbl": "dokumentasi bukti", "lx": 1090, "ly": 1542},
    ]

    for c in connectors:
        svg.append(
            f'<path d="{c["d"]}" class="rel-line" marker-start="url(#one-bar)" marker-end="url(#{c["end"]})"/>'
        )
    for c in connectors:
        lbl = html.escape(c["lbl"])
        pw = len(c["lbl"]) * 6.4 + 12
        svg.append(
            f'<rect x="{c["lx"] - pw/2}" y="{c["ly"] - 9}" width="{pw}" height="17" rx="3" fill="{BG}"/>'
        )
        svg.append(f'<text x="{c["lx"]}" y="{c["ly"] + 3}" class="rel-lbl">{lbl}</text>')

    # Draw classic Eraser.io light-blue-header 4-column tables
    for ent in entities.values():
        x, y, w = ent["x"], ent["y"], ent["w"]
        fields = ent["fields"]
        h = box_h(ent)

        # Column splits proportional to card width
        c1 = round(w * 0.17)
        c2 = round(w * 0.50)
        c3 = round(w * 0.61)

        svg.append(f'<g transform="translate({x}, {y})" filter="url(#card-shadow)">')
        svg.append(f'<rect width="{w}" height="{h}" rx="6" fill="#FFFFFF" stroke="{BORDER}" stroke-width="1.3"/>')
        svg.append(
            f'<path d="M 0 6 Q 0 0 6 0 L {w - 6} 0 Q {w} 0 {w} 6 L {w} {hdr_h} L 0 {hdr_h} Z" fill="{HDR_BLUE}" stroke="{BORDER}" stroke-width="1.1"/>'
        )
        svg.append(f'<text x="{w / 2}" y="26" class="t-hdr">{html.escape(ent["title"])}</text>')

        # Vertical dividers
        svg.append(f'<line x1="{c1}" y1="{hdr_h}" x2="{c1}" y2="{h}" stroke="{GRID}" stroke-width="1"/>')
        svg.append(f'<line x1="{c2}" y1="{hdr_h}" x2="{c2}" y2="{h}" stroke="{GRID}" stroke-width="1"/>')
        svg.append(f'<line x1="{c3}" y1="{hdr_h}" x2="{c3}" y2="{h}" stroke="{GRID}" stroke-width="1"/>')

        for idx, (dtype, fname, key, note) in enumerate(fields):
            ry = hdr_h + idx * row_h
            if idx > 0:
                svg.append(f'<line x1="0" y1="{ry}" x2="{w}" y2="{ry}" stroke="{GRID}" stroke-width="1"/>')
            ty = ry + 21
            svg.append(f'<text x="10" y="{ty}" class="t-type">{html.escape(dtype)}</text>')
            svg.append(f'<text x="{c1 + 10}" y="{ty}" class="t-name">{html.escape(fname)}</text>')
            if key:
                svg.append(f'<text x="{(c2 + c3) / 2}" y="{ty}" class="t-key">{html.escape(key)}</text>')
            svg.append(f'<text x="{c3 + 8}" y="{ty}" class="t-note">{html.escape(note)}</text>')
        svg.append("</g>")

    svg.append("</svg>")
    svg_str = "\n".join(svg)

    repo_svg = "docs_bab3/3.7_diagram_cdm_jadwalstudio.svg"
    repo_png = "docs_bab3/3.7_diagram_cdm_jadwalstudio.png"
    with open(repo_svg, "w", encoding="utf-8") as f:
        f.write(svg_str)

    dl_svg = os.path.join(DOWNLOADS_DIR, "CDM_JadwalStudio_v1.2.8.svg")
    dl_png = os.path.join(DOWNLOADS_DIR, "CDM_JadwalStudio_v1.2.8.png")
    dl_pdf = os.path.join(DOWNLOADS_DIR, "CDM_JadwalStudio_v1.2.8.pdf")
    dl_hd = os.path.join(DOWNLOADS_DIR, "CDM_JadwalStudio_HD.png")
    render_svg(repo_svg, repo_png, dl_pdf, density=140)

    for src, dst in [(repo_svg, dl_svg), (repo_png, dl_png), (repo_png, dl_hd)]:
        if os.path.exists(src):
            with open(src, "rb") as rf, open(dst, "wb") as wf:
                wf.write(rf.read())
            print(f"Copied -> {dst}")


if __name__ == "__main__":
    build_flowchart_manual()
    build_flowchart_sistem()
    build_cdm_v128()
    print("All classic-style diagrams generated successfully!")
