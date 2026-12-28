# Liquid Glass Widget — Lark Player now-playing widget

A black, glass-styled Android home-screen widget that reads Lark Player's
currently-playing track through Android's standard media-session APIs and
sends real play / pause / skip commands back to it.

## What this actually is, and isn't

- **Real functionality.** The widget does not fake anything. It reads the
  live `MediaController` that Lark Player publishes (the same mechanism
  every compliant Android music app uses for lock-screen and Bluetooth
  controls) and calls the real transport controls on it.
- **Approximated visuals, not true blur.** Home-screen widgets are built
  from `RemoteViews`, a constrained view system with no live Gaussian blur
  or refraction and no arbitrary animation. `widget_background.xml` fakes
  the glass look with a dark gradient card, a 1dp silver stroke, and a
  soft diagonal highlight layer. It reads as premium dark glass, not a
  literal frosted-glass render.

## Project layout

```
LiquidGlassWidget/
  app/src/main/java/com/example/liquidglasswidget/
    MainActivity.kt                     one-time setup screen
    MediaNotificationListenerService.kt reads Lark Player's MediaSession
    NowPlayingWidgetProvider.kt          the widget + its button actions
    WidgetUpdater.kt                     builds and pushes the RemoteViews
  app/src/main/res/
    layout/widget_black_glass.xml        the widget's layout
    xml/widget_info.xml                  widget metadata (size, etc.)
    drawable/                            glass background, icons, progress bar
```

## Building it

1. Open the `LiquidGlassWidget` folder in Android Studio (Koala or newer).
   Let it generate the Gradle wrapper and sync — there's no
   `gradlew`/wrapper checked in, Android Studio adds it on first open.
2. Run the app on your Redmi A7 Pro (USB debugging on), or build
   **Build > Build Bundle(s) / APK(s) > Build APK(s)** and sideload it.
3. Open the app once. Tap **Grant notification access** and enable it for
   "Liquid Glass Widget" in the system list that opens.
4. Long-press the home screen → Widgets → add **Liquid Glass Widget**.
5. Play something in Lark Player. The widget should pick up the track
   within a second or two.

## HyperOS-specific setup (important)

MIUI/HyperOS aggressively kills background services to save battery —
the exact problem Lark Player's own help center documents workarounds
for. The same applies to this app's listener service:

- Settings → Apps → Manage apps → **Liquid Glass Widget** → Battery saver
  → **No restrictions**.
- If your device has a security/boost app with an "Autostart" or
  "Lock apps" toggle (as several HyperOS builds do), enable autostart and
  lock this app the same way you would for Lark Player.
- Without this, Android may suspend the listener after the screen is off
  for a while, and the widget will stop updating until you reopen Lark
  Player or the system wakes the app again.

## Known limitations

- **No live blur / refraction.** This is a `RemoteViews` ceiling, not a
  bug — see above.
- **Album art size.** Whatever bitmap Lark Player attaches to its
  `MediaMetadata` is used as-is; if it ships a small thumbnail, that's
  what the widget shows.
- **Volume icon is decorative.** The brief asked for a minimal volume
  icon in the display, not a volume slider; it isn't wired to a control.
  Real-time volume via `MediaController` is possible to add if you want
  it (it would need a tap target and a way to show a level, e.g. a short
  on-tap overlay), just say so.
- **Package id assumption.** The service matches Lark Player by its
  package id, `com.dywx.larkplayer`, confirmed via its store listing. If
  a build you're on uses a different id, update `TARGET_PACKAGE` in
  `MediaNotificationListenerService.kt`.
- **Launcher icon is a placeholder** (a simple silver play-triangle glyph
  on black). Swap it via Android Studio's Image Asset tool
  (right-click `res` → New → Image Asset) if you want a proper mark.
