# One3 Player (Android)
Native player on libVLC: plays virtually every video and audio format (MKV, AVI, MOV, MP4, HEVC, AV1, FLAC, OPUS, AC3, DTS, WMA...).

## Build the APK
1. Install Android Studio. File > Open > select this folder (it downloads Gradle and the SDK).
2. Install on a phone: connect with USB debugging and press Run.
3. Release APK: Build > Generate Signed Bundle / APK > APK. Each release build raises the version automatically (version.properties, shown in the app as vX).

## Build APK with GitHub (no Android Studio needed)
1. Create a new GitHub repository and upload everything in this folder (keep the .github folder).
2. Open the repo > Actions tab. The "Build One3 Player APK" workflow runs on every push (or press Run workflow).
3. When it finishes (about 5 minutes), download the APK from the Releases page (right side of the repo) and install it on your phone.
Every run gets a new version (1.0.<run number>), so each update shows a new version in the app.
