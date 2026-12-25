#!/bin/sh
set -e
[ -d web ] || flutter create --platforms=web --project-name splitmate .
flutter pub get
flutter build web
node dev-proxy.cjs
