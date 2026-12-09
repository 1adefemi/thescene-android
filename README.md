# The Scene (Android)

Everything happening on campus, in one place. Orgs post events in about a minute; students scroll one feed, follow orgs, save events, and send them to friends so they actually go together.

Kotlin · Jetpack Compose (Material 3) · Navigation Compose · Firebase Auth, Firestore & Storage · Coil

## Run it (demo mode, no setup)

1. Open this folder in Android Studio (Ladybug or newer) and let Gradle sync.
2. Run the `app` configuration on an emulator or phone (Android 9+).

With no Firebase config, the app runs on an in-memory **demo backend** full of sample orgs and events. Sign in with any email and password. In demo mode you're the admin of *Coding Club*, so you can post events right away. To test friends, add `@sam`.

## Go live with Firebase

1. Create a project at console.firebase.google.com and add an **Android app** with package name `com.thescene.app`.
2. Download `google-services.json` into `app/`. The build detects it and switches the app to the live backend automatically.
3. In the console turn on:
   - **Authentication** → Email/Password
   - **Firestore Database** (production mode)
   - **Storage** (for event flyers)
4. Deploy the security rules: `npm i -g firebase-tools && firebase login && firebase use <project-id> && firebase deploy --only firestore:rules,storage`. You can also paste `firebase/firestore.rules` and `firebase/storage.rules` into the console.

No composite indexes are needed.

## What's in it

| Feature | Where |
|---|---|
| One feed of upcoming events, grouped by day, with search and filters (Today, This week, Free food, categories) | Discover tab |
| "Live now" and "Free food" badges, plus which of your friends saved each event | Event cards |
| Follow orgs and see their events first | Following tab, org pages, Browse orgs |
| Save events; past ones drop off automatically | Saved tab |
| Send an event to friends' in-app inboxes with a note, or share it to any chat app | Event → Send to friends |
| Inbox of events friends sent you, with unread badges | Inbox tab |
| Add friends by username | Profile → Friends |
| Create an org and post events (flyer, category, time, place, free-food toggle) | Profile → Create an org, Post event button |
| Add to calendar, share links (`thescene://event/{id}`), delete your own org's events | Event screen |

## Code map

```
app/src/main/java/com/thescene/app/
  SceneApp.kt              picks FirebaseRepository or DemoRepository at startup
  MainActivity.kt          auth gate → nav host
  data/                    models, SceneRepository interface, Demo + Firebase implementations
  ui/SceneNavHost.kt       routes, bottom bar, deep link
  ui/screens/              Auth, Discover, Following/Saved/Inbox, Event, Org, Profile/Friends, Post
  ui/components/           event card, avatars, empty states
  util/Util.kt             date formatting, share and calendar intents, toast-on-error runner
firebase/                  Firestore and Storage security rules
```

## Data model (Firestore)

- `users/{uid}`: name, username, email, followingOrgIds, savedEventIds, friendIds
- `users/{uid}/inbox/{id}`: events friends sent (only friends can write, only the owner can read)
- `usernames/{name}`: claims a username once, so usernames stay unique
- `orgs/{id}`: name, description, category, adminIds, followerCount
- `events/{id}`: org, title, description, category, location, startAt/endAt (epoch ms), freeFood, imageUrl, savedCount

Only org admins can create, edit or delete their org's events. Anyone signed in can change the save and follow counters, but only by ±1.

## Next steps worth doing

- Push notifications (FCM + a Cloud Function) when a followed org posts or a friend sends you something
- Restrict sign-up to your school's email domain (Auth blocking function or a rules check on `request.auth.token.email`)
- An `https://` App Link for shared events, so links open in the app from any messenger
- Org verification, so only real student orgs can post
