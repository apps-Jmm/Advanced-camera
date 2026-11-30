# Advanced Camera

An Android camera application built with CameraX.

## Current capabilities
- Live preview from the device camera (when camera hardware is available).
- Switch between front and rear cameras.
- Capture photos to Pictures/AdvancedCamera.
- Select an image or video to preview inside this app.

## Privacy and security
- The only declared runtime permission is Android CAMERA.
- The app does not request contacts, SMS, phone, location, microphone, accessibility, overlay, package-installation, or device-administrator privileges.
- The app does not declare INTERNET permission and does not send camera media to a server.
- App data backup is disabled.
- Cleartext network traffic is disabled.
- The app does not intercept camera feeds in other apps or browsers. Android's application sandbox prevents an ordinary app from replacing another app's camera stream.

## Build and distribution
GitHub Actions builds a debug APK and verifies its signature and package metadata. A successful build or a clean manifest does not guarantee Play Protect approval for every sideloaded build. Play Protect performs its own security and reputation checks. Do not bypass a warning; review the exact warning and use Google's official review or appeal process if a false positive is suspected.

Debug APKs are for testing. For public distribution, use a stable, securely stored release signing key, provide a privacy policy and accurate store listing, and complete applicable Google Play app-content and testing requirements.
