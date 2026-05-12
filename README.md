# Nganya Driver App

Android app for nganya drivers in greater Nairobi. Drivers go online with one tap, and their location is pushed to Firestore every 10 seconds so passengers can find them on the map.

---

## Project structure

```
app/src/main/java/com/nganya/driver/
├── model/
│   ├── Vehicle.kt          — Firestore data model
│   └── GeoHash.kt          — lat/lng → geohash encoder
├── repository/
│   └── VehicleRepository.kt — all Firestore read/write
├── service/
│   └── LocationService.kt  — foreground GPS service (the core)
└── ui/
    ├── LoginActivity.kt    — phone number + OTP login
    ├── SetNameActivity.kt  — first-time nganya name setup
    └── DashboardActivity.kt — go online / offline toggle
```

---

## Setup (do this before building)

### 1. Create a Firebase project
1. Go to https://console.firebase.google.com
2. Create a new project → name it "Nganya Tracker"
3. Add an Android app → package name: `com.nganya.driver`
4. Download `google-services.json` → place it in `app/`

### 2. Enable Firebase services
In the Firebase Console:
- **Authentication** → Sign-in method → Enable **Phone**
- **Firestore Database** → Create database → Start in **production mode**
- Paste the rules from `firestore.rules` into Firestore → Rules tab
- Deploy the index from `firestore.indexes.json`:
  ```bash
  firebase deploy --only firestore:indexes
  ```

### 3. Enable Google Maps (for the passenger app later)
- Go to Google Cloud Console → APIs → Enable **Maps SDK for Android**
- Create an API key and restrict it to your app's package name

### 4. Build and run
Open in Android Studio, sync Gradle, run on a physical device.

> **Note:** GPS foreground services don't work well on emulators.
> Test on a real Android phone for accurate location behaviour.

---

## How the GPS service works

```
Driver taps "Go Online"
        ↓
DashboardActivity.startLocationService()
        ↓
LocationService (foreground, persistent notification)
        ↓
FusedLocationProviderClient — every 10 seconds
        ↓
VehicleRepository.updateLocation(lat, lng)
        ↓
Firestore: /vehicles/{driverUid}
  { name, lat, lng, geohash, isActive: true, updatedAt }
        ↓
Passenger app reads this in real time via Firestore snapshot listener
```

---

## Firestore document structure

```
/vehicles/{driverUid}
  name:      "Nganya wa Kanairo"   ← set once at registration
  lat:       -1.2921
  lng:       36.8219
  geohash:   "kznhud"              ← for passenger-side geo queries
  isActive:  true                  ← false = don't show on map
  updatedAt: <server timestamp>    ← set automatically by Firebase
```

No plate number is stored. The nganya name is the only public identity.

---

## Battery considerations

- `PRIORITY_HIGH_ACCURACY` uses GPS chip (more accurate, more battery)
- For better battery life on long shifts, switch to `PRIORITY_BALANCED_POWER_ACCURACY`
  and increase interval to 15–20 seconds. Passengers will barely notice the difference.
- The foreground notification keeps the service alive even when the driver locks their phone.

---

## Next: Passenger app

Once this driver app is pushing data, build the passenger app:
1. Read `/vehicles` where `isActive == true`
2. Use geohash range query to filter by area
3. Place a named map pin for each result
4. Tap a pin → show nganya name + last seen time
