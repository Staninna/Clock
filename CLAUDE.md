# Clock: droid fork

A personal fork of BlackyHawky/Clock, maintained as a droid app: modified the Android way and shipped
as signed GitHub releases. The full conventions and workflows (change, sync, upstream PR, build, release)
live in the droid skill: load it with `/droid` before any branch, sync, signing or release work. The
skill comes from the claude.ai account; when it isn't available, the ground rules below are enough
to work safely.

## This repo

- `origin` is the fork (Staninna/Clock), `upstream` is the original (BlackyHawky/Clock).
- `my-main` holds all fork work and is the GitHub default branch. `main` mirrors `upstream/main`.
- Install mode: replace. The fork keeps upstream's application ID (`com.best.deskclock`).
- Release build: `:app:assembleRelease`, JDK 21. `.github/workflows/release.yml` is the only release
  path.
- Unit tests cover the fork's own logic only, so check alarm behavior on an emulator. A clock that
  fails to ring or dismiss is the worst bug this app can ship.

## Ground rules

- **Commit to `my-main`**, directly or through a short-lived branch merged into it. Upstream reaches
  `my-main` by merge. `my-main` is published, so its history only grows: merge, never rebase.
- **`main` only fast-forwards from `upstream/main`.** If it has diverged, stop and ask.
- **A push to `my-main` is a release.** CI tags it `v<versionName>-fork.<n>` and publishes signed
  APKs to users. Push only when the user asks and the work is verified. Pushes that only touch the
  `paths-ignore` list in `release.yml` (docs, `*.md`) or carry `[skip ci]` don't release.
- **Cloud sessions** (no `~/code/android-apps/release-keys` folder) have no signing keys, but CI
  signs releases with the secrets on GitHub, so they work like the laptop: commit on `my-main` and
  push it when the work is verified (the user allows this, for subagents too). If the environment
  has no Android SDK, install one in `/opt/android-sdk` with the command-line tools from
  `dl.google.com` and build there; if that's impossible, say so and don't push. If the commit email
  isn't a noreply address, stop and ask.
- **Verify before committing:** build the debug variant and run the unit tests. Before pushing, also
  build the minified release task above: R8 problems only show up there.
- **Tags:** only `-fork.<n>` tags, so they never clash with upstream's. Pushed tags stay where they
  are; a failed release is fixed by pushing a fix to `my-main`.
- **Signing keys are hands-off.** The key lives outside the repo; only the droid scripts
  (`signing-key.sh`, `build-signed.sh`) touch it. Never read, print or create keystores (`*.jks`,
  `*.keystore`, `keystore.properties`) or anything in the release-keys folder.
- **Commit identity:** the GitHub noreply address in the repo's local git config. Before committing,
  confirm `git config --local user.email` ends in `@users.noreply.github.com`.
- **Small, focused changes** in the app's own style and architecture.

## Fork code and hooks

Each fork change is either in a fork file or marked where it touches upstream, so every upstream
sync merges cleanly and a conflict shows at a glance whose line it is.

- **New code goes in fork files**: `app/src/main/java/com/best/deskclock/fork/` (`spotify/`,
  `homeassistant/`, `math/`, `snooze/`, `holiday/`, `backup/`, `settings/`, `theme/`, `ringing/`,
  `clock/`, `timer/`, `stopwatch/`), tests in `app/src/test/java/com/best/deskclock/fork/` (run
  `:app:testDebugUnitTest`; `TestApp` gives them the app's context and settings). Resources get a
  `fork_` prefix (`values/fork_strings_<area>.xml`, `layout/fork_*`, `xml/fork_*`,
  `drawable/fork_*`, `drawable/ic_fork_*`). Build settings and test dependencies go in
  `app/fork.gradle`. Fork files need no markers.
- **An upstream file gets a hook, not logic.** A hook is the smallest edit that hands off to fork
  code, usually one call. Once it needs more than a call and a condition, move the body into a fork
  file and call that. Add a line next to upstream's where you can; a changed line conflicts sooner.
- **Every changed upstream line carries `fork: <why>`** in the file's comment syntax (`//` in Java
  and Gradle, `<!-- -->` in XML). A hook spanning several lines, or an XML attribute, gets the
  comment above the block or tag.
- **Call fork code fully qualified** (`com.best.deskclock.fork.spotify.SpotifyAlarmPlayer.stop()`),
  so the upstream import block stays untouched.
- **Upstream code the fork replaces stays as dead code**, such as `AlarmMathMissionController`'s
  dialog and `AlarmMathChallenge`. Leaving it avoids modify/delete conflicts; R8 strips it.
- **Fork strings stay out of upstream's `strings.xml`, `donottranslate.xml` and locale files.**
- **Every hook, in one list:**

      grep -rn "fork:" app/src/main app/build.gradle | grep -v "/fork/"

- **In a sync conflict on a `fork:` line,** take upstream's version of the line and put the hook
  back on top of it.

### Names that stay

Existing installs and backups depend on these, wherever the code moves: preference keys, the math
keys in the backup JSON, `com.best.deskclock.ALARM_REPOST_NOTIFICATION`,
`com.best.deskclock.action.RESTORE_FINISHED`, the `spotify-alarm://` ringtone URIs, the redirect
URI `${applicationId}://spotify-callback`, and the columns `mathProblemCount` and
`mathChallengeEnabled`.

### Database version

The fork's `DATABASE_VERSION` is upstream's plus 2, because the fork added its two columns under
version numbers that upstream later used for its own. In a sync, keep upstream's new number in
front of `+ MathDatabase.VERSION_OFFSET` and take upstream's new `onUpgrade` steps as they are:
`MathDatabase.upgrade` has translated `oldVersion` to upstream's numbering before they run. Add a
case for the new version to `MathDatabaseTest`.

## Sync checklist

Some upstream changes merge cleanly and still break the fork, or never show up in the app. After a
sync, read upstream's diff for these and check the fork side:

| Upstream | Fork |
|---|---|
| `controller/AlarmMathMissionController.java`, `alarms/AlarmMathChallenge.java`, `layout/alarm_math_challenge_dialog.xml` | `fork/math/MathMissionController` extends the first and replaces the dialog: port new behavior |
| `dialogfragment/AlarmMathHardnessLevelDialogFragment.java`, `layout/alarm_math_hardness_level_dialog.xml`, the level keys in `PreferencesDefaultValues` | `fork/math/MathChallengeLevels`, `MathLevelButtons` (four extra levels between upstream's) |
| `layout/alarm_edit_bottom_sheet.xml`, the third group in `AlarmEditBottomSheetFragment` | `fork/math/AlarmMathRows`, `layout/fork_alarm_edit_math_*` (rows added in code around upstream's hardness row) |
| A new way to snooze: `AlarmStateManager`, `AlarmActivity`, `AlarmNotifications`, `AlarmService`, `HandleApiCalls` | `fork/snooze/SnoozeLimit`: only a snooze the user asks for counts, and after the last one the alarm must keep ringing |
| A new way to change, switch off or delete an alarm in the list or the edit panel | `fork/math/RingingMathGuard`: while the alarm rings, its math challenge comes first |
| `provider/Alarm.java` `getNextAlarmTime`, the pause dates per alarm, the date picker | `fork/holiday/HolidayPause`: every way to compute the next time must skip the holiday |
| New code that reads `alarm.mathHardnessLevel` directly | It misses the per-alarm math switch: use `fork/math/MathSettings.isRequired` or `AlarmUtils.hasMathMission` |
| `provider/Alarm.java` (constructors, projections, parcel, comparisons), `ClockProvider`, `ClockDatabaseHelper` | `fork/math/AlarmMath`, `MathDatabase`: a new copy or read path must carry `math` |
| `alarms/AlarmKlaxon.java` | `fork/spotify/SpotifyAlarmRinger`: upstream's ringtone code runs inside the `playRingtone` lambda, so its early returns only leave the lambda |
| `alarms/AlarmStateManager.java` | `fork/homeassistant/HomeAssistant`: a new way to fire, snooze, miss or dismiss needs its event |
| `alarms/AlarmNotifications.java`, `alarms/AlarmService.java`, `controller/HandleApiCalls.java` | `fork/math/MathNotifications`, `MathApiGuard`: a new way to stop an alarm must respect the math challenge |
| `ringtone/`, `data/RingtoneModel.java`, `utils/RingtoneUtils.java`, other places that play or preview a ringtone | `fork/spotify/SpotifyPicker`, `SpotifyUtils`: they receive `spotify-alarm://` URIs |
| `settings/BackupAndRestoreManager.java` | `fork/math/AlarmMath`, `fork/settings/DeviceOnlySettings` |
| `AndroidManifest.xml` `<application>` backup attributes, new files in app storage | `fork/backup/`, `xml/fork_backup_rules.xml`, `xml/fork_data_extraction_rules.xml` |
| `settings/SettingsActivity.java`, `xml/settings.xml`, `layout/settings_preference_layout.xml` | `fork/homeassistant/HomeAssistantPreferenceCategory`, `HomeAssistantSettingsFragment` |
| `base/BaseActivity.java` theme setup, `values/styles.xml` dialog styles | `fork/theme/ForkExpressive.applyTheme`, `values/fork_styles_expressive.xml` (an overlay on upstream's theme and accent colors) |
| `DeskClock.java` FAB and toolbar setup, `layout/desk_clock.xml` | `fork/theme/ForkExpressive.styleMainScreen` (FAB shapes and colors, title style) |
| `timer/TimerSetupView.java`, `layout/timer_setup_digits.xml`, `timer/BaseTimerItem.java` | `ForkExpressive.morphButtonsOnPress`, `waveWhileRunning` |
| `utils/ThemeUtils.java` `cardBackground`, `buildExpressiveCard` | `fork/theme/MorphCard` is the drawable they build: a card built elsewhere neither rounds off nor takes the fill of a row that is on |
| `layout/alarm_edit_bottom_sheet.xml`, `layout/timer_edit_bottom_sheet.xml` | A new checkbox becomes a `MaterialSwitch`, a new button goes in the floating toolbar, see `fork/theme/EditPanelLook` |
| `layout/alarm_activity.xml`, `layout/expired_timers_activity.xml`, the colors of the ringing screen in the settings | `fork/ringing/RingingLook` only replaces colors the user left at upstream's default |
| The timer card layouts, `timer/TimerViewHolder.java` | `fork/theme/TimerCardLook` moves neighboring buttons into a group at runtime, by their constraints |
| `clock/CityViewHolder.java`, `ringtone/RingtoneAdapter.java`, `layout/ringtone_item_sound.xml` | `fork/clock/ClockTabLook`, `fork/theme/ListLook` |
| `DeskClockApplication.getAppContext` | Returns null until the app has started, also in a backup or restore |
| `uicomponents/StopwatchCircleView.java`, `layout*/stopwatch_fragment.xml` | `fork/stopwatch/ExpressiveStopwatchView` replaces it in the layouts: port changes to its lap logic or `update()` contract |
