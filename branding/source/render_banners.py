"""Copies this mod's banner and section headers from the series art into branding/banners/.

The art is drawn by HeirloomOrchards/branding/series (make_series.py and make_pages.py); run those first
after a design change. The Orchards repository must be checked out beside this one.
"""
import shutil
from pathlib import Path

BRANDING = Path(__file__).resolve().parents[1]
SERIES = BRANDING.parents[1] / "HeirloomOrchards" / "branding" / "pastures"


def main():
    out = BRANDING / "banners"
    out.mkdir(exist_ok=True)
    shutil.copy2(SERIES / "banner.png", out / "banner.png")
    for header in (SERIES / "headers").glob("h_*.png"):
        shutil.copy2(header, out / header.name)
    shutil.copy2(SERIES / "icon.png", BRANDING / "source" / "icon.png")


if __name__ == "__main__":
    main()
