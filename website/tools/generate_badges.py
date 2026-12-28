#!/usr/bin/env python3
"""Write the Sapio badges that app developers embed in their README to website/badge/.

    python3 tools/generate_badges.py

Text widths are measured with DejaVu Sans and pinned with textLength, so a
badge looks the same whatever font the viewer falls back to.
"""

import re
from dataclasses import dataclass
from html import escape
from pathlib import Path

from PIL import ImageFont

WEBSITE_DIR = Path(__file__).resolve().parent.parent
OUTPUT_DIR = WEBSITE_DIR / "badge"
LAUNCHER_ICON = WEBSITE_DIR.parent / "app/src/main/res/drawable/ic_launcher_foreground.xml"

REGULAR_FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
BOLD_FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
FONT_FAMILY = "Verdana,Geneva,'DejaVu Sans',sans-serif"

CAPTION = "CHECKED ON SAPIO"
CLAIM = "Works without Google"
TITLE = f"{CLAIM}, checked on Sapio"

HEIGHT = 80
INSET = 6
MARGIN = 14 + INSET
ICON_X = 18
ICON_Y = 16
ICON_SIZE = 48
ICON_BACKGROUND = "#212121"
DOT_X = 81
DOT_Y = 51
DOT_RADIUS = 5
DOT_COLOR = "#4CAF50"
TEXT_X = DOT_X + DOT_RADIUS + 7
CAPTION_FONT_SIZE = 10
CLAIM_FONT_SIZE = 18


@dataclass(frozen=True)
class Theme:
    background: str
    foreground: str
    border: str


THEMES = {
    "dark": Theme(background="#000000", foreground="#FFFFFF", border="#A6A6A6"),
    "light": Theme(background="#FFFFFF", foreground="#1A1D21", border="#1A1D21"),
}


def main():
    OUTPUT_DIR.mkdir(exist_ok=True)
    brain = read_brain_paths()
    for theme_name, theme in THEMES.items():
        svg = works_without_google_badge(brain, theme)
        (OUTPUT_DIR / f"works-without-google-{theme_name}.svg").write_text(svg, encoding="utf-8")


def read_brain_paths():
    drawable = LAUNCHER_ICON.read_text()
    paths = re.findall(r'pathData="([^"]+)"\s+android:fillColor="([^"]+)"', drawable)
    return "".join(f'<path d="{data}" fill="{color}"/>' for data, color in paths)


def works_without_google_badge(brain, theme):
    caption_width = text_width(CAPTION, CAPTION_FONT_SIZE)
    claim_width = text_width(CLAIM, CLAIM_FONT_SIZE, bold=True)
    width = TEXT_X + max(caption_width, claim_width) + MARGIN
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{HEIGHT}" viewBox="0 0 {width} {HEIGHT}" role="img" aria-label="{escape(TITLE)}">
  <title>{escape(TITLE)}</title>
  <rect x="{INSET}" y="{INSET}" width="{width - 2 * INSET}" height="{HEIGHT - 2 * INSET}" rx="10"
        fill="{theme.background}" stroke="{theme.border}" stroke-width="1.5"/>
  <rect x="{ICON_X}" y="{ICON_Y}" width="{ICON_SIZE}" height="{ICON_SIZE}" rx="11" fill="{ICON_BACKGROUND}"/>
  <svg x="{ICON_X}" y="{ICON_Y}" width="{ICON_SIZE}" height="{ICON_SIZE}" viewBox="16 16 76 76">{brain}</svg>
  <circle cx="{DOT_X}" cy="{DOT_Y}" r="{DOT_RADIUS}" fill="{DOT_COLOR}"/>
  <g font-family="{FONT_FAMILY}" fill="{theme.foreground}">
    <text x="{TEXT_X}" y="34" font-size="{CAPTION_FONT_SIZE}" fill-opacity=".7"
          textLength="{caption_width}" lengthAdjust="spacingAndGlyphs">{CAPTION}</text>
    <text x="{TEXT_X}" y="57" font-size="{CLAIM_FONT_SIZE}" font-weight="bold"
          textLength="{claim_width}" lengthAdjust="spacingAndGlyphs">{CLAIM}</text>
  </g>
</svg>
"""


def text_width(text, size, bold=False):
    font = ImageFont.truetype(BOLD_FONT if bold else REGULAR_FONT, size)
    return round(font.getlength(text))


if __name__ == "__main__":
    main()
