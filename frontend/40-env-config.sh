#!/bin/sh
set -eu

API_URL="${API_BASE_URL:-/api}"

cat <<EOF > /usr/share/nginx/html/env-config.js
window.__CAMPUSONE_CONFIG__ = {
  API_BASE_URL: "${API_URL}"
};
EOF
