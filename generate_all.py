import html
import os
import re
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


def parse_ortho_segments(d):
    tokens = re.findall(r"[ML]|-?\d+(?:\.\d+)?", d)
    pts = []
    i = 0
    while i < len(tokens):
        if tokens[i] in ("M", "L"):
            i += 1
        x = float(tokens[i])
        y = float(tokens[i + 1])
        pts.append((x, y))
        i += 2
    segs = []
    for a, b in zip(pts, pts[1:]):
        segs.append((a[0], a[1], b[0], b[1]))
    return pts, segs


def point_in_poly(x, y, poly):
    inside = False
    n = len(poly)
    for i in range(n):
        x1, y1 = poly[i]
        x2, y2 = poly[(i + 1) % n]
        if (y1 > y) != (y2 > y):
            x_int = (x2 - x1) * (y - y1) / (y2 - y1) + x1
            if x < x_int:
                inside = not inside
    return inside


def poly_bbox(poly):
    xs = [p[0] for p in poly]
    ys = [p[1] for p in poly]
    return (min(xs), min(ys), max(xs), max(ys))


def seg_pierces_poly(seg, poly):
    x1, y1, x2, y2 = seg
    # Sample interior points (strictly excluding start/end endpoints that touch outer border)
    steps = 60
    for k in range(1, steps):
        t = k / steps
        px = x1 + (x2 - x1) * t
        py = y1 + (y2 - y1) * t
        if point_in_poly(px, py, poly):
            return True
    return False


def segs_cross(s1, s2):
    x1, y1, x2, y2 = s1
    x3, y3, x4, y4 = s2
    h1 = abs(y1 - y2) < 1e-6
    v1 = abs(x1 - x2) < 1e-6
    h2 = abs(y3 - y4) < 1e-6
    v2 = abs(x3 - x4) < 1e-6
    if h1 and v2:
        hx0, hx1 = min(x1, x2), max(x1, x2)
        vy0, vy1 = min(y3, y4), max(y3, y4)
        return (hx0 + 1 < x3 < hx1 - 1) and (vy0 + 1 < y1 < vy1 - 1)
    if v1 and h2:
        vx0, vy0, vy1 = x1, min(y1, y2), max(y1, y2)
        hx0, hx1 = min(x3, x4), max(x3, x4)
        return (hx0 + 1 < vx0 < hx1 - 1) and (vy0 + 1 < y3 < vy1 - 1)
    return False


def rect_overlaps_poly(rect, poly):
    rx0, ry0, rx1, ry1 = rect
    rpoly = [(rx0, ry0), (rx1, ry0), (rx1, ry1), (rx0, ry1)]
    for x, y in rpoly:
        if point_in_poly(x, y, poly):
            return True
    for x, y in poly:
        if rx0 < x < rx1 and ry0 < y < ry1:
            return True
    # Check center & edge midpoints of rect against poly
    for x, y in [((rx0 + rx1) / 2, ry0), ((rx0 + rx1) / 2, ry1), (rx0, (ry0 + ry1) / 2), (rx1, (ry0 + ry1) / 2)]:
        if point_in_poly(x, y, poly):
            return True
    return False


def verify_diagram_geometry(name, shape_polys, paths, label_boxes=None):
    all_segs = []
    for p_idx, d in enumerate(paths):
        _, segs = parse_ortho_segments(d)
        for s_idx, seg in enumerate(segs):
            all_segs.append((p_idx, s_idx, seg))
            for s_name, poly in shape_polys:
                if seg_pierces_poly(seg, poly):
                    raise AssertionError(
                        f"[{name}] Path #{p_idx} seg {seg} pierces inside shape '{s_name}'"
                    )

    for i in range(len(all_segs)):
        p1, _, s1 = all_segs[i]
        for j in range(i + 1, len(all_segs)):
            p2, _, s2 = all_segs[j]
            if p1 == p2:
                continue
            if segs_cross(s1, s2):
                raise AssertionError(
                    f"[{name}] Crossing between path #{p1} {s1} and path #{p2} {s2}"
                )

    if label_boxes:
        for idx, (lbl, lrect) in enumerate(label_boxes):
            for s_name, poly in shape_polys:
                if rect_overlaps_poly(lrect, poly):
                    raise AssertionError(
                        f"[{name}] Label '{lbl}' {lrect} overlaps shape '{s_name}'"
                    )
            for j in range(idx + 1, len(label_boxes)):
                lbl2, lrect2 = label_boxes[j]
                if (
                    max(lrect[0], lrect2[0]) < min(lrect[2], lrect2[2]) - 1
                    and max(lrect[1], lrect2[1]) < min(lrect[3], lrect2[3]) - 1
                ):
                    raise AssertionError(
                        f"[{name}] Label '{lbl}' overlaps label '{lbl2}'"
                    )
    print(f"Geometry OK [{name}]: {len(shape_polys)} shapes, {len(paths)} paths, 0 collisions!")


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


class DiagramTracker:
    def __init__(self, name):
        self.name = name
        self.shapes = []
        self.paths = []
        self.labels = []
        self.svg = []

    def rect(self, cx, cy, w, h, lines):
        x, y = cx - w / 2, cy - h / 2
        self.shapes.append((lines[0], [(x, y), (x + w, y), (x + w, y + h), (x, y + h)]))
        self.svg.append(
            f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="4" class="fc-box"/>\n  {fc_text_lines(cx, cy, lines)}'
        )

    def term(self, cx, cy, w, h, label):
        x, y = cx - w / 2, cy - h / 2
        self.shapes.append((label, [(x, y), (x + w, y), (x + w, y + h), (x, y + h)]))
        self.svg.append(
            f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{h/2}" class="fc-term"/>\n  <text x="{cx}" y="{cy + 4}" class="fc-txt">{html.escape(label)}</text>'
        )

    def io(self, cx, cy, w, h, lines, skew=14):
        x0, y0 = cx - w / 2, cy - h / 2
        x1, y1 = cx + w / 2, cy + h / 2
        poly = [(x0 + skew, y0), (x1 + skew, y0), (x1 - skew, y1), (x0 - skew, y1)]
        pts = " ".join(f"{px},{py}" for px, py in poly)
        self.shapes.append((lines[0], poly))
        self.svg.append(f'<polygon points="{pts}" class="fc-box"/>\n  {fc_text_lines(cx, cy, lines)}')

    def diamond(self, cx, cy, w, h, lines):
        poly = [(cx, cy - h / 2), (cx + w / 2, cy), (cx, cy + h / 2), (cx - w / 2, cy)]
        pts = " ".join(f"{px},{py}" for px, py in poly)
        self.shapes.append((lines[0], poly))
        self.svg.append(
            f'<polygon points="{pts}" class="fc-box"/>\n  {fc_text_lines(cx, cy, lines, line_h=14)}'
        )

    def path(self, d, label=None, lx=0, ly=0, arrow=True):
        self.paths.append(d)
        mk = ' marker-end="url(#fc-arrow)"' if arrow else ""
        s = f'<path d="{d}" class="fc-line"{mk}/>'
        if label:
            tw = len(label) * 6.3 + 10
            self.labels.append((label, (lx - tw / 2, ly - 9, lx + tw / 2, ly + 7)))
            s += f'\n  <rect x="{lx - tw/2}" y="{ly - 9}" width="{tw}" height="16" fill="#FFFFFF"/>'
            s += f'\n  <text x="{lx}" y="{ly + 3}" class="fc-lbl">{html.escape(label)}</text>'
        self.svg.append(s)

    def verify(self):
        verify_diagram_geometry(self.name, self.shapes, self.paths, self.labels)


# ==============================================================================
# 1. FLOWCHART MANUAL — GAYA KLASIK HITAM PUTIH (TANPA MULAI & SELESAI)
# ==============================================================================
def build_flowchart_manual():
    W, H = 700, 1350
    t = DiagramTracker("Flowchart_Manual")
    parts = [
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">',
        fc_defs(),
        f'<rect width="{W}" height="{H}" fill="#FFFFFF"/>',
    ]

    cx = 350
    # Tanpa MULAI! Langsung aktivitas guru menyampaikan jadwal & tugas
    t.rect(cx, 65, 280, 62, ["guru menyampaikan jadwal,", "materi & tugas baru di kelas / chat"])
    t.path(f"M {cx} 96 L {cx} 138")

    t.io(cx, 178, 250, 78, ["siswa mencatat jadwal", "& tugas secara manual", "di buku / catatan hp"], skew=18)
    t.path(f"M {cx} 217 L {cx} 262")

    t.diamond(cx, 322, 180, 118, ["jenis tugas:", "individu / kelas", "atau kelompok?"])

    # Cabang Kiri: Individu / Kelas
    lx = 150
    t.path(f"M {cx - 90} 322 L {lx} 322 L {lx} 422", "individu / kelas", 198, 322)
    t.rect(lx, 456, 220, 66, ["mengerjakan mandiri tanpa", "pengingat deadline otomatis"])
    t.path(f"M {lx} 489 L {lx} 540")
    t.rect(lx, 574, 220, 66, ["mengirim file tugas ke guru", "via chat WA (rawan tenggelam)"])

    # Cabang Kanan: Kelompok
    rx = 545
    t.path(f"M {cx + 90} 322 L {rx} 322 L {rx} 422", "kelompok", 495, 322)
    t.rect(rx, 456, 225, 66, ["ketua bagi tugas via chat WA", "(semua bisa ubah & tanpa log)"])
    t.path(f"M {rx} 489 L {rx} 540")
    t.rect(rx, 574, 225, 66, ["anggota kerja tanpa bar", "progres 0–100% & saling tanya"])
    t.path(f"M {rx} 607 L {rx} 656")
    t.rect(rx, 690, 225, 66, ["kirim dokumentasi ke chat,", "ketua review & catatan di WA"])
    t.path(f"M {rx} 723 L {rx} 768")
    t.diamond(rx, 818, 155, 98, ["disetujui", "ketua?"])

    # Revisi loop kelompok (sisi kanan luar kotak)
    t.path(f"M {rx + 77.5} 818 L 665 818 L 665 690 L {rx + 112.5} 690", "tolak / revisi", 640, 756)

    # Gabung sebelum cek tepat waktu
    t.path(f"M {lx} 607 L {lx} 908 L {cx} 908", arrow=False)
    t.path(f"M {rx} 867 L {rx} 908 L {cx} 908", "diterima", rx, 886, arrow=False)
    t.path(f"M {cx} 908 L {cx} 944")

    t.diamond(cx, 1002, 165, 114, ["selesai", "tepat waktu?"])

    # Tidak tepat waktu
    t.path(f"M {cx - 82.5} 1002 L 195 1002 L 195 1068", "tidak", 220, 1002)
    t.rect(195, 1102, 200, 62, ["tugas terlambat /", "overdue"])

    # Ya tepat waktu -> gabung ke menyerahkan tugas
    t.path(f"M {cx + 82.5} 1002 L 455 1002 L 455 1152 L {cx} 1152", "ya", 455, 1068, arrow=False)
    t.path(f"M 195 1133 L 195 1152 L {cx} 1152", arrow=False)
    t.path(f"M {cx} 1152 L {cx} 1184")

    t.rect(cx, 1216, 255, 62, ["menyerahkan kompilasi berkas", "tugas ke guru"])
    t.path(f"M {cx} 1247 L {cx} 1278")

    # Aktivitas akhir tanpa SELESAI
    t.rect(cx, 1306, 255, 56, ["guru memeriksa kelengkapan", "& mencatat nilai secara manual"])

    t.verify()
    parts.extend(t.svg)
    parts.append("</svg>")

    svg_path = "docs_bab3/3.2_diagram_flowchart_manual.svg"
    png_path = "docs_bab3/3.2_diagram_flowchart_manual.png"
    dl_png = os.path.join(DOWNLOADS_DIR, "Flowchart_Manual_HD.png")
    with open(svg_path, "w", encoding="utf-8") as f:
        f.write("\n".join(parts))
    render_svg(svg_path, png_path, density=360)
    with open(png_path, "rb") as rf, open(dl_png, "wb") as wf:
        wf.write(rf.read())


# ==============================================================================
# 2. FLOWCHART SISTEM — DIPISAH PER ROLE: KIRI MURID, KANAN GURU (ZERO OVERLAP)
# ==============================================================================
def build_flowchart_sistem():
    W, H = 1940, 2350
    t = DiagramTracker("Flowchart_Sistem")
    parts = [
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">',
        fc_defs(),
        f'<rect width="{W}" height="{H}" fill="#FFFFFF"/>',
        # Container Kiri: MURID (Jadwal, Tugas & Kelas, Kelompok)
        '<rect x="35" y="30" width="1260" height="2290" rx="6" class="fc-group"/>',
        '<text x="485" y="58" class="fc-group-title">murid (jadwal, tugas kelas &amp; kelompok)</text>',
        # Container Kanan: GURU (Jadwal Mengajar, Ruang Kelas & Tugas Murid)
        '<rect x="1325" y="30" width="585" height="2290" rx="6" class="fc-group"/>',
        '<text x="1495" y="58" class="fc-group-title">guru (mengajar, kelas &amp; tugas)</text>',
    ]

    # ==========================================================================
    # PANEL KIRI: MURID (SISWA)
    # ==========================================================================
    ax = 490
    t.term(ax, 105, 130, 46, "mulai")
    t.path(f"M {ax} 128 L {ax} 158")
    t.rect(ax, 186, 230, 56, ["buka aplikasi jadwalstudio", "+ cek auto update OTA"])
    t.path(f"M {ax} 214 L {ax} 246")
    t.diamond(ax, 298, 164, 104, ["sesi token", "valid / login", "atau register?"])

    # Register & Login Murid
    t.path(f"M {ax - 82} 298 L 320 298 L 320 424", "register", 320, 355)
    t.io(320, 460, 118, 72, ["input nama,", "NIS, email", "& password"], skew=10)

    t.path(f"M {ax} 350 L {ax} 424", "login", ax, 382)
    t.io(ax, 460, 126, 72, ["input NIS", "atau email", "& password"], skew=10)

    t.path(f"M 320 496 L 320 535 L {ax} 535 L {ax} 565")
    t.path(f"M {ax} 496 L {ax} 565", arrow=False)

    t.rect(ax, 598, 240, 66, ["validasi akun & deteksi NIS", "murid (school_directory)", "+ sinkron jadwal SMKN 8"])

    # Validasi berhasil?
    t.diamond(690, 460, 134, 96, ["validasi", "berhasil?"])
    t.path(f"M {ax + 120} 598 L 690 598 L 690 508")

    # TIDAK -> error -> loop balik ke input login tanpa menembus kotak
    t.path("M 690 412 L 690 336", "tidak", 690, 372)
    t.rect(710, 305, 150, 62, ["tampil pesan error", "(NIS / sandi salah)"])
    t.path("M 635 305 L 600 305 L 600 395 L 515 395 L 515 424")

    # YA -> Dashboard Murid + BackgroundSyncService
    t.path("M 757 460 L 860 460 L 860 676", "ya", 808, 460)
    t.rect(860, 712, 250, 72, ["buka dashboard murid (progres %,", "status, overdue) & aktifkan", "BackgroundSyncService (getar brutal)"])

    # Arahkan ke Pilihan Menu Murid (cx = 495)
    mx = 495
    t.path(f"M 860 748 L 860 792 L {mx} 792 L {mx} 825")
    t.diamond(mx, 880, 190, 110, ["pilih menu murid:", "jadwal, tugas/kelas", "atau kelompok?"])

    # ---- CABANG MURID 1 (KIRI, jx = 215): JADWAL PELAJARAN ----
    jx = 215
    t.path(f"M {mx - 95} 880 L {jx} 880 L {jx} 975", "jadwal", 305, 880)
    t.io(jx, 1008, 164, 66, ["input mapel,", "hari, jam mulai", "& jam selesai"], skew=10)
    t.path(f"M {jx} 1041 L {jx} 1084")
    t.diamond(jx, 1132, 136, 96, ["validasi", "bentrok jam?"])

    # Bentrok -> error di (125, 1244) -> loop koridor luar x=50 ke tepi kiri input mapel
    t.path(f"M {jx - 68} 1132 L 125 1132 L 125 1215", "bentrok", 125, 1172)
    t.rect(125, 1244, 122, 58, ["tampil pesan error", "& tolak simpan"])
    t.path("M 64 1244 L 50 1244 L 50 1008 L 133 1008")

    # Aman -> jadwal tersimpan
    t.path(f"M {jx} 1180 L {jx} 1330", "aman", jx, 1265)
    t.rect(jx, 1362, 195, 64, ["jadwal tersimpan + pengingat", "15 menit sebelum mulai"])

    # ---- CABANG MURID 2 (TENGAH, tx = 495): TUGAS INDIVIDU & KELAS GURU ----
    tx = 495
    t.path(f"M {mx} 935 L {tx} 975", "tugas / kelas", tx, 954)
    t.rect(tx, 1008, 206, 66, ["gabung kode CLS / tambah tugas", "& pilih pengingat kustom", "(minggu / hari / jam / menit)"])
    t.path(f"M {tx} 1041 L {tx} 1085")
    t.rect(tx, 1118, 206, 66, ["kumpulkan / edit tugas kelas", "(bisa edit catatan tanpa wajib", "upload ulang file)"])
    t.path(f"M {tx} 1151 L {tx} 1196")
    t.rect(tx, 1228, 206, 64, ["terima notif luar aplikasi +", "getar brutal saat deadline /", "guru merilis tugas kelas baru"])

    # ---- CABANG MURID 3 (KANAN, kx = 890): KELOMPOK BELAJAR ----
    kx = 890
    t.path(f"M {mx + 95} 880 L {kx} 880 L {kx} 935", "kelompok", 740, 880)
    t.diamond(kx, 980, 152, 90, ["buat grup atau", "gabung link?"])

    # Gabung (Member) vs Buat (Owner)
    t.path(f"M {kx - 76} 980 L 755 980 L 755 1046", "gabung (member)", 755, 1012)
    t.rect(755, 1076, 175, 58, ["klik link / kode undangan", "dan masuk sebagai member"])

    t.path(f"M {kx + 76} 980 L 1065 980 L 1065 1046", "buat (owner)", 1065, 1012)
    t.io(1065, 1076, 192, 60, ["input nama kelompok,", "deskripsi & generate", "jadwalstudio://join/..."], skew=10)

    t.path(f"M 755 1105 L 755 1134 L {kx} 1134", arrow=False)
    t.path(f"M 1065 1106 L 1065 1134 L {kx} 1134", arrow=False)
    t.path(f"M {kx} 1134 L {kx} 1152")

    t.rect(kx, 1180, 276, 56, ["kelola anggota (opsi transfer owner", "ke anggota lain via RPC atomik)"])
    t.path(f"M {kx} 1208 L {kx} 1234")

    t.io(kx, 1268, 266, 68, ["ketua buat tugas kelompok &", "WAJIB pilih minimal 1 assignee", "(ketua bisa pilih diri sendiri)"], skew=10)
    t.path(f"M {kx} 1302 L {kx} 1321")

    t.diamond(kx, 1372, 200, 102, ["pengguna termasuk", "daftar yang", "ditugaskan?"])

    # Bukan assignee -> View-only / Warn / Note Ketua
    t.path(f"M {kx + 100} 1372 L 1122 1372 L 1122 1424", "tidak", 1055, 1372)
    t.rect(1122, 1462, 198, 74, ["mode lihat saja (view-only);", "khusus ketua bisa kirim Warn", "& edit/simpan Note Ketua"])

    # Ya assignee -> Slider 0-100% + upload bukti (berikan celah cukup untuk label "ya")
    t.path(f"M {kx} 1423 L {kx} 1458", "ya", kx, 1438)
    t.rect(kx, 1492, 224, 68, ["geser slider progres 0–100%", "(0% Belum, 1–99% In Progress,", "100% Selesai) + upload bukti"])
    t.path(f"M {kx} 1526 L {kx} 1560")

    t.diamond(kx, 1604, 162, 88, ["tekan simpan", "di progres", "100%?"])

    # Belum (0–99%) -> koridor KIRI TERLUAR x=635 ke log rapat
    t.path(f"M {kx - 81} 1604 L 725 1604 L 725 1656", "belum (0–99%)", 725, 1628)
    t.rect(725, 1688, 150, 62, ["progres % tersimpan,", "terlihat di tugas", "& dashboard"])

    # 100% -> Pending + Notif Ketua
    t.path(f"M {kx + 81} 1604 L 1088 1604 L 1088 1656", "ya (100%)", 1028, 1604)
    t.rect(1088, 1690, 224, 68, ["status tugas menjadi Pending", "+ kirim notifikasi getar brutal", "ke HP ketua kelompok"])
    t.path("M 1088 1724 L 1088 1762")

    # Ketua Review
    t.rect(1088, 1796, 228, 68, ["ketua buka review tugas, cek", "dokumentasi, & isi Note Ketua", "(anggota hanya bisa melihat)"])
    t.path("M 1088 1830 L 1088 1864")

    t.diamond(1088, 1910, 152, 92, ["keputusan", "review ketua:", "accept / deny?"])

    # ACCEPT -> Diterima + tombol Batal
    ax2 = 880
    t.path(f"M 1012 1910 L {ax2} 1910 L {ax2} 1966", "accept", 948, 1910)
    t.rect(ax2, 2000, 212, 68, ["status Diterima + notif ke", "anggota penyelesai tugas", "(ketua punya tombol Batal)"])
    t.path(f"M {ax2} 2034 L {ax2} 2064")
    t.diamond(ax2, 2106, 136, 84, ["ketua tekan", "tombol batal?"])

    # BATAL -> koridor DALAM x=718 (aman terpisah dari x=635) naik kembali ke Review Ketua
    t.path(f"M {ax2 - 68} 2106 L 718 2106 L 718 1796 L 974 1796", "ya -> pending", 718, 1950)

    # DENY -> Progres 0% -> loop lewat koridor KANAN TERLUAR x=1252 & celah y=1542 ke bawah Slider!
    t.path("M 1088 1956 L 1088 2004", "deny", 1088, 1978)
    t.rect(1088, 2038, 228, 68, ["status Ditolak, progres turun", "ke 0% + simpan Note Ketua", "+ notif perbaikan ke anggota"])
    t.path("M 1202 2038 L 1252 2038 L 1252 1542 L 945 1542 L 945 1526", "revisi 0%", 1252, 1785)

    # Catat Log Rapat (gunakan "tidak" dari tombol batal)
    t.path("M 650 1688 L 635 1688 L 635 2208 L 765 2208")
    t.path(f"M {ax2} 2148 L {ax2} 2176", "tidak", ax2, 2161)
    t.rect(ax2, 2208, 230, 64, ["catat notulensi rapat (group_logs)", "& auto-generate event kalender"])

    # Gabung 3 Cabang Murid -> Selesai Murid
    t.path(f"M {jx} 1394 L {jx} 2258 L 540 2258", arrow=False)
    t.path(f"M {tx} 1260 L {tx} 2258 L 540 2258", arrow=False)
    t.path(f"M {ax2} 2240 L {ax2} 2258 L 540 2258", arrow=False)
    t.path("M 540 2258 L 540 2274")
    t.term(540, 2296, 130, 42, "selesai")

    # ==========================================================================
    # PANEL KANAN: GURU (PENGAJAR)
    # ==========================================================================
    gx = 1525
    t.term(gx, 105, 130, 46, "mulai")
    t.path(f"M {gx} 128 L {gx} 158")
    t.rect(gx, 186, 230, 56, ["buka aplikasi jadwalstudio", "+ cek auto update OTA"])
    t.path(f"M {gx} 214 L {gx} 246")
    t.diamond(gx, 298, 164, 104, ["sesi token", "valid / login", "atau register?"])

    # Register & Login Guru
    t.path(f"M {gx - 82} 298 L 1385 298 L 1385 424", "register", 1385, 355)
    t.io(1385, 460, 114, 72, ["input nama,", "NIP, email", "& password"], skew=10)

    t.path(f"M {gx} 350 L {gx} 424", "login", gx, 382)
    t.io(gx, 460, 124, 72, ["input NIP", "atau email", "& password"], skew=10)

    t.path(f"M 1385 496 L 1385 535 L {gx} 535 L {gx} 565")
    t.path(f"M {gx} 496 L {gx} 565", arrow=False)

    t.rect(gx, 598, 240, 66, ["validasi akun & deteksi NIP", "guru (school_directory)", "+ sinkron jadwal ajar SMKN 8"])

    # Validasi berhasil?
    t.diamond(1715, 460, 130, 96, ["validasi", "berhasil?"])
    t.path(f"M {gx + 120} 598 L 1715 598 L 1715 508")

    # TIDAK -> error -> loop balik ke input login tanpa menembus kotak
    t.path("M 1715 412 L 1715 336", "tidak", 1715, 372)
    t.rect(1725, 305, 146, 62, ["tampil pesan error", "(NIP / sandi salah)"])
    t.path("M 1652 305 L 1630 305 L 1630 395 L 1550 395 L 1550 424")

    # YA -> Dashboard Guru + BackgroundSyncService
    dgx = 1605
    t.path("M 1780 460 L 1840 460 L 1840 712 L 1730 712", "ya", 1810, 460)
    t.rect(dgx, 712, 250, 72, ["buka dashboard guru (daftar kelas,", "ringkasan pengumpulan) & aktifkan", "BackgroundSyncService"])
    t.path(f"M {dgx} 748 L {dgx} 825")
    t.diamond(dgx, 880, 170, 110, ["pilih fitur guru:", "jadwal ajar atau", "ruang kelas?"])

    # ---- CABANG GURU 1 (KIRI, gjx = 1470): JADWAL MENGAJAR ----
    gjx = 1470
    t.path(f"M {dgx - 85} 880 L {gjx} 880 L {gjx} 975", "jadwal ajar", gjx, 926)
    t.io(gjx, 1008, 174, 66, ["kelola mapel &", "input jam mulai /", "jam selesai ajar"], skew=10)
    t.path(f"M {gjx} 1041 L {gjx} 1084")
    t.diamond(gjx, 1132, 138, 96, ["validasi", "bentrok jam?"])

    # Bentrok -> kotak error di 1382, loop luar x=1320 ke tepi kiri input (1383)
    t.path(f"M {gjx - 69} 1132 L 1382 1132 L 1382 1215", "bentrok", 1382, 1172)
    t.rect(1382, 1244, 104, 58, ["pesan error", "& tolak"])
    t.path("M 1330 1244 L 1320 1244 L 1320 1008 L 1383 1008")

    # Aman
    t.path(f"M {gjx} 1180 L {gjx} 1330", "aman", gjx, 1265)
    t.rect(gjx, 1362, 185, 64, ["jadwal mengajar tersimpan", "+ pengingat sebelum kelas"])

    # ---- CABANG GURU 2 (KANAN, gcx = 1750): RUANG KELAS & TUGAS MURID ----
    gcx = 1750
    t.path(f"M {dgx + 85} 880 L {gcx} 880 L {gcx} 975", "ruang kelas", gcx, 926)
    t.rect(gcx, 1008, 220, 64, ["buat ruang kelas baru &", "bagikan kode undangan CLS"])
    t.path(f"M {gcx} 1040 L {gcx} 1084")
    t.rect(gcx, 1118, 220, 64, ["lihat daftar murid bergabung", "& pilih menu tambah tugas kelas"])
    t.path(f"M {gcx} 1150 L {gcx} 1192")
    t.io(gcx, 1230, 206, 74, ["input judul tugas kelas,", "deadline, reminder &", "lampiran materi guru"], skew=10)
    t.path(f"M {gcx} 1267 L {gcx} 1310")
    t.rect(gcx, 1346, 226, 70, ["simpan classroom_tasks &", "kirim notif getar brutal ke", "perangkat semua murid kelas"])
    t.path(f"M {gcx} 1381 L {gcx} 1424")
    t.rect(gcx, 1458, 220, 64, ["pantau status pengumpulan", "murid pada detail kelas"])
    t.path(f"M {gcx} 1490 L {gcx} 1525")
    t.diamond(gcx, 1574, 156, 98, ["ada murid yang", "sudah kumpul", "tugas?"])

    # Belum ada -> langsung turun ke merge
    t.path(f"M {gcx - 78} 1574 L 1605 1574 L 1605 2258", "belum", 1605, 1650, arrow=False)
    # Ada -> unduh & buka file submission via FileProvider
    t.path(f"M {gcx} 1623 L {gcx} 1672", "ya", gcx, 1646)
    t.rect(gcx, 1708, 224, 70, ["unduh & buka file submission", "murid via FileProvider", "(classroom_downloads)"])

    # Gabung Cabang Guru -> Selesai Guru
    t.path(f"M {gjx} 1394 L {gjx} 2258 L {dgx} 2258", arrow=False)
    t.path(f"M {gcx} 1743 L {gcx} 2258 L {dgx} 2258", arrow=False)
    t.path(f"M {dgx} 2258 L {dgx} 2274")
    t.term(dgx, 2296, 130, 42, "selesai")

    t.verify()
    parts.extend(t.svg)
    parts.append("</svg>")

    svg_path = "docs_bab3/3.3_diagram_flowchart_sistem.svg"
    png_path = "docs_bab3/3.3_diagram_flowchart_sistem.png"
    dl_png = os.path.join(DOWNLOADS_DIR, "Flowchart_Sistem_HD.png")
    with open(svg_path, "w", encoding="utf-8") as f:
        f.write("\n".join(parts))
    render_svg(svg_path, png_path, density=260)
    with open(png_path, "rb") as rf, open(dl_png, "wb") as wf:
        wf.write(rf.read())


# ==============================================================================
# 3. CDM v1.2.8 — GAYA ERASER.IO KLASIK (ZERO PIERCING & ZERO LINE CROSSING)
# ==============================================================================
def build_cdm_v128():
    W, H = 3200, 2020
    BG = "#FFFDF7"
    HDR_BLUE = "#B3E0FF"
    BORDER = "#CBD5E1"
    GRID = "#E2E8F0"
    LINE_COL = "#475569"

    entities = {
        "USERS": {
            "x": 150, "y": 140, "w": 465,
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
            "x": 150, "y": 540, "w": 465,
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
            "x": 150, "y": 900, "w": 465,
            "title": "SUBJECTS",
            "fields": [
                ("uuid", "id", "PK", "ID mata pelajaran"),
                ("uuid", "user_id", "FK", "Pemilik mapel"),
                ("string", "name", "", "Nama mapel"),
            ],
        },
        "SCHEDULES": {
            "x": 150, "y": 1160, "w": 465,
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
            "x": 850, "y": 140, "w": 480,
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
            "x": 1520, "y": 140, "w": 460,
            "title": "CLASSROOM_MEMBERS",
            "fields": [
                ("uuid", "classroom_id", "FK", "Kelas guru"),
                ("uuid", "student_id", "FK", "Siswa bergabung"),
                ("datetime", "joined_at", "", "Waktu gabung"),
            ],
        },
        "CLASSROOM_TASKS": {
            "x": 850, "y": 470, "w": 480,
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
            "x": 1520, "y": 470, "w": 490,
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
            "x": 2150, "y": 140, "w": 415,
            "title": "GROUP_MEMBERS",
            "fields": [
                ("uuid", "group_id", "FK", "ID kelompok"),
                ("uuid", "user_id", "FK", "ID anggota"),
                ("enum", "role", "", "owner / member"),
                ("datetime", "joined_at", "", "Waktu gabung"),
            ],
        },
        "GROUPS": {
            "x": 2700, "y": 140, "w": 415,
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
            "x": 2675, "y": 550, "w": 440,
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
            "x": 850, "y": 960, "w": 570,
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
            "x": 1650, "y": 960, "w": 445,
            "title": "TASK_MEMBERS",
            "fields": [
                ("uuid", "task_id", "FK", "Tugas kelompok"),
                ("uuid", "user_id", "FK", "Assignee wajib (hak edit)"),
            ],
        },
        "TASK_WARNINGS": {
            "x": 1650, "y": 1210, "w": 465,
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
            "x": 850, "y": 1600, "w": 520,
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
            "x": 2645, "y": 1040, "w": 470,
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

    connectors = [
        # USERS -> SCHOOL_DIRECTORY
        {"d": "M 382 420 L 382 540", "end": "many-zero", "lbl": "verifikasi NIS/NIP", "lx": 382, "ly": 480},
        # USERS -> SUBJECTS
        {"d": "M 150 320 L 88 320 L 88 972 L 150 972", "end": "many-zero", "lbl": "memiliki mapel", "lx": 88, "ly": 730},
        # USERS -> SCHEDULES
        {"d": "M 150 270 L 45 270 L 45 1300 L 150 1300", "end": "many-zero", "lbl": "membuat jadwal", "lx": 45, "ly": 1085},
        # SUBJECTS -> SCHEDULES
        {"d": "M 382 1044 L 382 1160", "end": "many-zero", "lbl": "dijadwalkan", "lx": 382, "ly": 1102},
        # USERS -> CLASSROOMS
        {"d": "M 615 230 L 850 230", "end": "many-zero", "lbl": "guru buat kelas", "lx": 732, "ly": 230},
        # CLASSROOMS -> CLASSROOM_MEMBERS
        {"d": "M 1330 212 L 1520 212", "end": "many-zero", "lbl": "beranggotakan", "lx": 1425, "ly": 212},
        # CLASSROOMS -> CLASSROOM_TASKS
        {"d": "M 1090 352 L 1090 470", "end": "many-zero", "lbl": "memuat tugas kelas", "lx": 1090, "ly": 411},
        # CLASSROOM_TASKS -> CLASSROOM_SUBMISSIONS
        {"d": "M 1330 610 L 1520 610", "end": "many-zero", "lbl": "dikumpulkan siswa", "lx": 1425, "ly": 610},
        # USERS -> GROUP_MEMBERS (corridor y=86)
        {"d": "M 615 180 L 690 180 L 690 86 L 2357 86 L 2357 140", "end": "many-zero", "lbl": "bergabung kelompok", "lx": 1520, "ly": 86},
        # USERS -> GROUPS (corridor y=46)
        {"d": "M 615 160 L 655 160 L 655 46 L 2907 46 L 2907 140", "end": "many-zero", "lbl": "membentuk (owner)", "lx": 1780, "ly": 46},
        # GROUPS -> GROUP_MEMBERS
        {"d": "M 2700 215 L 2565 215", "end": "many-one", "lbl": "memiliki", "lx": 2632, "ly": 215},
        # GROUPS -> LOGS
        {"d": "M 2907 352 L 2907 550", "end": "many-zero", "lbl": "mencatat rapat", "lx": 2907, "ly": 451},
        # GROUPS -> TASKS (lewat BAWAH GROUP_MEMBERS y=420 lalu turun x=2330 ke celah y=1140 antara TASK_MEMBERS & TASK_WARNINGS!)
        {"d": "M 2755 352 L 2755 420 L 2330 420 L 2330 1140 L 1420 1140", "end": "many-zero", "lbl": "memuat tugas kelompok", "lx": 2330, "ly": 780},
        # USERS -> TASKS (kanal kanan x=765, masuk y=1020)
        {"d": "M 615 340 L 765 340 L 765 1020 L 850 1020", "end": "many-zero", "lbl": "membuat tugas", "lx": 765, "ly": 680},
        # SUBJECTS -> TASKS (kanal kiri x=695, masuk y=1110) — zero crossing dengan x=765!
        {"d": "M 615 972 L 695 972 L 695 1110 L 850 1110", "end": "many-zero", "lbl": "mapel tugas", "lx": 772, "ly": 1110},
        # TASKS -> TASK_MEMBERS
        {"d": "M 1420 1015 L 1650 1015", "end": "many-one", "lbl": "wajib ditugaskan", "lx": 1535, "ly": 1015},
        # TASKS -> TASK_WARNINGS
        {"d": "M 1420 1320 L 1650 1320", "end": "many-zero", "lbl": "peringatan (warn)", "lx": 1535, "ly": 1320},
        # TASKS -> ATTACHMENTS
        {"d": "M 1110 1444 L 1110 1600", "end": "many-zero", "lbl": "dokumentasi bukti", "lx": 1110, "ly": 1522},
    ]

    shape_polys = [
        (key, [(e["x"], e["y"]), (e["x"] + e["w"], e["y"]), (e["x"] + e["w"], e["y"] + box_h(e)), (e["x"], e["y"] + box_h(e))])
        for key, e in entities.items()
    ]
    label_boxes = []
    for c in connectors:
        pw = len(c["lbl"]) * 6.4 + 12
        label_boxes.append((c["lbl"], (c["lx"] - pw / 2, c["ly"] - 9, c["lx"] + pw / 2, c["ly"] + 8)))
    verify_diagram_geometry("CDM_v1.2.8", shape_polys, [c["d"] for c in connectors], label_boxes)

    # Marker Crow's Foot murni di LUAR garis tepi tabel (refX=0 di start -> semua garis simbol keluar; refX=20 di end -> ujung kaki pas di tepi!)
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
    <marker id="one-bar" viewBox="0 0 14 14" refX="0" refY="7" markerWidth="12" markerHeight="12" orient="auto">
      <line x1="6" y1="1.5" x2="6" y2="12.5" stroke="{LINE_COL}" stroke-width="1.6"/>
      <line x1="10" y1="1.5" x2="10" y2="12.5" stroke="{LINE_COL}" stroke-width="1.6"/>
    </marker>
    <marker id="many-zero" viewBox="0 0 22 14" refX="20" refY="7" markerWidth="18" markerHeight="12" orient="auto">
      <circle cx="5" cy="7" r="3.4" fill="{BG}" stroke="{LINE_COL}" stroke-width="1.4"/>
      <path d="M 9.5 7 L 20 1.5 M 9.5 7 L 20 7 M 9.5 7 L 20 12.5" stroke="{LINE_COL}" stroke-width="1.5" fill="none"/>
    </marker>
    <marker id="many-one" viewBox="0 0 22 14" refX="20" refY="7" markerWidth="18" markerHeight="12" orient="auto">
      <line x1="6" y1="1.5" x2="6" y2="12.5" stroke="{LINE_COL}" stroke-width="1.5"/>
      <path d="M 8.5 7 L 20 1.5 M 8.5 7 L 20 7 M 8.5 7 L 20 12.5" stroke="{LINE_COL}" stroke-width="1.5" fill="none"/>
    </marker>
    <filter id="card-shadow" x="-3%" y="-3%" width="106%" height="106%">
      <feDropShadow dx="0" dy="2" stdDeviation="3" flood-color="#0F172A" flood-opacity="0.06"/>
    </filter>
  </defs>''',
        f'<rect width="{W}" height="{H}" fill="{BG}"/>',
    ]

    # Render tabel entitas
    for ent in entities.values():
        x, y, w = ent["x"], ent["y"], ent["w"]
        fields = ent["fields"]
        h = box_h(ent)
        c1 = round(w * 0.17)
        c2 = round(w * 0.50)
        c3 = round(w * 0.61)

        svg.append(f'<g transform="translate({x}, {y})" filter="url(#card-shadow)">')
        svg.append(f'<rect width="{w}" height="{h}" rx="6" fill="#FFFFFF" stroke="{BORDER}" stroke-width="1.3"/>')
        svg.append(
            f'<path d="M 0 6 Q 0 0 6 0 L {w - 6} 0 Q {w} 0 {w} 6 L {w} {hdr_h} L 0 {hdr_h} Z" fill="{HDR_BLUE}" stroke="{BORDER}" stroke-width="1.1"/>'
        )
        svg.append(f'<text x="{w / 2}" y="26" class="t-hdr">{html.escape(ent["title"])}</text>')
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

    # Render garis relasi SETELAH tabel karena semua sudah diverifikasi 100% di luar kotak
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
    render_svg(repo_svg, repo_png, dl_pdf, density=240)

    for src, dst in [(repo_svg, dl_svg), (repo_png, dl_png), (repo_png, dl_hd)]:
        if os.path.exists(src):
            with open(src, "rb") as rf, open(dst, "wb") as wf:
                wf.write(rf.read())
            print(f"Copied -> {dst}")


if __name__ == "__main__":
    build_flowchart_manual()
    build_flowchart_sistem()
    build_cdm_v128()
    print("All clean classic-style diagrams generated and mathematically verified!")
