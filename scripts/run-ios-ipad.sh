#!/bin/zsh
# Build, install and launch the iOS app on a connected iPad.
# Override with: UDID=<xctrace id> CORE_ID=<devicectl id> (find via `xcrun xctrace list devices` / `xcrun devicectl list devices`).
set -e
UDID=${UDID:-00008030-0018701E1462202E}
CORE_ID=${CORE_ID:-03C1A190-9CB1-5A79-A584-A18038298B6A}
BUNDLE_ID=com.greenrobotdev.lordofthelinks.ios
cd "$(dirname "$0")/../app/iosApp"
xcodebuild -project iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -destination "id=$UDID" -derivedDataPath build/dd -allowProvisioningUpdates build
xcrun devicectl device install app --device "$CORE_ID" build/dd/Build/Products/Debug-iphoneos/iosApp.app
xcrun devicectl device process launch --device "$CORE_ID" --terminate-existing --console "$BUNDLE_ID"
