import subprocess
import os

def run_magick(svg_path, png_path, density=150):
    cmd = ["magick", "-density", str(density), svg_path, png_path]
    res = subprocess.run(cmd, capture_output=True, text=True)
    if res.returncode != 0:
        # fallback to convert
        cmd = ["convert", "-density", str(density), svg_path, png_path]
        res = subprocess.run(cmd, capture_output=True, text=True)
    print(f"Rendered {png_path}: code {res.returncode}")

print("Script framework ready")
