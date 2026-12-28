#!/bin/sh
#
# Deploy website source files to the Pi web root.
# Run this locally after pushing new website code.

set -e

PI="raspi"
WEB_DIR="/var/www/sapio-website"
WEBSITE_DIR="$(dirname "$0")"

SOURCE_FILES="
    index.html
    app.html
    app.js
    app-page.js
    history-panel.js
    core.js
    i18n.js
    share.js
    style.css
    fonts.css
    favicon.ico
    favicon-16x16.png
    favicon-32x32.png
    apple-touch-icon.png
    icon.png
    preview-icon.png
    og-image.png
    openapi.yaml
"

for f in $SOURCE_FILES; do
    src="$WEBSITE_DIR/$f"
    if [ -f "$src" ]; then
        scp -q "$src" "$PI:$WEB_DIR/$f"
    fi

done

# Self-hosted webfonts - a directory, so it needs its own copy step.
ssh "$PI" "mkdir -p $WEB_DIR/fonts"
scp -q "$WEBSITE_DIR"/fonts/*.woff2 "$PI:$WEB_DIR/fonts/"

# API reference. Redoc is served from here rather than from a CDN, so the page
# stays as free of third parties as the rest of the site.
ssh "$PI" "mkdir -p $WEB_DIR/api-docs"
scp -q "$WEBSITE_DIR"/api-docs/index.html "$WEBSITE_DIR"/api-docs/redoc.standalone.js \
    "$WEBSITE_DIR"/api-docs/logo-mini.svg "$PI:$WEB_DIR/api-docs/"

# README badges for app developers.
ssh "$PI" "mkdir -p $WEB_DIR/badge"
scp -q "$WEBSITE_DIR"/badge/*.svg "$PI:$WEB_DIR/badge/"

scp -q "$WEBSITE_DIR/tools/refresh.py" "$PI:~/Sapio/website/tools/refresh.py"
scp -q "$WEBSITE_DIR/tools/i18n_extract.py" "$PI:~/Sapio/website/tools/i18n_extract.py"

# Deploying overwrites index.html and app.html, which are both the templates
# *and* the generated output. Without regenerating, the English home page loses
# its baked-in counters and every per-app page keeps the previous template.
echo "Regenerating pages..."
ssh "$PI" "sh ~/Sapio/website/regenerate.sh" | tail -2

echo "Deploy OK"
