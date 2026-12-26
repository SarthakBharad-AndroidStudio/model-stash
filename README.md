<div align="center">

# ✈️ Model Stash

**A personal Android app for cataloguing the scale model kits you own, and the ones you still want.**

<a href="https://github.com/SarthakBharad-AndroidStudio/model-stash/releases/latest"><img src="https://img.shields.io/github/v/release/SarthakBharad-AndroidStudio/model-stash?label=Download%20APK&style=for-the-badge&logo=android&logoColor=white&color=22396F" alt="Download APK"></a>
<img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+">
<img src="https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java">
<img src="https://img.shields.io/badge/Material%203-0D1C42?style=for-the-badge&logo=materialdesign&logoColor=white" alt="Material 3">
<img src="https://img.shields.io/badge/License-MIT-FCF1D0?style=for-the-badge&labelColor=010736" alt="License: MIT">

[Download](#-download) · [What's new](#-whats-new-in-110) · [Features](#-features) · [Screenshots](#-screenshots) · [Import & export](#-import--export) · [Online backup](#-accounts--online-backup) · [Getting started](#-getting-started)

</div>

---

Before you buy a kit, Model Stash answers one question in a second: ***do I already have it?*** It also keeps track of what you've built, what's on the bench and what's still sealed in its box, when you started and finished each build, and what each kit cost, with up to six photos of every kit.

> [!NOTE]
> 🔒 **Your kits stay on your phone unless you sign in.** No ads, no analytics. Accounts are optional: sign in with Google or an email address and your kit list (not your photos) is backed up automatically to Google Firebase, where only your account can read it. Sign out or delete your account in the app at any time; deleting removes the backup too. Otherwise the app only goes online when you import a Scalemates link, and exported files go only where you choose to save them.

---

## 🆕 What's new in 1.10

| | |
| --- | --- |
| 👤 **Accounts (optional)** | Sign in with **Google** or with an **email address** from the new person icon in the toolbar. Email accounts confirm their address with a link first. Without an account, everything works as before. |
| ☁️ **Automatic online backup** | Once you're signed in, your whole kit list is saved online about 20 seconds after every change: new kits, edits, deletes, imports, build stages. Nothing is sent when nothing changed, and without a connection it waits until there is one. |
| 📲 **Restore on a new phone** | Sign in and Model Stash shows how many kits your backup holds, when it was made and on which phone, and restores them in one tap. Kits you already have are skipped. |
| 🛡️ **Safe with two phones** | A phone never quietly overwrites a newer backup made on another phone, and an empty list never replaces a backup that has kits. Backup pauses and asks you instead. |
| 🚪 **Sign out or delete** | Signing out keeps your kits on the phone. **Delete account** removes the online backup and the account, after confirming it's you. |

Photos aren't part of the online backup; they stay on your phone. [How the backup works](#-accounts--online-backup).

---

## 📸 Screenshots

| Home | Catalogue | Kit details | Build diary |
| :---: | :---: | :---: | :---: |
| <img src="docs/dashboard.png" width="200" alt="Home: stash numbers, on the bench and recently added"> | <img src="docs/catalogue.png" width="200" alt="Catalogue: covers with stage tabs and sorting"> | <img src="docs/kit_details.png" width="200" alt="Kit details: status, dates and price"> | <img src="docs/diary.png" width="200" alt="Build diary: starts and finishes by month"> |
| **Wishlist** | **Add a kit** | **Edit a kit** | **Light mode** |
| <img src="docs/wishlist.png" width="200" alt="Wishlist"> | <img src="docs/add_kit.png" width="200" alt="Add a kit"> | <img src="docs/edit_kit.png" width="200" alt="Edit a kit"> | <img src="docs/light_mode.png" width="200" alt="Home in the light Paper theme"> |

---

## 📥 Download

Model Stash isn't on the Play Store. Each version is published as a signed APK on the **[Releases page](https://github.com/SarthakBharad-AndroidStudio/model-stash/releases/latest)**.

| | |
| --- | --- |
| 🏷️ **Latest version** | **1.10** |
| 📦 **File** | `model-stash-v1.10.apk` |
| 📱 **Requires** | Android 8.0 or later |
| 🆔 **Package** | `com.sarthak.modelstash` |

### Install
1. On your Android phone, open the [latest release](https://github.com/SarthakBharad-AndroidStudio/model-stash/releases/latest) and download the `.apk` under **Assets**.
2. Open the downloaded file. If Android asks, allow your browser to **install unknown apps**.
3. Tap **Install**. If Play Protect warns about an unknown developer, tap **More details → Install anyway**.

### Update
Download the newer APK from the Releases page and install it over the existing app. Your kits and photos are kept.

> [!WARNING]
> **Don't uninstall first.** Uninstalling deletes the app's database and photos. To be safe, export your list first (**Import & export → Export to spreadsheet**), or sign in so it's backed up online (photos excepted).

---

## ✨ Features

### 📦 Your stash
- **Add a kit in seconds:** name, scale, brand, kit number, price, description and photos. Only the name is required.
- **One-tap scales:** chips for 1:24, 1:35, 1:48, 1:72, 1:144, 1:350 and 1:700. Typed scales are tidied, so `72`, `1/72` and `1:72` all become `1:72`.
- **"Do I own it?" search:** the Catalogue searches name, brand, kit number and scale as you type. A card answers clearly: *You own "…"*, *You don't own "…" yet* (with an **Add it** button that pre-fills the name), how many kits partly match, or *Did you mean…?* for close matches.
- **Search that forgives how you type:** spaces, hyphens, dots, accents and capitals are ignored (*f14* finds *F-14D*, *bf109* finds *Bf 109*), words can come in any order (*hasegawa tomcat*), *1/48* or *1:72* narrows to a scale, and a single typo in a word of five letters or more is forgiven (*hasegwa* finds *Hasegawa*), but only when nothing matches as typed. Kit numbers and short words must be exact, so *61115* never turns up kit *61114*.
- **Duplicate warning:** saving a kit you already have (same brand and kit number, or same name at a matching scale) shows *You may already have this kit*, with **Save anyway**, **Open it** or **Cancel**. A 1/48 and a 1/72 Tomcat count as different kits.
- **Price:** an optional price in euros for any kit. Type it however you like (`24,99`, `24.99` or `€ 25`). It shows under the cover and on the kit's page.
- **Sorting:** A–Z, Newest, Scale (largest models first) or Price (most expensive first, kits without a price last).
- **Multi-select:** hold a cover in the Catalogue or Wishlist to start selecting, then tap more. The toolbar turns into *3 selected* with **Select all**, **Set build status**, **Move to stash** (Wishlist) and **Delete**.
- **Delete with undo:** deleting is instant, and *Deleted "…" · UNDO* gives you a few seconds to bring the kit back with all its photos.
- **Never lose an edit by accident:** leaving the add/edit screen with unsaved changes asks *Discard changes?*

### 🖼️ Photos
- **Up to six photos per kit**, from the camera or the gallery. The gallery picks several at once, and only as many as still fit.
- **Your own labels:** tag each photo **Box Art**, **Finished Build** or **Other**, or leave it unlabelled. The app never labels for you.
- **Arrange them:** hold and drag to reorder, or tap **Make cover**. The first photo is the cover you see everywhere.
- **Swipeable carousel** on the kit's page, with a badge (*Box Art · 2 of 4*) and page dots.
- **Full-screen viewer:** tap a photo on the kit's page. Pinch or double-tap to zoom in (up to 5×), drag to look around, swipe between photos, tap to hide the controls.
- **Sensible sizes:** new photos are stored at most 2560 px on their long side (about 0.5 MB each) and always upright. They stay sharp on a phone screen, and a stash of 50 kits with 6 photos each takes around 150 MB instead of a few GB.
- **Robust import:** photos that can't be read (a cloud photo not yet on the phone, a file that isn't a picture) are skipped with a message instead of crashing. *Adding 3 photos…* shows while they copy, and rotating the phone doesn't lose them.
- Photos are copied into the app's private storage, so deleting them from your gallery doesn't affect the app.

### 🛠️ Build progress
- **Build status** for every owned kit: **Unbuilt**, **On the bench** or **Completed**.
- **Change it in two taps** with the **Status** row on the kit's page, or for many kits at once with multi-select.
- **See it at a glance:** covers carry a small ▶ (on the bench) or ✓ (completed).
- **Stage tabs in the Catalogue:** All, Unbuilt, On the bench or Completed, on top of search and sorting.
- **On the bench** row on the home screen, showing what you're working on now and for how long.

### 📅 Build diary
- **It fills itself in:** moving a kit to *On the bench* saves today as its start date, and *Completed* saves today as its finish date.
- **The Diary tab** lists every start and finish, newest first and grouped by month. Tap an entry to open the kit.
- **This year in numbers:** kits finished, kits started, what's on the bench, and your average build time.
- **Fix or backfill dates:** set or clear both dates on the edit screen. They can't be in the future, and a finish can't come before its start.
- Dates also show in the Catalogue (*Dec 2 – 13 · 12 days*) and on the kit's page.

### 🛒 Wishlist
- A **separate list** for kits you want to buy, with the same add screen, photos, prices and import.
- **I bought it** moves a kit from the Wishlist into your stash, keeping its photos, notes and link. Select several to move them all at once.
- Wishlist kits stay out of the stash numbers and the search.

### 📊 Home dashboard
- **Your stash in numbers:** total models (counting up when it changes), number of brands, most common scale, and kits added in the last 30 days.
- **Progress bar:** how much of your stash is built, on the bench or still in the box, with a line like *3 built · 1 on the bench*.
- **Every number leads somewhere:** tap the total for the full Catalogue, the top scale for a scale-sorted list, *Last 30 days* for newest first, or **Brands** for every brand with its kits underneath.
- **On the bench** and **Recently added** rows to swipe through.

### 📄 Import & export (CSV)
Tap the ⇅ icon in the toolbar to open **Import & export**:
- **Export to spreadsheet (CSV):** every kit in your stash and wishlist, with every field, saved wherever you choose. The menu shows when you last exported. [More below](#-import--export).
- **Import from spreadsheet (CSV):** adds the kits from a CSV, your own export or a list you keep elsewhere, and skips the ones you already have.

### ☁️ Account & online backup
Tap the person icon in the toolbar to open **Account**:
- **Sign in with Google or email:** email accounts confirm their address with a link before the first backup. **Forgot password?** sends a reset link.
- **Automatic backup:** your stash and wishlist, every field, saved online about 20 seconds after each change. The Account screen shows *Backed up 5 minutes ago · 42 kits*.
- **Restore offer:** after signing in on a new phone or after reinstalling, restore your kits in one tap. Kits already on the phone are skipped.
- **Safety pauses:** if another phone saved a newer backup, or this phone's list is empty, backup pauses and asks: **Restore it here** or **Use this phone's list**.
- **Sign out** keeps your kits; **Delete account** removes the online backup and the account. [More below](#-accounts--online-backup).

### 🔗 Importing
- **Scalemates link import:** share a Scalemates kit page from your browser to Model Stash, or paste the link. The app reads that one page and fills in name, kit number, brand and scale. [Why only a link?](#-why-scalemates-is-a-link-import)
- **CSV import** for a whole list at once. [Format below](#-import--export).
- Manual entry always works too, including for small-batch kits that aren't listed anywhere.

### 🚀 Shortcuts
Long-press the app icon (or drag a shortcut onto your home screen):
- **Search:** opens the Catalogue with the search field focused and the keyboard up.
- **Add kit** and **Wishlist:** go straight to the add screen. Back lands in the app.

### 🎨 Look and feel
- **Box art first:** flat covers with thin outlines, and as little as possible around them.
- **Two themes:** *Midnight* (dark, the default) and *Paper* (light), or **Follow system**.
- **Full-screen wipe transitions:** every new screen slides in from the right over the current one, and back slides it away again. Tabs wipe in from the side they sit on in the bottom bar.
- **Natural navigation:** back on Catalogue, Wishlist or Diary returns to Home; back while selecting clears the selection. Tapping the tab you're already on scrolls it to the top.
- **Small touches:** covers shrink slightly when pressed, light haptic ticks, a + button in the middle of the bottom bar, and a splash screen with the app's logo.
- Edge-to-edge layout and an adaptive, themed launcher icon (Android 13+).

---

## 📄 Import & export

Your list can be saved as a spreadsheet and read back in. Export now and then and keep the file somewhere safe (Drive, your PC, an email to yourself), or sign in for the [automatic online backup](#-accounts--online-backup), which saves the same information for you.

> [!IMPORTANT]
> A CSV holds your **list**, not the **photos**. When you set up a new phone, Android's "copy apps and data" transfer brings the photos along too.

### Export
**Import & export → Export to spreadsheet (CSV)** writes every kit, stash first and then wishlist, A–Z:

```csv
name,number,brand,scale,price,status,started,finished,list,description,link,added
Grumman F-14D Tomcat,61114,Tamiya,1:48,89.00,On the bench,2026-12-11,,Stash,,https://www.scalemates.com/kits/…,2026-11-02
```

The file is UTF-8 with a byte-order mark, so Excel shows umlauts and accents correctly.

### Import
**Import & export → Import from spreadsheet (CSV)** reads an exported file back with **every field**: name, kit number, brand, scale, price, build status, start and finish dates, which list it's on, description, Scalemates link and the date it was added. Files exported by older versions work too. It also reads lists you keep yourself:

```csv
name,number,brand,scale
Russian Heavy Tank JS-2 Model 1944 ChKZ,32571,Tamiya,1:48
```

- Only `name` is required. Rows without a name are skipped.
- **Kits you already have are skipped:** same brand and kit number, or same name at a matching scale. Importing the same file twice adds nothing, and the message says how many were skipped.
- With a header row the columns can be in any order, and common spellings work: *Kit No.*, *Kit number*, *Manufacturer*, *Maker*, *Ratio*, *Stage*, *Notes*, *URL*, *Start date*, *Date added*.
- Without a header, the order `name, number, brand, scale` is assumed.
- Prices are read as euros, with a comma or a point.
- Any other column is ignored, so you can use a spreadsheet you already keep.
- Quoted commas, semicolons (German Excel) and Windows line endings all work.
- Rows that say which list they're on go there. Other rows go to the **Wishlist** if you import from the Wishlist tab, otherwise to your stash.

### Moving to a new phone
**With an account:** install Model Stash on the new phone, tap the person icon, sign in and tap **Restore**. Your kits come back; photos aren't part of the online backup.

**Without an account:**
1. On the old phone: **Import & export → Export to spreadsheet** and save the file to Drive (or send it to yourself).
2. On the new phone: install Model Stash, then **Import & export → Import from spreadsheet** and pick that file.

Android's automatic Google backup also saves your kit list and settings, but not the photos (Google limits each app to 25 MB). Android's phone-to-phone transfer takes the photos too.

---

## 🔐 Accounts & online backup

Accounts are **optional**. They exist for one thing: a copy of your kit list online, so a new phone or a reinstall doesn't start from zero.

### How it works
- **Sign-in** uses [Firebase Authentication](https://firebase.google.com/docs/auth): Google sign-in through Android's Credential Manager, or an email address with a password of 15 to 128 characters. Passwords are handled by Firebase; the app never stores them. Email accounts must confirm their address before anything is backed up.
- **Your backup is one document** in Cloud Firestore, `backups/{your user id}`. It holds your whole list as CSV text, in the same format as **Export to spreadsheet** (with English labels, so it restores on a phone in any language), plus the kit count, a SHA-256 fingerprint of the list, the name of the phone that saved it, and the server's time. Very large lists are stored gzip-compressed.
- **When it's saved:** about 20 seconds after a change, so an import or a multi-select edit becomes one upload. If the list is identical to the last backup, nothing is sent. Without a connection, Android's WorkManager runs the backup as soon as there is one, even if the app is closed.
- **Restore** works like a CSV import: kits already on the phone are skipped, and nothing on the phone is changed or deleted.

### Safety rules
- **Nothing is backed up on a new phone until you've answered the restore offer**, so signing in can never overwrite your backup before you could restore it.
- **A newer backup from another phone is never overwritten silently.** Backup pauses, and the Account screen names that phone and when it saved.
- **An empty list never replaces a backup that has kits.**
- In both pause cases you choose: **Restore it here** (merge) or **Use this phone's list** (replace, after a warning).

### Privacy
- Only your own account can read, change or delete your backup. The Firestore security rules ([`firebase/firestore.rules`](firebase/firestore.rules)) allow nothing else: no listing of other users, no extra fields, and the time comes from Google's server.
- The backup is stored in Google's Frankfurt region (`europe-west3`). Accounts are managed by Firebase Authentication.
- **Photos are never uploaded.** No ads, no analytics, and Firebase Analytics isn't included.
- **Sign out** stops the backup and keeps your kits on the phone. **Delete account** deletes the online backup and then the account.

---

## 🧰 Tech stack

| | |
| --- | --- |
| **Language** | Java |
| **Min SDK** | 26 (Android 8.0) |
| **UI** | Material Components 3, ViewPager2, RecyclerView |
| **Data** | Room (SQLite), LiveData, ViewModel |
| **Images** | Glide; photo resizing with Android's own `BitmapFactory` |
| **Files** | Storage Access Framework (CSV export & import), photo picker |
| **Splash / shortcuts** | AndroidX Core SplashScreen, ShortcutManagerCompat |
| **Accounts & backup** | Firebase Authentication (Google, email), Cloud Firestore, AndroidX Credential Manager + Sign in with Google |
| **Background work** | WorkManager (the automatic backup) |
| **Tests** | JUnit 4 (JVM unit tests) and AndroidX instrumented tests |

CSV, photo resizing, the zoom viewer, the search, prices and the build diary use plain Java and the Android SDK, with no extra libraries. Firebase is used only for the optional accounts and backup.

---

## 🏗️ Architecture

```mermaid
flowchart TD
    UI["Activities & Fragments<br/>Home · Catalogue · Wishlist · Diary · Brands · Detail · Viewer · Add/Edit"] --> VM["MainViewModel<br/>(LiveData + KitSearch)"]
    UI --> IVM["PhotoImportViewModel<br/>copies & resizes photos"]
    UI --> DVM["DataTaskViewModel<br/>CSV export · import"]
    UI --> REPO[ModelRepository]
    VM --> REPO
    IVM --> PS
    DVM --> DAO
    DVM --> CSV
    REPO --> DAO["ModelDao (Room)"]
    DAO --> DB1[("models")]
    DAO --> DB2[("model_photos")]
    REPO --> PS["PhotoStorage + PhotoCompressor<br/>files/photos/*.jpg"]
    UI --> SM["ScalematesFetcher<br/>+ ScalematesParser"]
    UI --> CSV["CsvImport · CsvExport"]
    UI --> ACC["AccountActivity<br/>sign in · restore · status"]
    REPO -. list changed .-> SCH["BackupScheduler → BackupWorker<br/>(WorkManager)"]
    SCH --> BCSV["BackupCsv + BackupDecision"]
    BCSV --> CSV
    ACC --> AUTH[("Firebase Auth")]
    SCH --> FS[("Firestore<br/>backups/{uid}")]
    ACC --> FS

    classDef navy fill:#0D1C42,stroke:#22396F,color:#FCF1D0
    classDef store fill:#22396F,stroke:#FCF1D0,color:#FCF1D0
    class UI,VM,IVM,DVM,REPO,DAO,SM,CSV,ACC,SCH,BCSV navy
    class DB1,DB2,PS,AUTH,FS store
```

- Screens never touch the database directly. They go through `ModelRepository`, which does all writes on a background thread.
- Queries return `LiveData`, so every list updates itself when the data changes, including after an import.
- A kit and its photos are saved in **one transaction**. Photo files are deleted only after the database write succeeds, so a crash can't lose a photo that's still in use.
- **Long jobs live in ViewModels** (photo copying, CSV export and import), so they keep running and report back when the screen rotates.
- **Undo delete** keeps the photo files until the undo chance has passed. A tidy-up at start-up removes files that nothing refers to any more, but only ones older than a day.
- `models.photo_path` always mirrors the cover photo, so every cover shows up without an extra query.
- **Prices are whole cents and build dates are whole days**, so rounding and time zones never change them.
- **The online backup watches the lists, not the screens:** `BackupScheduler` observes the stash and wishlist, so every change from any screen schedules a backup, and `BackupWorker` decides with `BackupDecision` whether to upload, skip or pause. Both decisions and the CSV format are plain Java with unit tests.
- **Search runs in memory** (`KitSearch`): the stash is prepared once whenever it changes, then each keystroke only compares letters and digits, which takes a few milliseconds even for thousands of kits.

---

## 📁 Project structure

<details>
<summary><b>Show the source tree</b></summary>

```
app/src/main/java/com/sarthak/modelstash/
├── MainActivity.java            Home screen: toolbar, tabs, + button, selection bar, Import & export menu, Account
├── ModelStashApp.java           Theme, wipe transitions, launcher shortcuts, photo tidy-up, backup watching
├── account/
│   ├── BackupCsv.java           The backup's content: CSV in a fixed order, SHA-256, gzip for big lists
│   ├── BackupDecision.java      Upload, skip, or pause (newer backup elsewhere / empty list)
│   ├── BackupPrefs.java         What this phone remembers about the backup (not in Android's own backup)
│   ├── CloudBackup.java         Reads, writes and deletes backups/{uid} in Firestore
│   ├── BackupScheduler.java     Schedules a backup ~20 s after a change
│   ├── BackupWorker.java        One backup run (WorkManager)
│   ├── BackupRestore.java       Restores like a CSV import, skipping kits you have
│   ├── GoogleSignIn.java        Continue with Google (Credential Manager)
│   └── AuthErrors.java          Firebase errors as plain sentences
├── data/
│   ├── ModelKit.java            Entity: one kit
│   ├── ModelPhoto.java          Entity: one photo of a kit (path, label, position)
│   ├── ModelDao.java            Every query
│   ├── AppDatabase.java         Room database + migrations
│   └── ModelRepository.java     The single entry point the screens use (incl. undo delete)
├── scalemates/
│   ├── KitInfo.java
│   ├── ScalematesParser.java    Reads one kit page's title and description
│   └── ScalematesFetcher.java   Downloads that one page
├── ui/
│   ├── MainViewModel.java       Lists for the tabs; search, stage filter and sort
│   ├── DashboardFragment.java   Home tab
│   ├── CatalogueFragment.java   Search, sort, stage filter, "do I own it?", multi-select
│   ├── WishlistFragment.java    Wishlist, multi-select
│   ├── DiaryFragment.java       Build diary tab (with DiaryAdapter, DiaryText)
│   ├── KitSelection.java        The selection bar's actions
│   ├── AccountActivity.java     Sign in, confirm email, restore offer, backup status, sign out, delete account
│   ├── BrandsActivity.java      Every brand, expandable to its kits
│   ├── ModelDetailActivity.java Photo carousel and details
│   ├── PhotoViewerActivity.java Full-screen photos
│   ├── ZoomImageView.java       Pinch, drag and double-tap zoom
│   ├── AddEditModelActivity.java  Add/edit, duplicate warning, discard check
│   ├── PhotoImportViewModel.java  Copies and resizes new photos in the background
│   ├── DataTaskViewModel.java     Runs CSV export / import in the background
│   ├── UndoDeleteSnackbar.java    "Deleted … · UNDO"
│   ├── ModelAdapter.java, BrandAdapter.java
│   ├── PhotoStripAdapter.java   Photo tiles on the edit screen
│   └── PhotoPagerAdapter.java   Carousel pages
└── util/
    ├── BuildStatus.java, PhotoLabel.java, PhotoDraft.java
    ├── ScaleFormat.java, ModelSort.java, StashStats.java, BrandGroups.java
    ├── CsvImport.java, CsvExport.java, CsvTable.java
    ├── KitSearch.java           The Catalogue search (punctuation, accents, scale, typos)
    ├── BuildDiary.java          Start and finish dates: the rules, the timeline, the year's numbers
    ├── Price.java               Reads and shows prices in euros
    ├── DuplicateFinder.java, FormSnapshot.java
    ├── PhotoStorage.java, PhotoCompressor.java, ImageSizing.java
    ├── AppShortcuts.java
    └── ThemePrefs.java, Haptics.java, InsetsHelper.java

firebase/firestore.rules         Security rules for the backup documents (paste into the Firebase console)
```

</details>

---

## 🗄️ Database

The database is called `model_stash.db` and is at **version 7**. Every schema change comes with a Room migration, so updating the app never wipes your stash.

| Version | Change |
| :---: | --- |
| 1 | `models` table |
| 2 | `wishlist` flag |
| 3 | `kit_number` |
| 4 | `build_status` (0 Unbuilt, 1 On the bench, 2 Completed) |
| 5 | `model_photos` table: up to six photos per kit, each with a label and position. The photo each kit already had becomes its unlabelled cover. |
| 6 | `price_cents`: price in euro cents, empty when there is none |
| 7 | `build_started` and `build_finished`: the build diary dates |

Photos are stored as **files** in the app's private folder. The database keeps only their paths, so it stays small and fast.

Accounts and the online backup (1.10) didn't change the database: the backup is built from it on the fly.

---

## 🌐 Why Scalemates is a link import

Scalemates has no public API. Its `robots.txt` blocks automated access to search, its AJAX endpoints and its product images. So Model Stash never searches or copies their catalogue. It loads **one public kit page**, only when you share or paste its link, reads the page title and description, and identifies itself with an honest User-Agent. It never downloads box art; the photos are yours to add.

---

## 🚀 Getting started

### Requirements
- Android Studio (a recent stable version)
- An Android phone or emulator running Android 8.0 or later, with Google Play services for Google sign-in
- A free Firebase project of your own (the app's Firebase config isn't in the repository)

### Build and run
1. Clone the repository:
   ```bash
   git clone https://github.com/SarthakBharad-AndroidStudio/model-stash.git
   ```
2. Create a Firebase project on the free Spark plan:
   - add two Android apps, `com.sarthak.modelstash` and `com.sarthak.modelstash.debug`, each with the SHA-1 of the key it's signed with (`.\gradlew signingReport` shows the debug one);
   - in **Authentication**, turn on **Email/Password** and **Google**;
   - create a **Firestore** database (Standard, `(default)`) and publish the rules from [`firebase/firestore.rules`](firebase/firestore.rules);
   - download `google-services.json` and put it in `app/`. It's git-ignored, so it never ends up in the repository.
3. Open the folder in Android Studio and let Gradle sync.
4. Press **Run ▶**.

> [!NOTE]
> Debug builds install as a separate app (`com.sarthak.modelstash.debug`) with their own empty database, so testing never touches your real collection.

### Release build
1. Raise `versionCode` (by 1) and `versionName` in `app/build.gradle.kts`.
2. **Build → Generate Signed App Bundle or APK… → APK**, build variant **release**, signed with your own key.
3. The APK is written to `app/build/outputs/apk/release/app-release.apk`. Copy it out and rename it, e.g. `app/release/model-stash-v1.10.apk` (`app/release/` is git-ignored).
4. Commit and push the version bump, then create a GitHub release tagged `vX.Y` on `main` with the APK attached.

> [!IMPORTANT]
> Keep the keystore file and its passwords outside the repository and backed up, for example in a password manager and on an encrypted drive. Every future update must be signed with the same key, or Android won't install it over the old version. The release key's SHA-1 must also be registered in Firebase, or Google sign-in fails in release builds.

---

## 🏷️ Releases

| Version | Date | Notes |
| :---: | :---: | --- |
| [**1.10**](https://github.com/SarthakBharad-AndroidStudio/model-stash/releases/tag/v1.10) | December 2026 | Optional accounts (Google or email) with an automatic online backup of your kit list, a restore offer on a new phone, and safety pauses so two phones or an empty list never overwrite a backup. |
| [**1.9**](https://github.com/SarthakBharad-AndroidStudio/model-stash/releases/tag/v1.9) | December 2026 | A redesign around your box art, a build diary with start and finish dates, prices in euros, a new bottom bar with a Diary tab, and prices and dates in the CSV. |
| [**1.6**](https://github.com/SarthakBharad-AndroidStudio/model-stash/releases/tag/v1.6) | November 2026 | Smarter search (ignores punctuation and accents, several words, scales, forgives a typo), export & import your whole list as CSV, smaller photos, duplicate warning, *Discard changes?*, full-screen photo viewer with zoom, undo delete, app icon shortcuts, multi-select, and a fix for crashes when adding several photos from the gallery. |
| [**1.5**](https://github.com/SarthakBharad-AndroidStudio/model-stash/releases/tag/v1.5) | November 2026 | First public release on GitHub: catalogue, wishlist, build status, photo carousel with labels, Scalemates link import, CSV import, Midnight and Paper themes. |

---

## 🧪 Tests

**JVM unit tests** (no phone needed) cover the logic: the search (punctuation, accents, several words, scales, typos, and what must stay exact), scale parsing, price parsing, the build diary (dates, build lengths, the timeline and the year's numbers), Scalemates page parsing, stats and sorting, the CSV exporter and importer (round trip of every field, common column spellings, old four-column files, skipping kits you already have), the duplicate rules, the online backup (its CSV format, identical lists giving identical fingerprints, compression of large lists, and the rules for when a backup uploads, skips or pauses), the unsaved-changes check, photo sizing, and the photo list (six-photo limit, cover, reordering, labels).

In Android Studio, right-click `app/src/test/java` → **Run 'Tests in …'**, or from the terminal:

```bash
./gradlew test
```

On Windows PowerShell, use `.\gradlew test`.

**Instrumented tests** (on a phone or emulator) check:

- **Photo resizing:** big photos resized to 2560 px, small ones and non-pictures left alone.
- **Gallery import:** good photos arrive, bad ones are skipped, and nothing is left behind.

Right-click `app/src/androidTest/java` → **Run**.

---

## 🙏 Credits

- Inspired by [Model Workshop Manager](https://github.com/Lucifix/model-workshop-manager), slimmed down to just tracking the kits you own.
- Fonts: **Tanker** (app name), **Excon** (headings) and **Satoshi** (text), from [Fontshare](https://www.fontshare.com/).
- Kit details via [Scalemates](https://www.scalemates.com/), one page at a time, only on request.
- Accounts and online backup by [Firebase](https://firebase.google.com/).

---

<div align="center">

Made by **Sarthak** · Released under the [MIT License](LICENSE)

</div>