# GTAV Premium Launcher (Android)

A dark GTA V-inspired Android companion app with a local Mods folder manager.

## Features
- Premium dark / gold Compose UI
- Home, Mods, Games, Settings tabs
- Choose a folder using Android's Storage Access Framework
- List files and folders
- Import files into the currently selected folder
- Create folders, rename items, delete items
- GitHub Actions workflow to build a debug APK

## Important limitations
- This is a file manager / companion launcher, not GTA V itself.
- It does not include game data or download copyrighted game files.
- A folder called `Mods` is only a user-selected folder. Android apps and games can only use mods if the particular game build supports them and exposes a compatible location.
- Android storage permissions vary by device and Android version. The app can manage only the folder tree the user explicitly selects.
- The selected folder is held in memory for this initial version; choose it again after restarting the app.

## Build on GitHub
1. Create a new **public or private** repository on GitHub.
2. Upload the contents of this project (not the outer ZIP folder) to the repository root.
3. Open **Actions** and enable workflows if GitHub asks.
4. The workflow runs automatically after a push to `main`. You can also choose **Build Android APK** → **Run workflow**.
5. Open the completed workflow run.
6. Under **Artifacts**, download `GTAV-Premium-Launcher-debug`.
7. Extract the downloaded ZIP. The APK is `app-debug.apk`.

## Build locally
Open this folder in Android Studio (JDK 17, Android SDK 35), then run:
```bash
gradle assembleDebug
```
The APK is created at:
`app/build/outputs/apk/debug/app-debug.apk`

## Package
- Application ID: `com.seid.gtavlauncher`
- Version: 1.0.0
- Min Android: 8.0 (API 26)
- Target SDK: 35
