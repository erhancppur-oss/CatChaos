# Cat Chaos 🐱💥

A casual Android game: you are a mischievous cat knocking the humans' things off tables and shelves – but only while nobody is looking. When the owner turns around, FREEZE and look innocent. "Red light, green light" with satisfying physics destruction.

## Features
- **80 levels in 8 rooms** (living room, kitchen, home office, bedroom, Grandma's parlour, antique shop, wedding hall, Christmas Eve), each 45–60 s, with a **3-2-1 countdown** before every level.
- **Owners with personalities**: phone addict, chef (turns when the timer dings), worker on a video call, sleeper with a noise meter, Grandma with sharp ears, shopkeeper behind his newspaper, two wedding guests, Dad wrapping presents. Warning "!" before they turn, fake-outs, quick glances, doorbell breaks, reactions to mess ("Who did this?!"), getting hit on the head by falling stuff.
- **Cat behaviours**: walks, jumps between surfaces (path-finding), swats, sits innocently, licks its paw, loafs, stares at the camera, hides in boxes / baskets / under tablecloths, gets caught with flattened ears.
- **Physics**: items slide, push each other, tip over edges, fall, bounce or shatter (glass, ceramic, porcelain, electronics, food, eggs, flour, coins…) with particles, puddles and mess that stays.
- **Goals**: damage target (1★), 1.5× target (2★), bonus goal (3★): break the treasure, combo, break N things, stealth, speed.
- **Skills**: Zoomies, Tail Sweep, Cute Meow (unlocked at levels 4 / 9 / 14).
- **Meta**: fish currency, 8 cats with perks, 10 hats.
- **Sound**: real recordings (cats, people, glass; see credits below), owner voice via text-to-speech in the game language, procedural music.
- **Languages**: English (default), Türkçe, Español, Deutsch, Français, Português – selectable in Settings.
- **AdMob**: banner on menus only, rewarded ads (continue after being caught / +10 s / double fish / free fish), interstitial at most every 3rd level end (≥75 s apart, never in levels 1–3). Google UMP consent form.

## What's new in 1.1.0
- Owner voice is selectable (Settings → Choose voice), with a voice style (Lively by default, Natural, Calm).
- **Anger meter**: every crash makes the owner angrier; they check more often, turn faster and their voice gets higher and faster until they panic.
- **New dangers**: sneaky peeks through a hand mirror, phone camera, webcam or a shiny reflection (from level 6), a napping **dog** that barks if it sees you, and a sweeping **security camera**.
- Harder difficulty curve (shorter breaks, quicker turns, higher targets); levels 1–3 stay gentle.
- Shop: 16 cats (new: Cow Cat, Lilac, Russian Blue, Bengal, Scottish Fold, Maine Coon, Ragdoll, Galaxy) and 18 hats.

## Build
Requirements: Android Studio (bundled JDK) and Android SDK 36.

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug     # debug APK with Google TEST ads
.\gradlew.bat bundleRelease                        # app-release.aab for Play Console
```

## Before publishing
1. **Signing key** – `upload.jks` + `keystore.properties` (git-ignored) are the same upload key used for Bubblant. Keep a backup. Enroll in *Play App Signing* with the first upload.
2. **AdMob ids** – done: app *Cat Chaos* (`ca-app-pub-1210933263813150~5610532165`) with Banner, Interstitial and Rewarded units, wired into release builds in `app/build.gradle`. After publishing, link the Play Store listing in AdMob (Apps → Cat Chaos → Add store). Can be overridden with `-PADMOB_APP_ID=… -PADMOB_BANNER=… -PADMOB_INTERSTITIAL=… -PADMOB_REWARDED=…`. Debug builds always use Google's test ids.
3. **Privacy policy** – GitHub Pages from `/docs`: `https://erhancppur-oss.github.io/CatChaos/privacy.html` (already referenced in Settings).
4. Play Console: content rating, *Contains ads = Yes*, Data safety (advertising ID via AdMob), target audience 13+. Listing texts in `store/listing.md`, art in `store/`.
5. Bump `versionCode` for every upload.

## Debug helpers
```powershell
adb shell am start -n com.maximasoft.catchaos/com.catchaos.game.GameActivity --ei level 12 --ez autostart true --ez bot true
adb shell am start -n com.maximasoft.catchaos/com.catchaos.game.IconExportActivity   # renders icon + feature graphic
```

## Sound credits (Wikimedia Commons)
MeowUSA.wav – SalomeCzapiewski (CC0) · Meow of a Siamese cat – freemaster2 (CC0) · Socks Clinton meow – public domain · Weibliche Britisch Kurzhaar will Futter – PantheraLeo1359531 (CC BY 4.0) · Cat hissing – Zabuhailo (CC0) · Young man snoring – TONY LU (CC BY-SA 4.0) · Cri Wilhelm – Joseph SARDIN (CC0) · Short clip of girl laughing – lmbubec (CC0) · approx-800-laugh-1 – lonemonk (CC BY 3.0) · Laugh.wav – Abduhlamidala (CC BY-SA 4.0) · Glass breaking, Woof 2 – Gravity Sound (CC BY 4.0) · ahhh – UncleSigmund (CC0). Recordings were trimmed and normalised (`app/src/main/assets/sfx`).

## Project layout
```
app/src/main/java/com/catchaos/game/
  engine/   LevelSpec, RoomTemplates, Room, Item/ItemType/Mat (physics), Cat (path-finding), Owner (AI), GameWorld
  view/     GameView (loop, HUD, input), RoomPainter, ItemPainter, CatPainter, OwnerPainter, Fx (particles)
  audio/    AudioEngine + Sequencer (procedural music, synth sfx), SoundBank (recordings), OwnerVoice (TTS)
  *.java    Activities, AdManager, Prefs
```
