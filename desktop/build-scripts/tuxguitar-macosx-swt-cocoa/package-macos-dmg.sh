#!/bin/bash
# Assemble, code-sign, and package a native macOS .app + drag-install .dmg
# for TuxGuitar Haoke Optimized Edition (arm64 or x64).
set -euo pipefail

if [ "$#" -lt 5 ]; then
  echo "Usage: $0 <arch:arm64|x64> <mvn_app_dir> <jre_home_dir> <out_dmg> <vol_name> [sign_identity]" >&2
  exit 1
fi

ARCH="$1"
MVN_APP="$2"
JRE_HOME="$3"
OUT_DMG="$4"
VOL_NAME="$5"
SIGN_ID="${6:--}"

case "$ARCH" in
  arm64) CLANG_ARCH="arm64"; EXPECTED_JAVA_ARCH="arm64" ;;
  x64)   CLANG_ARCH="x86_64"; EXPECTED_JAVA_ARCH="x86_64" ;;
  *) echo "Unsupported arch: $ARCH (expected arm64 or x64)" >&2; exit 1 ;;
esac

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
LAUNCHER_SRC="${SCRIPT_DIR}/../common-resources/common-macosx/native-launcher/tuxguitar_macos_launcher.c"
APP_NAME="塔克斯吉他谱编辑器.app"

STAGE_DIR="$(mktemp -d "/tmp/tg_dmg_stage_${ARCH}.XXXXXX")"
trap 'rm -rf "$STAGE_DIR"' EXIT

APP="${STAGE_DIR}/${APP_NAME}"
JRE_BUNDLE="${APP}/Contents/PlugIns/temurin-21.jre"

mkdir -p "${APP}/Contents/MacOS" "${APP}/Contents/Resources/app" "${JRE_BUNDLE}/Contents/MacOS"

cp "${MVN_APP}/Contents/Info.plist" "${APP}/Contents/Info.plist"
cp -R "${MVN_APP}/Contents/Resources/"* "${APP}/Contents/Resources/"

cp -R "${MVN_APP}/Contents/MacOS/lib" "${APP}/Contents/Resources/app/lib"
cp -R "${MVN_APP}/Contents/MacOS/share" "${APP}/Contents/Resources/app/share"
cp -R "${MVN_APP}/Contents/MacOS/dist" "${APP}/Contents/Resources/app/dist"
cp -R "${MVN_APP}/Contents/MacOS/doc" "${APP}/Contents/Resources/app/doc"
rm -rf "${APP}/Contents/Resources/app/doc/design" "${APP}/Contents/Resources/app/doc/HAOKE_HANDOFF.json"

# Copy Temurin JRE preserving symlinks & permissions
cp -a "${JRE_HOME}" "${JRE_BUNDLE}/Contents/Home"
cp -a "${JRE_BUNDLE}/Contents/Home/lib/libjli.dylib" "${JRE_BUNDLE}/Contents/MacOS/libjli.dylib"

# Verify JRE & SWT architecture match strictly
JAVA_FILE_OUT="$(file "${JRE_BUNDLE}/Contents/Home/bin/java")"
echo "[${ARCH}] JRE binary: ${JAVA_FILE_OUT}"
echo "${JAVA_FILE_OUT}" | grep -q "${EXPECTED_JAVA_ARCH}" || {
  echo "ERROR: JRE architecture mismatch for ${ARCH}: ${JAVA_FILE_OUT}" >&2
  exit 1
}

SWT_TMP="$(mktemp -d "/tmp/tg_swt_chk_${ARCH}.XXXXXX")"
unzip -q -o "${APP}/Contents/Resources/app/lib/swt.jar" "*.jnilib" -d "${SWT_TMP}"
SWT_FILE_OUT="$(file "${SWT_TMP}"/libswt-cocoa-*.jnilib)"
rm -rf "${SWT_TMP}"
echo "[${ARCH}] SWT jnilib: ${SWT_FILE_OUT}"
echo "${SWT_FILE_OUT}" | grep -q "${EXPECTED_JAVA_ARCH}" || {
  echo "ERROR: SWT jnilib architecture mismatch for ${ARCH}: ${SWT_FILE_OUT}" >&2
  exit 1
}

JRE_VER="$(grep '^JAVA_VERSION=' "${JRE_BUNDLE}/Contents/Home/release" | cut -d'"' -f2 || echo '21')"
cat <<EOF > "${JRE_BUNDLE}/Contents/Info.plist"
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
        <key>CFBundleDevelopmentRegion</key>
        <string>English</string>
        <key>CFBundleExecutable</key>
        <string>libjli.dylib</string>
        <key>CFBundleGetInfoString</key>
        <string>Eclipse Temurin JRE ${JRE_VER}</string>
        <key>CFBundleIdentifier</key>
        <string>net.adoptium.temurin.jre21</string>
        <key>CFBundleInfoDictionaryVersion</key>
        <string>7.0</string>
        <key>CFBundleName</key>
        <string>Eclipse Temurin 21</string>
        <key>CFBundlePackageType</key>
        <string>BNDL</string>
        <key>CFBundleShortVersionString</key>
        <string>${JRE_VER}</string>
        <key>CFBundleSignature</key>
        <string>????</string>
        <key>CFBundleVersion</key>
        <string>${JRE_VER}</string>
</dict>
</plist>
EOF

# Compile thin Mach-O native launcher for target architecture
clang -O2 -arch "${CLANG_ARCH}" -mmacosx-version-min=11.0 -framework CoreFoundation \
  "${LAUNCHER_SRC}" -o "${APP}/Contents/MacOS/TuxGuitar"
chmod 0755 "${APP}/Contents/MacOS/TuxGuitar"

LAUNCHER_FILE_OUT="$(file "${APP}/Contents/MacOS/TuxGuitar")"
echo "[${ARCH}] Launcher binary: ${LAUNCHER_FILE_OUT}"
echo "${LAUNCHER_FILE_OUT}" | grep -q "${EXPECTED_JAVA_ARCH}" || {
  echo "ERROR: Launcher architecture mismatch for ${ARCH}: ${LAUNCHER_FILE_OUT}" >&2
  exit 1
}

# Point Info.plist CFBundleExecutable to native launcher and lint
plutil -replace CFBundleExecutable -string "TuxGuitar" "${APP}/Contents/Info.plist"
plutil -lint "${APP}/Contents/Info.plist"
plutil -lint "${JRE_BUNDLE}/Contents/Info.plist"

# Ensure POSIX permissions and clean xattrs
chmod -R u+w "${APP}"
chmod 0755 "${JRE_BUNDLE}/Contents/Home/bin/"*
if [ -f "${JRE_BUNDLE}/Contents/Home/lib/jspawnhelper" ]; then
  chmod 0755 "${JRE_BUNDLE}/Contents/Home/lib/jspawnhelper"
fi
find "${APP}" -name ".DS_Store" -delete
xattr -cr "${APP}"

# Bottom-up code signing (inner dylibs/so/jnilib -> JRE executables -> JRE bundle -> outer .app)
echo "[${ARCH}] Code-signing with identity '${SIGN_ID}'..."
find "${JRE_BUNDLE}/Contents/Home" -type f \( -name "*.dylib" -o -name "*.so" -o -name "*.jnilib" \) -print0 | \
  while IFS= read -r -d '' f; do
    codesign --force --sign "${SIGN_ID}" "$f"
  done
find "${JRE_BUNDLE}/Contents/Home/bin" -type f -print0 | \
  while IFS= read -r -d '' f; do
    codesign --force --sign "${SIGN_ID}" "$f"
  done
if [ -f "${JRE_BUNDLE}/Contents/Home/lib/jspawnhelper" ]; then
  codesign --force --sign "${SIGN_ID}" "${JRE_BUNDLE}/Contents/Home/lib/jspawnhelper"
fi
codesign --force --sign "${SIGN_ID}" "${JRE_BUNDLE}/Contents/MacOS/libjli.dylib"
codesign --force --sign "${SIGN_ID}" "${JRE_BUNDLE}"
codesign --force --sign "${SIGN_ID}" "${APP}"

echo "[${ARCH}] Verifying deep strict signature..."
codesign --verify --deep --strict --verbose=4 "${APP}"
codesign -dvv "${APP}" 2>&1

# Create /Applications drag-install symlink
ln -s /Applications "${STAGE_DIR}/Applications"

# Package compressed UDZO DMG and verify integrity
rm -f "${OUT_DMG}"
mkdir -p "$(dirname "${OUT_DMG}")"
echo "[${ARCH}] Creating DMG: ${OUT_DMG}"
hdiutil create -volname "${VOL_NAME}" -srcfolder "${STAGE_DIR}" -ov -format UDZO -imagekey zlib-level=9 "${OUT_DMG}"
hdiutil verify "${OUT_DMG}"
shasum -a 256 "${OUT_DMG}"
