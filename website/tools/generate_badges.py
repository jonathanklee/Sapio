#!/usr/bin/env python3
"""Write the Sapio badges that app developers embed in their README to website/badge/.

    python3 tools/generate_badges.py

Text widths are measured with Liberation Sans (Arial metrics) and pinned with
textLength, so a badge looks the same whatever font the viewer falls back to.
"""

import re
from dataclasses import dataclass
from html import escape
from pathlib import Path

from PIL import ImageFont

WEBSITE_DIR = Path(__file__).resolve().parent.parent
OUTPUT_DIR = WEBSITE_DIR / "badge"
LAUNCHER_ICON = WEBSITE_DIR.parent / "app/src/main/res/drawable/ic_launcher_foreground.xml"

REGULAR_FONT = "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf"
BOLD_FONT = "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"
FONT_FAMILY = "Roboto,'Helvetica Neue',Arial,'Liberation Sans',sans-serif"

CAPTION = "Rated Perfect on Sapio"
CLAIM = "Works without Google"
TITLE = f"{CLAIM}, rated Perfect on Sapio"

HEIGHT = 80
INSET = 6
MARGIN = 14 + INSET
ICON_X = 10
ICON_Y = 8
ICON_SIZE = 64
TEXT_X = 82
DOT_RADIUS = 4
DOT_COLOR = "#4CAF50"
CAPTION_X = TEXT_X + 2 * DOT_RADIUS + 5
CAPTION_Y = 34
CAPTION_FONT_SIZE = 13
CLAIM_Y = 58
CLAIM_FONT_SIZE = 22


@dataclass(frozen=True)
class Theme:
    background: str
    foreground: str
    border: str


THEMES = {
    "dark": Theme(background="#16181D", foreground="#FFFFFF", border="#A6A6A6"),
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
    width = badge_width()
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{HEIGHT}" viewBox="0 0 {width} {HEIGHT}" role="img" aria-label="{escape(TITLE)}">
  <title>{escape(TITLE)}</title>
  <rect x="{INSET}" y="{INSET}" width="{width - 2 * INSET}" height="{HEIGHT - 2 * INSET}" rx="10"
        fill="{theme.background}" stroke="{theme.border}" stroke-width="1.5"/>
  <svg x="{ICON_X}" y="{ICON_Y}" width="{ICON_SIZE}" height="{ICON_SIZE}" viewBox="16 16 76 76">{brain}</svg>
  <circle cx="{TEXT_X + DOT_RADIUS}" cy="{CAPTION_Y - 4.5}" r="{DOT_RADIUS}" fill="{DOT_COLOR}"/>
  <g font-family="{FONT_FAMILY}" fill="{theme.foreground}">
    <text x="{CAPTION_X}" y="{CAPTION_Y}" font-size="{CAPTION_FONT_SIZE}" fill-opacity=".8"
          textLength="{caption_width}" lengthAdjust="spacingAndGlyphs">{CAPTION}</text>
    <text x="{TEXT_X}" y="{CLAIM_Y}" font-size="{CLAIM_FONT_SIZE}" font-weight="bold"
          textLength="{claim_width}" lengthAdjust="spacingAndGlyphs">{CLAIM}</text>
  </g>
</svg>
"""


def badge_width():
    caption_width = text_width(CAPTION, CAPTION_FONT_SIZE)
    claim_width = text_width(CLAIM, CLAIM_FONT_SIZE, bold=True)
    return max(CAPTION_X + caption_width, TEXT_X + claim_width) + MARGIN


def text_width(text, size, bold=False):
    font = ImageFont.truetype(BOLD_FONT if bold else REGULAR_FONT, size)
    return round(font.getlength(text))


if __name__ == "__main__":
    main()
