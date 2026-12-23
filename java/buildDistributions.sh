#!/bin/sh
# Script used to collect together and archive the various distributions.
# Run it from the java folder after "ant install".

# The MacOS distribution can only be created on a MacOS platform
# but this can be commented out for running this on other platforms.

# The Source distribution is made from the whole Git repository at HEAD, so
# commit your changes first.  The Java runtime bundled into the MacOS application
# is left out of it (see the README).
#
# The MacOS disk image of the Swift version is built by ../swift/buildRelease.sh.
#
# Optional environment variables for the Java MacOS disk image:
#   SIGN_IDENTITY   Developer ID Application identity (default: keep ad hoc signature)
#   NOTARY_PROFILE  notarytool keychain profile; notarize and staple the image

# Version number, from build.xml.
VERSION=$(sed -n 's/.*name="version" value="\([^"]*\)".*/\1/p' build.xml | head -1)

# Folder holding the original developer's third-party sources.
MYJAVALIB=../../MyJavaLib

# Build the windows distribution.
DEST_FILE_PFX="SupersonicCone_${VERSION}_Windows"
DEST_DIR="dist/$DEST_FILE_PFX"
rm -rf "$DEST_DIR"
mkdir -p "$DEST_DIR/Licenses"
cp Licenses/*.* "$DEST_DIR/Licenses/."
cp dist/SupersonicCone.jar "$DEST_DIR/."
cp README.txt "$DEST_DIR/."
fold -s "$DEST_DIR/README.txt" > "$DEST_DIR/tmp.txt"
unix2dos -n "$DEST_DIR/tmp.txt" "$DEST_DIR/README.txt"
rm "$DEST_DIR/tmp.txt"
(cd dist && rm -f "$DEST_FILE_PFX.zip" && zip -9 -l -r "$DEST_FILE_PFX.zip" "$DEST_FILE_PFX")

# Build the Linux distribution.
DEST_FILE_PFX="SupersonicCone_${VERSION}_Linux_and_Others"
DEST_DIR="dist/$DEST_FILE_PFX"
rm -rf "$DEST_DIR"
mkdir -p "$DEST_DIR/Licenses"
cp Licenses/*.* "$DEST_DIR/Licenses/."
cp dist/SupersonicCone.jar "$DEST_DIR/."
cp README.txt "$DEST_DIR/."
tar -cvzf "dist/$DEST_FILE_PFX.tgz" -C dist "$DEST_FILE_PFX"

# Build the source code distribution.
DEST_FILE_PFX="SupersonicCone_${VERSION}_Source"
DEST_DIR="dist/$DEST_FILE_PFX"
rm -rf "$DEST_DIR"
mkdir -p "$DEST_DIR"
(cd .. && git archive HEAD) | tar -x -C "$DEST_DIR"
mkdir -p "$DEST_DIR/java/dist"
cp dist/SupersonicCone.jar "$DEST_DIR/java/dist/."
mkdir "$DEST_DIR/Third_Party"
cp -r "$MYJAVALIB/JARs/jscience-4.3" "$DEST_DIR/Third_Party/."
rm -rf "$DEST_DIR/Third_Party/jscience-4.3/api"
cp -r "$MYJAVALIB/JARs/JSR-275_0.9.4_mod" "$DEST_DIR/Third_Party/."
cp -r "$MYJAVALIB/NativeJavaApplicationStub" "$DEST_DIR/Third_Party/."
rm -rf "$DEST_DIR/Third_Party/NativeJavaApplicationStub/.git"
cp -r "$MYJAVALIB/JarBundler-master" "$DEST_DIR/Third_Party/."
find "$DEST_DIR/Third_Party" -name .DS_Store -delete
# Leave out personal Xcode settings.
find "$DEST_DIR/Third_Party" -name xcuserdata -type d -prune -exec rm -rf {} +
(cd dist && rm -f "$DEST_FILE_PFX.zip" && zip -9 -r "$DEST_FILE_PFX.zip" "$DEST_FILE_PFX")

# Build the MacOS distribution of the Java version.
DEST_FILE_PFX="SupersonicCone_Java_${VERSION}_MacOS"
DEST_DIR="dist/$DEST_FILE_PFX"
rm -rf "$DEST_DIR" "dist/$DEST_FILE_PFX.dmg"
mkdir -p "$DEST_DIR/Licenses"
cp Licenses/*.* "$DEST_DIR/Licenses/."
cp -R "dist/Supersonic Cone (Java).app" "$DEST_DIR/Supersonic Cone (Java).app"
ln -s /Applications "$DEST_DIR/Applications"
cp README.txt "$DEST_DIR/."
../scripts/makeDmg.sh "$DEST_DIR" "Supersonic Cone (Java)" "dist/$DEST_FILE_PFX.dmg" "Supersonic Cone (Java).app"
if [ -n "$SIGN_IDENTITY" ]; then
    codesign --force --sign "$SIGN_IDENTITY" --timestamp "dist/$DEST_FILE_PFX.dmg"
fi
if [ -n "$NOTARY_PROFILE" ]; then
    xcrun notarytool submit "dist/$DEST_FILE_PFX.dmg" --keychain-profile "$NOTARY_PROFILE" --wait
    xcrun stapler staple "dist/$DEST_FILE_PFX.dmg"
fi
