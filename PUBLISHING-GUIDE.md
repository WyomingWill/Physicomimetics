# Physicomimetics: Publishing and Update Guide

A step-by-step guide for William Spears, written during the first Google Play release
(December 2026). It covers how to make a new version of the app with Claude's help,
test it, and get it onto Google Play.

**Key facts**

| | |
|---|---|
| Play Store app ID (package name) | `com.wyomingwill.physicomimetics` (permanent, never change it) |
| Play Console account | williammspears@gmail.com |
| Feedback / contact email | artificialphysics@gmail.com |
| Project folder on your computer | `~/AndroidStudioProjects/Physicomimetics-play` |
| Upload key (keystore) | `~/keys/physicomimetics-upload.jks`, alias `upload` |
| Tester Google Group | https://groups.google.com/g/physicomimetics-testers |
| Tester opt-in link | https://play.google.com/apps/testing/com.wyomingwill.physicomimetics |
| Privacy policy | https://github.com/WyomingWill/Physicomimetics/blob/main/PRIVACY.md |
| Store text, icon, graphics, screenshots | `play-store/` folder in this repo |

> **Back up the keystore file and its password.** Every future update must be signed
> with it. If it is lost, Google can reset the upload key, but that takes days.

---

## 1. Starting a new chat with Claude

1. Start a chat with the **WyomingWill/Physicomimetics** GitHub repository connected.
2. Say something like: *"Read CLAUDE.md and PUBLISHING-GUIDE.md. I want to change X."*
   Attach phone screenshots when the change is about how something looks.
3. `CLAUDE.md` holds the project's technical notes and current release status, so a new
   chat starts out knowing where things stand. Ask Claude to update its status section
   whenever something important changes (testers reached 12, production approved, etc.).

---

## 2. Making a new version of the app (the update cycle)

### 2a. Claude makes the change on GitHub
Claude edits the code on a new **branch** and opens a **pull request** (PR), a proposed
change you can review. For every version that goes to Google Play, Claude also raises
the version numbers in `app/build.gradle`:

```
versionCode 2        <- must be higher than every earlier upload (1 is used)
versionName "1.1"    <- what users see; any text you like
```

If you upload a bundle without a higher `versionCode`, Play Console rejects it.

### 2b. You merge the pull request
1. Open the PR link Claude gives you (github.com/WyomingWill/Physicomimetics/pull/N).
2. Scroll down and click **Merge pull request**, then **Confirm merge**.
3. The purple **Merged** label means the change is on the `main` branch.

### 2c. Get the change into Android Studio
1. Open the project (`Physicomimetics-play`) in Android Studio.
2. Top menu: **Git → Pull…** then click **Pull**.
3. Wait for Gradle sync to finish (progress bar at the bottom).
4. If Android Studio offers to upgrade the Android Gradle Plugin, say no unless
   Claude recommends it. Version 9.x changes how Kotlin projects are set up.

### 2d. Test on your phone and tablet
1. Pick your device in the dropdown next to the green **▶ Run** button, then click it.
   (Or install the APK from `app/build/outputs/apk/debug/app-debug.apk` with KDE Connect.)
2. Try the changed screens. Check that tab titles sit below the status bar and nothing
   is hidden behind the bottom navigation bar.
3. Take screenshots (Power + Volume Down) if something looks wrong, and send them to Claude.

Note: a copy installed from Android Studio is signed differently from the Play Store
copy. If the Play Store refuses to install over it, uninstall the Android Studio copy first.

### 2e. Build the signed upload file
1. **Build → Generate Signed App Bundle or APK…**
2. **Android App Bundle → Next.**
3. Key store path `~/keys/physicomimetics-upload.jks`, alias `upload`, your password.
4. **Next → release → Create.**
5. Click **locate** in the notification. The file is
   `~/AndroidStudioProjects/Physicomimetics-play/app/release/app-release.aab`.
   Check its date and time: it must be from after your Git Pull.

### 2f. Upload to Google Play (closed testing)
1. Play Console (play.google.com/console) → Physicomimetics →
   **Test and release → Testing → Closed testing → Manage track** (the "Closed testing - Alpha" row).
2. Click **Create new release**.
3. **Upload** the `app-release.aab`.
4. Write short **release notes** (what changed), e.g. "Smaller text on the Info tabs."
5. **Next**, then **Save**. A yellow warning about a "deobfuscation file" is harmless.
6. Go to **Publishing overview** in the left menu and click
   **Send changes for review**. Nothing goes to Google until you do this.
7. Review usually takes from 30 minutes to a few days. With managed publishing off,
   approved changes go live automatically: watch for the "App update published"
   notification (the bell icon) or "Last published on" changing at the top of
   Publishing overview. Google does not always send an email.

Testers get the new version through normal Play Store updates.

---

## 3. Testers

### Where things are
- **Tester access:** Closed testing → Manage track → **Testers** tab. It uses the
  Google Group `physicomimetics-testers@googlegroups.com` (it is either email lists or
  Google Groups, not both).
- **Countries:** Closed testing → Manage track → **Countries / regions**. All countries
  plus "Rest of world" are selected, so testers anywhere can install.
- **Count of testers:** Play Console **Dashboard** (home icon) → Production section →
  "X testers currently opted-in". The number can lag by up to a day.

Any change to testers or countries must also be sent from **Publishing overview →
Send changes for review**, or it does not take effect.

### Adding a tester
Either send them both links (the Google Group, then the opt-in link) or add them
yourself: groups.google.com → physicomimetics-testers → People → Members →
**Add members**, tick **Directly add members**, then send them only the opt-in link.
They must use the Gmail account that is signed into the Play Store on their Android
device.

### The 12 testers / 14 days rule
Personal developer accounts must have **at least 12 testers who have each been opted in
continuously for at least 14 days** before applying for production. In practice: the
date your 12th tester joins, plus 14 days. Keep 14-15 testers so a dropout or two does
not reset anything. A replacement tester starts their own 14 days.

### Feedback
- Google Group: testers can post and reply (new members' first posts are moderated;
  approve them under Conversations → Pending). Replies go to the whole group.
- Play Console: **Monitor and improve → Ratings and reviews → Testing feedback**
  shows private feedback testers leave on the app's Play Store page.
- Email: artificialphysics@gmail.com.
Keep notes of feedback and what you changed because of it. Google asks about this
when you apply for production.

### Tester swaps (Reddit)
Posts in r/AndroidAppTesters and r/GooglePlayClosedTest. In a swap you join other
developers' tests and keep their apps installed for 14 days, opening them every few
days. Their apps are installed in a **separate user** on your tablet (Settings → Users)
so they cannot see your own files. Only ever give a Gmail address: never a password,
verification code or payment. Ignore offers to sell testers.

---

## 4. Applying for production (making the app public)

1. When the Dashboard shows the 12 testers / 14 days requirement as met, click
   **Apply for production** on the Dashboard.
2. Google asks questions about the closed test: how testers were recruited, how they
   used the app, what feedback you got, and what you changed. Answer concretely and
   truthfully; Claude can help you draft the answers. Vague answers get rejected.
3. Review can take several days. After approval, create a release on the
   **Production** track (or use **Promote release** from closed testing) and send it
   for review. That is when the app becomes public on Google Play.

After that, the normal routine for updates: test in closed testing first, then promote
the same release to production.

---

## 5. Things to remember

- **Every upload needs a higher versionCode.**
- **Keep the keystore and password backed up.** Never put them on GitHub (the project
  ignores them automatically).
- **Store listing:** if the app's look changes a lot, update the screenshots under
  Grow users → Store presence → Store listings (copies live in `play-store/screenshots/`).
- **Yearly target API deadline:** Google raises the required Android version (target
  API level) every year, usually by August 31. Apps that fall behind stop being offered
  to new users on newer phones. Around mid-year, ask Claude to check the current
  requirement and raise `targetSdk` if needed (currently 36).
- **Keep the account active.** Google closes developer accounts that look unused.
  Publishing updates and logging into Play Console at least every few months avoids this.
- **Policy emails:** Google sends notices about policy changes, Data safety, and so on.
  Most need no action, but anything titled "action required" or "policy status" should
  be read and, if unclear, shown to Claude.
- **Privacy:** the app has no permissions, network access, ads or analytics. Adding any
  of these requires updating the Data safety form in Play Console and `PRIVACY.md` first.
- **AI labels:** Reddit and some stores ask whether media was created with AI. The
  phone screenshots are real; the feature graphic was drawn by a program Claude wrote.

## 6. Timeline so far

| Date | Event |
|---|---|
| 2026-12-03 | Google warned the account would close as unused (deadline 2027-01-02) |
| 2026-12-04 | App prepared, first closed testing release (version 1, "1.0") submitted and approved the same day |
| 2026-12-29 | Tester Google Group created and attached; test opened to all countries; LinkedIn and Reddit posts |
| 2026-12-30 | Group set up for public (members-only) feedback; 8 members |
