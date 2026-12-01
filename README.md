<div align="center">

<img src="https://readme-typing-svg.demolab.com?font=Fira+Code&weight=700&size=36&pause=1000&color=1976D2&center=true&vCenter=true&width=600&height=80&lines=SafeZone+%F0%9F%9B%A1%EF%B8%8F;Smart+Family+Safety;Geofence+%2B+Tracking;Developer+Mode+Demo" alt="SafeZone Animated Header" />

<br/>

[![Android](https://img.shields.io/badge/Android-API%2034-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Java](https://img.shields.io/badge/Java-Native-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://www.java.com)
[![Firebase](https://img.shields.io/badge/Firebase-Realtime%20DB-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)](https://firebase.google.com)
[![Room](https://img.shields.io/badge/Room-SQLite-4DB33D?style=for-the-badge&logo=sqlite&logoColor=white)](https://developer.android.com/training/data-storage/room)
[![OpenStreetMap](https://img.shields.io/badge/Map-OpenStreetMap-7EBC6F?style=for-the-badge&logo=openstreetmap&logoColor=white)](https://www.openstreetmap.org)

<br/>

<img src="https://readme-typing-svg.demolab.com?font=Fira+Code&size=16&pause=800&color=F44336&center=true&vCenter=true&width=500&lines=Real-time+geofence+alerts+%F0%9F%9A%A8;Live+kid+%2B+car+tracking+on+map+%F0%9F%9A%97;Zone+exit+%E2%86%92+Car+approach+%E2%86%92+Transit+alert;Works+offline+%E2%80%94+no+internet+needed+%F0%9F%93%B4" alt="Features Typing" />

</div>

---

## What is SafeZone?

SafeZone is a **local-first Android family safety app** that lets parents draw custom polygon geofences around any area (school, park, neighbourhood block) and get **instant full-screen alerts** when:

- 🚶 The monitored child **exits a designated safe zone**
- 🚗 A **vehicle approaches** and picks up the child *(new dev-mode demo)*
- 🚨 The child presses the **SOS Panic button**

Everything works **offline** on a single device. An optional Firebase bridge connects two devices so the parent's phone watches the child's phone live.

---

## ✨ Feature Highlights

<table>
<tr>
<td width="50%">

### 🗺️ Custom Polygon Geofencing
Tap-to-drop vertex drawing. Non-convex boundaries supported. Ray-casting point-in-polygon algorithm runs on every GPS fix.

</td>
<td width="50%">

### 🛠️ Developer Mode — Full Demo Flow

```
[Dev Mode ON]
   ↓ 0s   Kid placed INSIDE "School Zone"
   ↓ ~40s  Kid crosses boundary
   🚨 Alert: Left Safe Zone
```

</td>
</tr>
<tr>
<td width="50%">

### 🔄 Real-Time Telemetry
Every GPS fix logs: `lat/lng`, `battery %`, `network type`, `speed`, `timestamp` → Room/SQLite. Rolling 1 000-fix history with full CRUD.

</td>
<td width="50%">

### 👥 Dual Role Architecture
**Parent** — creates zones, views history, manages emergency contacts.  
**Child** — live tracking status, read-only zones, SOS panic button.

</td>
</tr>
<tr>
<td width="50%">

### ☁️ Firebase Cloud Bridge
Parent phone ↔ Child phone live sync via Realtime Database. Family Code pairing. Fails safe — 100% offline if not configured.

</td>
<td width="50%">

### ⚡ Performance
In-memory geofence cache (zero DB reads on GPS hot path). Background `ExecutorService` for telemetry writes. `offscreenPageLimit(4)` — all 5 fragments stay alive.

</td>
</tr>
</table>

---

## 🚗 Developer Mode — Driving Simulation

<div align="center">

```
                      ┌─────────────────────────┐
                      │      SCHOOL ZONE         │
                      │   lat 49.2033–49.2054    │
                      │                          │
                      │   👦 Kid starts here     │
                      │                          │
                      └──────────┬───────────────┘
                                 │ ~40 seconds
                                 ▼
                      🚨 Alert: Left Safe Zone

   🚗 (49.2095)
    ↓  Car spawns far north
    ↓  Drives south at 400ms/step
    ↓
   🚗 (49.2082)
    ↓
   🚗 (49.2068)
    ↓
   🚗 (49.2060) ← reaches kid's position
                      
                      🚨 Alert: Transit Violation
                        (CALL MOM button appears)
```

</div>

> **How to trigger:** Long-press the status badge in the Dashboard tab for 2 seconds.  
> No buttons to press after that — the entire scenario runs automatically.

---

## 🏗️ Project Structure

```
app/src/main/
  java/com/example/safe_zone/
  ├── db/
  │   ├── AppDatabase.java           Room database
  │   ├── GeofenceEntity.java
  │   ├── TelemetryEntity.java
  │   └── EmergencyContactEntity.java
  │
  ├── model/
  │   ├── Geofence.java              Polygon + type (General / Walking-only)
  │   ├── LocationFix.java           5-field telemetry snapshot
  │   ├── UserRole.java              PARENT / CHILD
  │   ├── GeofenceType.java
  │   └── TransitMode.java
  │
  ├── service/
  │   ├── TrackingManager.java       Central singleton — GPS, geofence, alerts
  │   ├── MockLocationService.java   Scripted kid walk (dev mode)
  │   ├── LocationService.java       Real GPS foreground service
  │   ├── ActivityTransitionReceiver.java
  │   └── CloudSyncManager.java      Firebase bridge
  │
  ├── ui/
  │   ├── LoginActivity.java         Static login (any credentials)
  │   ├── MainActivity.java          ViewPager2 + BottomNav host
  │   ├── DashboardFragment.java     Map + kid marker + geofence polygons
  │   ├── ZonesFragment.java
  │   ├── HistoryFragment.java
  │   ├── SafetyFragment.java
  │   ├── ProfileFragment.java       Logout + role switch
  │   ├── AddGeofenceActivity.java   Tap-to-draw polygon editor
  │   └── SafetyAlertActivity.java   Full-screen critical alert
  │
  └── util/
      ├── GeofenceMath.java          Ray-casting + haversine
      ├── SharedPreferencesHelper.java
      ├── MapConfig.java
      └── AlertNotifier.java

  res/
  ├── drawable/
  │   └── ic_car_top.xml             🆕 Custom red car vector (top-down view)
  └── layout/ values/ menu/
```

---

## 🚀 Getting Started

### Requirements
- Android Studio Jellyfish / Ladybug (or newer)
- Android SDK API 34
- JDK 17+
- An API 34 emulator (or real device)

### Run (single device — no setup needed)

```bash
# 1. Clone
git clone https://github.com/tahasaiyed/SafeZone.git
cd SafeZone

# 2. Open in Android Studio and let Gradle sync
#    OR build from terminal:
./gradlew assembleDebug

# 3. Install on emulator
adb install app/build/outputs/apk/debug/app-debug.apk

# 4. Launch
adb shell am start -n com.example.safe_zone/.ui.LoginActivity
```

> Login with **any email + any password** — credentials are not validated.

### Demo: Developer Mode

1. Open the app → Dashboard tab
2. **Long-press** the status badge ("Safe") for ~2 seconds
3. Watch the map — kid marker starts walking
4. At ~40s the **"Left Safe Zone"** alert fires
5. Dismiss it — car marker appears and drives toward the kid
6. At ~80s the **"Transit Violation"** alert fires automatically

### Two-device Cloud Sync (optional)
See [`FIREBASE_SETUP.md`](FIREBASE_SETUP.md) — takes ~5 minutes, free Firebase project.

---

## 🛡️ Tech Stack

| Layer | Technology |
|---|---|
| Language | Java (100% native — no Kotlin) |
| UI | XML layouts, Material Design 3, ViewPager2 |
| Maps | osmdroid (OpenStreetMap) |
| Database | Room (SQLite) — GeofenceDao, TelemetryDao, EmergencyContactDao |
| Cloud | Firebase Realtime Database (optional bridge) |
| Location | Fused Location Provider (real), MockLocationService (dev) |
| Activity | Google Play Services ActivityRecognition |
| Auth | Static (no backend) — SharedPreferences session |

---

## 🔮 Future Prospects

| Feature | Description |
|---|---|
| 🚗 **Driving Simulation** | Animated car marker drives toward the kid after zone exit, triggering a transit-violation alert automatically — full visual presentation flow on the map |
| 📱 **Push Notifications** | FCM-based alerts so the parent's phone wakes up even when the app is backgrounded |
| 🗓️ **Zone Schedules** | Time-based geofence activation (e.g. school zone only active Mon–Fri 8am–4pm) |
| 🗺️ **Route Tracking** | Draw expected commute path; alert if the child deviates from the route |
| 👨‍👩‍👧 **Multi-Child Support** | Track multiple children from one parent dashboard |

---

## 📄 License

MIT — see [LICENSE](LICENSE) for details.

---

<div align="center">

<img src="https://readme-typing-svg.demolab.com?font=Fira+Code&size=14&pause=1000&color=757575&center=true&vCenter=true&width=500&lines=Built+for+CSIS+4175-002+%7C+Douglas+College;Android+Native+%7C+Java+%2B+XML+%7C+Room+%2B+Firebase" alt="Footer" />

</div>
