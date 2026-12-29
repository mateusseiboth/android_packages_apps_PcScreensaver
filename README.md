# PcScreensaver

The screensaver of LineageOS for PCs: a clock with the date and, when the person chooses a folder,
its photos one after the other with a cross fade. It replaces Googlebook's "Dreams" app
(`com.google.assistant.hubui`, curated photos), written anew on Android's public `DreamService` API.

## Behavior

- Settings > Display > Screen saver lists it as **Clock and photos**; the gear opens its settings:
  the photo folder (any folder the system file picker can open: internal storage, USB drives,
  network shares and cloud folders of Files) and how long each photo stays (10 s, 30 s, 1 min).
- Without a folder, or when the folder cannot be read, only the clock shows.
- Subfolders are read up to 3 levels deep, at most 2000 photos, in random order.
- The screensaver is not interactive: a key, a click or the mouse moving ends it (DreamService).
- The clock block moves to another place once a minute, so it does not mark the screen.
- When it starts is the system's: with `vendor/pc/ui`'s framework overlay the screensaver is off until
  turned on in Settings, then starts at the screen timeout while the PC is on AC power.

## Build

```make
$(call inherit-product-if-exists, packages/apps/PcScreensaver/pc_screensaver.mk)
```

installs `PcScreensaver` (system_ext) and `PcScreensaverFrameworkOverlay`, which makes it the default
screensaver (`config_dreamsDefaultComponent`, read on first boot; existing installs keep their
choice and can pick it in Settings).

## Files

| Path | What |
|---|---|
| `src/.../ScreensaverService.kt` | The `DreamService`: layout, photo cross fade, moving clock |
| `src/.../PhotoSource.kt` | Lists the images of the chosen document tree and decodes them at screen size |
| `src/.../SettingsActivity.kt` | Folder (`ACTION_OPEN_DOCUMENT_TREE`, persisted read permission) and interval |
| `src/.../Prefs.kt` | The two choices, in device protected storage |
| `overlay/` | Framework overlay: the default screensaver |
