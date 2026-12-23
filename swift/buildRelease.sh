#!/bin/sh
# Builds the macOS release disk image of the Swift version into swift/dist/.
#
#   ./buildRelease.sh                 ad hoc signed (users must use "Open Anyway")
#   SIGN_IDENTITY="Developer ID Application: Name (TEAMID)" ./buildRelease.sh
#                                     signed with that identity
#   ... NOTARY_PROFILE=name           also notarize and staple, using the keychain profile
#                                     made with "xcrun notarytool store-credentials"

set -e
cd "$(dirname "$0")"
PROJECT="Supersonic Cone Project/Supersonic Cone.xcodeproj"
VERSION=$(sed -n 's/.*"MARKETING_VERSION": "\(.*\)".*/\1/p' "$PROJECT/project.xcproj" | head -1)
IDENTITY=${SIGN_IDENTITY:--}
OUT=dist
APP="$OUT/Supersonic Cone.app"
STAGE="$OUT/SupersonicCone_MacOS"
DMG="$OUT/SupersonicCone_${VERSION}_MacOS.dmg"

rm -rf "$OUT/build" "$APP" "$STAGE" "$DMG"
mkdir -p "$OUT"

# The build needs a clean environment (conda sets LD, CC and CXX).
env -i HOME="$HOME" PATH=/usr/bin:/bin:/usr/sbin:/sbin xcodebuild \
    -project "$PROJECT" \
    -scheme "Supersonic Cone" -configuration Release \
    -destination 'platform=macOS' -derivedDataPath "$OUT/build" \
    CODE_SIGN_IDENTITY="$IDENTITY" CODE_SIGN_STYLE=Manual DEVELOPMENT_TEAM= \
    OTHER_CODE_SIGN_FLAGS="--timestamp" \
    build
cp -R "$OUT/build/Build/Products/Release/Supersonic Cone.app" "$APP"

# Disk image: the app, a link to Applications, the readme and the license.
mkdir -p "$STAGE/Licenses"
cp -R "$APP" "$STAGE/"
ln -s /Applications "$STAGE/Applications"
cp ../java/README.txt "$STAGE/"
cp ../LICENSE "$STAGE/Licenses/GPL_license.txt"
../scripts/makeDmg.sh "$STAGE" "Supersonic Cone" "$DMG" "Supersonic Cone.app"
if [ "$IDENTITY" != "-" ]; then
    codesign --force --sign "$IDENTITY" --timestamp "$DMG"
fi
if [ -n "$NOTARY_PROFILE" ]; then
    xcrun notarytool submit "$DMG" --keychain-profile "$NOTARY_PROFILE" --wait
    xcrun stapler staple "$DMG"
fi
echo "Built $DMG"
