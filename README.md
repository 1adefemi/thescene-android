# The Scene: CMSC 436 Group Project

The Scene is the easiest way to know what's happening on campus. Student orgs post events in about a minute. Students scroll everything in one place, follow the orgs they like, save events, and email them to friends so they actually go together.

## Setup

1. **Firebase (Realtime Database):** create the project, add an Android app with package `com.thescene.app`, then **create the Realtime Database first** and **download `google-services.json` after that**. If you download it before creating the database, the file has no database URL and the app can't connect. Put the file in `app/`.
2. **Database rules:** in the Firebase console go to Realtime Database → Rules and paste `database.rules.json`. Test mode also works for the demo.
3. **Google Maps key:** already set up. A shared team key is in `gradle.properties` (restricted to Maps SDK for Android), so the map works after a pull. To use your own key, put `MAPS_API_KEY=...` in `local.properties`; it overrides the shared one.
4. Sync Gradle and run the `app` configuration.
5. In the app, open **Settings → Add sample campus events to the database** so the feed and map have data for the demo.

Without `google-services.json`, the app still runs, using built-in sample data.

## How each requirement is met

| # | Requirement | Where |
|---|---|---|
| 1 | App icon | `res/drawable/ic_launcher_foreground.xml` (adaptive icon) |
| 2 | MVC | **Model:** `model/` (`SceneModel`, `SceneUiState`, `Event`). **Views:** `view/` (composables). **Controllers:** the 5 Activities |
| 3 | All data through the Model | Views read only `model.uiState` (`collectAsState`) and change data only by calling `SceneModel` methods |
| 4 | At least 3 views | Feed (`MainView`), Event (`EventView`), Post (`PostView`), Settings (`SettingsView`), Map (`activity_map.xml`) |
| 5 | Shared data between views | The Model is shared through `MainActivity.model` (companion object). Tapping an event in the feed calls `selectEvent(id)`, and `EventView` and `MapActivity` read `selectedEvent` |
| 6 | Local persistent data | `SharedPreferences` in `SceneModel`: username, accent color, slider day range, followed orgs |
| 7 | Remote persistent data | Firebase Realtime Database: `events/<id>` (crowd-sourced events from every org) and `users/<username>/saved` (saved events plus a live `savedCount`). Read with `ValueEventListener` |
| 8 | 2 new GUI components | **Slider** (feed day range), **DatePicker** and **TimePicker** (post form). Also Switch and FilterChip |
| 9 | Listener on a new component | The Slider's `onValueChange` refilters the feed live, updates the event count and saves the value to `SharedPreferences` |
| 10 | App / hardware / Google services | **Email** intent (send an event to friends), **GPS** (`FusedLocationProviderClient` pins an event to where you are), **Google Maps** (all upcoming events as colored markers) |
| 12 | Advertising | Google test banner ad (`view/BannerAd.kt`) at the bottom of the feed |

## Database layout

```
events/
  <eventId>: title, orgName, description, category, location,
             latitude, longitude, startAt, endAt (ms), freeFood, postedBy, savedCount
users/
  <username>/saved/<eventId>: true
```

## Group participation

| Member | % |
|---|---|
| Peter Njoroge | 25% |
| Oluwatoyin Olaniyi | 25% |
| Jamal Bundu | 25% |
| Oluwafemi Ogundahunsi | 25% |
