# Ward — Offline Android Internet & App Blocker

![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![VPN](https://img.shields.io/badge/Firewall-Local%20Loopback%20VPN-10B981)
![Offline](https://img.shields.io/badge/Privacy-Fully%20Offline-0F172A)

**Ward** is a privacy-first, **fully offline** Android internet firewall and app blocker built in Kotlin and Jetpack Compose.

It cuts off Wi-Fi and mobile data for selected apps using an **on-device loopback `VpnService`** (`WardVpnService`) that drops blocked packets locally—with **no external servers** and **no `INTERNET` permission** required. All unblocked apps bypass the VPN completely and keep normal connectivity.

## Key Features

- **Per-App Internet Blocking (`WardVpnService`):**
  - Routes *only* internet-blocked packages into the local TUN interface using `VpnService.Builder.addAllowedApplication(pkg)`.
  - Discards outgoing packets locally on-device—zero remote servers, zero traffic inspection, zero data leaves your phone.
  - Automatically reacts to network changes and persists rules across reboots (`BootReceiver`).
- **App Blocker (`WardAccessibilityService` + `BlockActivity`):**
  - Blocks opening selected apps and displays a dedicated lock overlay (`BlockOverlayScreen`).
- **PIN Protection with Android Keystore Security:**
  - Protected with a custom PIN gate (`PinGateScreen`), salted hashing (`PinHasher`), and Android Keystore encryption (`KeystoreCipher`, `PinStorage`).
  - Supports temporary unlock sessions (`UnlockSessionManager`).
- **Anti-Tamper Protections (`ProtectionScreen`):**
  - **Uninstall Lock:** Device Admin receiver (`WardDeviceAdminReceiver`) helps prevent accidental or unauthorized removal.
  - **Battery Exemption:** Shortcut to exempt Ward from aggressive battery optimization so background protection stays active.
  - **Safe Boot Lock & Change PIN** controls built into the Protection screen.
- **Fast Searchable App List (`AppsScreen`):**
  - Filter by **Blocked** or **All** apps, search by name, and toggle internet blocking or app blocking independently per app.
- **Local Rule Storage:**
  - Rules are stored locally with **Room SQLite** (`WardDatabase`, `AppRuleDao`, `AppRuleEntity`).

## How It Works

```text
Unblocked apps ───────────────────────────────────► Normal Wi-Fi / Mobile Data

Blocked apps ──► WardVpnService (local TUN) ──► Packets discarded locally (no internet)
```

Because `WardVpnService` uses `addAllowedApplication(pkg)` *only* for apps you choose to block, unblocked apps never pass through the tunnel and experience zero speed loss.

## Tech Stack

| Layer | Technology |
| --- | --- |
| **Language** | Kotlin |
| **UI** | Jetpack Compose (Material 3) |
| **Persistence** | Room SQLite (`KSP`), DataStore Preferences |
| **Networking Control** | Android `VpnService` (local loopback TUN) |
| **App Blocking & Protection** | `AccessibilityService`, `DeviceAdminReceiver`, `BootReceiver` |
| **Security** | Android Keystore (`KeystoreCipher`), hashed PIN (`PinHasher`) |
| **Android SDK** | `minSdk 26`, `targetSdk 37`, `compileSdk 37` |
| **CI** | GitHub Actions (`.github/workflows/build-apk.yml`) |

## Getting Started

### Prerequisites
- Android Studio (with an SDK supporting `compileSdk 37` / Java 11+)
- An Android device or emulator running **Android 8.0 (API 26)** or higher

### Build Debug APK
```bash
git clone https://github.com/rudradubey1179-collab/internet-blocker.git
cd internet-blocker
cp .env.example .env
./gradlew assembleDebug
```

> You can also build an APK automatically via the GitHub Actions workflow in `.github/workflows/build-apk.yml`.

### First-Time Setup on Device
1. Open **Ward** and create a PIN.
2. Open **Apps** and toggle internet blocking or app blocking for any app.
3. Approve the Android **VPN connection prompt** when enabling internet blocking (this stays strictly on-device).
4. In **Protection**, optionally enable:
   - **App Blocker** (Accessibility permission)
   - **Uninstall Lock** (Device Admin permission)
   - **Battery Exemption** (keeps background blocking reliable)

## Project Structure

```text
internet-blocker/
├── .github/workflows/
│   └── build-apk.yml            # CI workflow for building APKs
└── app/src/main/java/com/example/
    ├── data/                    # Room database, DAO, entity, repository
    ├── protection/              # ProtectionManager
    ├── security/                # KeystoreCipher, PinHasher, PinManager, UnlockSessionManager
    ├── services/
    │   ├── BootReceiver.kt
    │   ├── WardAccessibilityService.kt
    │   ├── WardDeviceAdminReceiver.kt
    │   ├── WardMonitorService.kt
    │   ├── WardNotificationHelper.kt
    │   └── WardVpnService.kt    # Offline loopback VPN firewall
    ├── ui/
    │   ├── components/          # WardIcons, WardPrimitives
    │   ├── screens/             # Apps, Protection, PinGate, BlockOverlay
    │   ├── theme/               # Color, Theme, Type
    │   └── MainViewModel.kt
    ├── BlockActivity.kt
    ├── MainActivity.kt
    └── WardApplication.kt
```

## Contributing

Issues, bug reports, and pull requests are welcome. If Ward helps you stay focused or protect your privacy, consider giving the repo a star!
