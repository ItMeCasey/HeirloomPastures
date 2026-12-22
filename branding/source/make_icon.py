"""Writes branding/icon/ (every size and icon.svg) from the approved icon in branding/source/icon.png.

The icon itself is drawn by the series scripts in HeirloomOrchards/branding/series.
"""
import base64
from pathlib import Path

from PIL import Image

SOURCE = Path(__file__).resolve().parent
OUT = SOURCE.parent / "icon"


def main():
    OUT.mkdir(exist_ok=True)
    art = Image.open(SOURCE / "icon.png").convert("RGBA")
    for size in (32, 128, 256, 512, 1024):
        how = Image.NEAREST if size >= art.width else Image.LANCZOS
        art.resize((size, size), how).save(OUT / f"icon_{size}.png")
    data = base64.b64encode((OUT / "icon_512.png").read_bytes()).decode()
    (OUT / "icon.svg").write_text(
        '<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">'
        f'<image width="512" height="512" href="data:image/png;base64,{data}"/></svg>\n',
        encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
