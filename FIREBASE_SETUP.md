# Cloud Sync setup (Firebase Realtime Database)

SafeZone's local storage (Room/SQLite) works with **zero setup** — everything in this
guide only turns on the live Parent ↔ Child bridge described in the README's
"Cloud Sync" section. Skip it and the app still runs, just on one device at a time.

## Already done for this project

Steps 1–3 below are already complete — a Firebase project was created and wired in:

- **Project:** `safezone-csis4175` — [console.firebase.google.com/project/safezone-csis4175](https://console.firebase.google.com/project/safezone-csis4175/overview) (Spark/free plan, Google Analytics and Gemini add-ons left off)
- **Android app registered:** package `com.example.safe_zone`
- **`app/google-services.json`** — already in the project (also listed in `.gitignore` so it isn't committed; if your teammates pull the repo, they'll need their own copy of this file — ask whoever has Firebase console access, e.g. Taha, to share it, or follow steps 1–3 below to make a fresh one)
- **Realtime Database enabled**, region `us-central1`, URL `https://safezone-csis4175-default-rtdb.firebaseio.com`, started in **Test mode** (open read/write, no login required — matches the "no Firebase Auth" scope noted in the report). Test-mode rules **expire around 2026-12-03** — after that, reads/writes will start failing until you tighten the rules (see step 3 below), so renew them before any demo after that date, including anything past the Dec 1 submission if you keep using this project.

Jump straight to **step 5** ("Pair two devices for a demo") to try it. Steps 1–4 are
left below for the record / in case anyone needs to redo this from scratch on a new
Firebase project.

## 1. Create a Firebase project

1. Go to the [Firebase console](https://console.firebase.google.com) and sign in with
   any Google account (your own personal account is fine — this is not tied to the
   school in any way).
2. Click **Add project**, name it something like `safezone-csis4175`, and finish the
   wizard (Google Analytics is not needed — you can disable it).

## 2. Register the Android app

1. In the project overview, click the **Android** icon ("Add app").
2. For the package name enter exactly:
   ```
   com.example.safe_zone
   ```
3. Nickname/signing certificate are optional — skip them for a class project.
4. Click **Register app**, then **Download google-services.json**.
5. Copy that file into the `app/` folder of this project, next to `app/build.gradle.kts`
   (i.e. `SafeZone/app/google-services.json`). Do **not** rename it.
6. Click through the rest of the wizard (you don't need to add the Firebase SDK lines
   it shows you — that's already done in `app/build.gradle.kts`).

## 3. Turn on Realtime Database

1. In the left sidebar: **Build → Realtime Database → Create Database**.
2. Pick any region close to you.
3. Choose **Start in test mode** for the class project. Test mode rules expire after
   30 days; if they expire mid-term, open **Realtime Database → Rules** and paste:
   ```json
   {
     "rules": {
       "families": {
         "$familyCode": {
           ".read": true,
           ".write": true
         }
       }
     }
   }
   ```
   (This is intentionally open — there's no user login in this project. Good enough
   for a demo; call out in your report that production use would add Firebase Auth
   and per-family rules.)

## 4. Rebuild

Open the project in Android Studio and let Gradle sync (or run `./gradlew assembleDebug`
from a terminal). Because `app/google-services.json` now exists, `app/build.gradle.kts`
automatically applies the `com.google.gms.google-services` plugin and the Cloud Sync
code goes live — no other code changes needed.

## 5. Pair two devices/emulators for a demo

1. Run the app on **two** devices or emulators (e.g. two AVDs, or a phone + an
   emulator) signed into the same Firebase project (they don't need separate Google
   accounts — Firebase Realtime Database here has no login).
2. On device A: Profile tab → set role to **Child** → tap **Generate** under
   "Cloud Sync — Family Code" → tap **Save & Connect**.
3. On device B: Profile tab → set role to **Parent** → type in the **same code** →
   tap **Save & Connect**.
4. On device A (Child), long-press the "SafeZone" title to turn on **Developer Mode**
   — this starts the scripted walk near Douglas College. Add a Walking-only zone on
   device B (Parent) that covers part of that route, then on device A tap
   **SIMULATE DRIVING**.
5. Device B should show the critical alert full-screen within a couple of seconds —
   this is the whole flow asked about by the instructor's feedback (cloud database +
   Developer Mode demo without travelling) happening end to end.

## What's synced vs. what stays local

| Data | Where it lives |
| :--- | :--- |
| Full telemetry history (every fix, for History screen CRUD) | Room/SQLite only, on the Child's device |
| Geofence list (create/edit/delete) | Room/SQLite (source of truth) **+** mirrored to Firebase so both devices agree |
| Child's *latest* fix + active alert | Firebase only (current-state, not history) — read by the Parent device |

If you remove `app/google-services.json` again, the app falls back to exactly the
single-device, fully-offline behaviour it had before Cloud Sync existed.
