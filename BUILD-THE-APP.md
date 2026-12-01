# Building SmartDB.apk

You only do this once. The result is a single file, `SmartDB.apk`, which you
drop into the same folder as `selector.py`. From then on the dashboard offers
it as a download and nothing here needs touching again.

Pick **one** of the two ways below.

---

## Way 1 — GitHub builds it for you (nothing to install)

Best if you don't want a 1 GB download on the laptop.

1. Make a free GitHub account if you don't have one.
2. Make a new repository. Private is fine.
3. Upload this whole `android` folder to it — the files, not the folder itself,
   so that `settings.gradle` sits at the top of the repository.
   On the GitHub website: **Add file → Upload files**, then drag everything in.
4. Go to the **Actions** tab. The build starts by itself within a minute.
   It takes about three minutes the first time.
5. When the green tick appears, click the run, scroll to **Artifacts**, and
   download **SmartDB-apk**. It arrives as a zip.
6. Unzip it. Inside is `SmartDB.apk`.
7. Put `SmartDB.apk` next to `selector.py` on the laptop.

If a build ever fails, the log is on that same page and says which step broke.

---

## Way 2 — Android Studio on the laptop

Best if you already have it, or want to change the app later.

1. Install Android Studio from `developer.android.com/studio`.
2. **File → Open**, choose this `android` folder.
3. Wait for it to finish the first sync. It downloads the build tools itself.
4. **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. When it finishes, click **locate** in the notification. The file is
   `app/build/outputs/apk/debug/app-debug.apk`.
6. Rename it to `SmartDB.apk` and put it next to `selector.py`.

---

## Installing it on the phone

1. Start Smart DB on the laptop as usual.
2. On the phone, open the dashboard — scan the QR from **Open on your phone**,
   or type the address.
3. Either tap **Get the Smart DB app** under the sign-in box, or sign in and go
   to **Settings → The phone app → Download SmartDB.apk**.
4. Android will say the file can harm your device and ask whether to allow
   installs from your browser. That warning appears for every app that does not
   come from the Play Store. Allow it, then tap **Install**.
5. Open Smart DB. It asks for the laptop's address once — the same address the
   QR code points at, shown on the Settings page. Type it and tap **Connect**.

After that it opens straight to the dashboard.

---

## Things worth knowing

**The app is a window, not a second program.** It shows the same
`index.html` your laptop serves. Change the dashboard and the app changes with
it — no rebuild. You only rebuild the APK if you change something in
`MainActivity.java`.

**The laptop still has to be running.** The phone talks to the laptop, and the
laptop talks to the board over USB. If `START.bat` is not running, the app says
so instead of showing a blank screen.

**The address can change.** Home routers hand out a different address to the
laptop now and then. If the app stops connecting, tap **Change the address**
on its error screen and put in the new one. To stop it happening at all, set a
fixed address for the laptop in your router settings — that steadies the QR
code too.

**It is signed with a debug key.** That is normal for an app you install
yourself and is why Android asks about unknown sources. It is not suitable for
the Play Store, which you do not need here.

**The download is not behind the login.** Android hands downloads to its own
download manager, which does not carry your browser's session, so a locked
download would simply fail. The APK holds no readings and no password — it is
an empty window that asks for an address and then shows the same sign-in screen
as the browser.
