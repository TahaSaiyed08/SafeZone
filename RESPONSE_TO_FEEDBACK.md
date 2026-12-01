Subject: SafeZone (Group 7) — response to proposal feedback

Hi Professor,

Thank you for the feedback on our Part I proposal. Below are direct answers to each
point, and we've updated the project (code + README) to match. Happy to also walk
through this in class if that's easier.

---

**1. "You mentioned in class you will use a cloud database. Cloud database details
are not discussed in the report at all."**

Fair catch — the Part I report only described local Room/SQLite storage. We've since
added a Firebase Realtime Database layer (`CloudSyncManager.java`) that bridges a
Parent's phone and a Child's phone in real time: the Child's device pushes its
current location and any active alert; the Parent's device subscribes to that same
path and reflects it in the UI immediately. Geofences the Parent draws are also
mirrored so the Child's device checks against the same zones.

We kept Room/SQLite as the system of record — the full telemetry history and all
CRUD operations stay local — and used the cloud database only for the piece that
actually needs it: letting two *different physical devices* see each other live,
which a local-only database structurally cannot do. Setup and a full demo walkthrough
are in `FIREBASE_SETUP.md`.

**2. "How will you implement the concepts covered in class in your app? It is not
discussed in your report."**

We rewrote the README so each feature section names the exact class/method that
implements the concept (Room DAOs for SQLite, `ActivityRecognitionClient` for
activity transitions, `BatteryManager`/`ConnectivityManager` for telemetry context,
`CloudSyncManager` for the cloud database), instead of describing them abstractly.

**3. "Persist location telemetry with battery, network, speed and timestamp in a
local SQLite database with full CRUD support... how battery?"**

Battery is read live from the OS on every location fix, not estimated:
`BatteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)` in
`LocationService.getBatteryPercentage()`. Network type comes from
`ConnectivityManager.getActiveNetwork()` + `NetworkCapabilities` (wifi/cellular/
ethernet/none). Speed and timestamp come straight off the Android `Location` object
(`getSpeed()`, `getTime()`). All four are written to Room's `TelemetryEntity` on every
fix. In Developer Mode, `MockLocationService` generates the same four fields
synthetically (battery ticking down, fixed wifi, walking-pace speed) so the identical
storage and alerting code runs with or without real hardware.

**4. "Instructor/Evaluator: Use Developer Mode to demonstrate every feature without
travelling... explain this too."**

Developer Mode (long-press the "SafeZone" title) swaps real GPS for a scripted walk
near Douglas College, and a "SIMULATE DRIVING" button injects a vehicle-transit event
directly — removing the two things that would otherwise require physically going
outside and driving a car. Combined with the new cloud bridge, an evaluator can run
two emulators side by side — one as Child with Developer Mode on, one as Parent
watching live — and see the full geofence → alert → notification flow end to end,
indoors. Exact steps are in `FIREBASE_SETUP.md` §5.

---

Let us know if you'd like us to walk through any of this live before the final
submission (Dec 1).

Thanks,
Taha Saiyed, Varun Dhand, Nana Adjedu — Group 7
