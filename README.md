# DFRoot A36

> [!WARNING]
> Internal research code for one test device. It patches kernel memory, writes a
> kernel module, trips Knox, can brick the phone and void the warranty. Use it
> only on hardware you own and can afford to lose.

Temporary KernelSU root for the Samsung Galaxy A36 5G (`SM-A366E`) using
GhostLock (`CVE-2026-43499`). Tap one button, `su` starts working, no reboot and
no cable. It can also root on boot/unlock and re-apply the Knox Guard unlock.

Current release: [`v5.1.3-ui-ssh`](https://github.com/tsuchinaka/DFRoot-A36/releases/tag/v5.1.3-ui-ssh)
- APK: `dfroot.apk`
- Version: `5.1.3-ui-ssh` (`versionCode 78`), arm64 only
- SHA-256: `b1104c67f515698513b7581dad5861a24d2012381879b79eddff211acd0e7bc4`
- Signer SHA-256: `102d90dc8c0a2f9cd0feb7cef1720bc8029db8e7618f254fc35d49ee0adc34c9` (`10:2D:90:…`), updates in place
- Build and unit tests passed in CI

## Requirements

- Galaxy A36 5G (`SM-A366E`, `a36xq`)
- Kernel `6.6.98-android15-8-33419078-abogkiA366EXXSBCZG3-4k`
- Firmware `A366EXXSBCZG3`
- KernelSU Manager already installed

Other firmware or kernels are refused. The GhostLock target profile is
exact for this firmware and kernel build.

## Install

```sh
adb install -r dfroot.apk
```

If the old install uses a different signing key, uninstall it first. That wipes
the app's private data.

## Use

1. Open DFRoot.
2. Tap **Jailbreak** and wait for the log to finish.
3. `su -c id` should return `uid=0`.
4. If KernelSU refuses the app, add DFRoot to its superuser list.
5. Enable **Auto-jailbreak on boot** if you want boot/unlock retries and the
   keep service.

The app shows `LIVE` only when `su` actually answers. KernelSU still controls
the allowlist.

ADB trigger:

```sh
adb shell am broadcast -a df.root.action.ROOT -n df.root/.RootReceiver --receiver-foreground
adb logcat -s dfroot
```

The receiver requires `android.permission.DUMP`; ordinary apps cannot call it.

## What changed in 5.1.0

- Native exploit chain replaced with the exact-target CVE-2026-43499 GhostLock
  payload and root helper built from `payload/src` for
  `a36xq-A366EXXSBCZG3` (`libcve43499payload.so`, `libcve43499root.so`).
- Each run first recovers the virtual KASLR base with the payload's physical
  P0 oracle (`SLIDE_P0_OFFSET=0`, `P0_ONLY=1`), then runs the full payload with
  `SLIDE_VIRTUAL_BASE` so the fops stage uses canonical data pointers. The
  app retries the P0 gate with fresh helper processes on a safe miss.
- The payload's UMH root helper listens on `/data/local/tmp/temp_su.sock` for
  the app uid. The app feeds the bundled KernelSU v3.3.0 `ksud` to the helper
  over its client stdin fd, stages it at `/data/local/tmp/.ksud-stage`, and
  late-loads it through a private mount namespace with a bind mount over
  `/system/bin/logcat`.
- Reverted `ksud` to the DFRoot v3.3.0 build that matches the installed
  KernelSU Manager; the v3.2.5 Samsung KDP build from the tarball panicked the
  kernel when late-loaded.
- Removed the official DFRoot LKM/bootstrap/JNI chain and the DDK CI job.
  CI builds both CVE native libraries with the Android NDK, then assembles,
  verifies and uploads the APK.

## What changed in 5.0.0

- Native chain rewritten to the official DFRoot method
  (`github.com/diabl0w/DFRoot`): `libc++` hook runs `/vendor/bin/insmod` for
  the DFRoot LKM, the LKM sets SELinux permissive and patches
  `task_defex_enforce` / `task_defex_user_exec` to return 0, then calls
  `call_usermodehelper` to run `bootstrap` in `u:r:init:s0`.
- `bootstrap` stages ksud, sets block partitions read-only, optionally
  disables modules, and launches `ksud late-load` from init context. Samsung
  DEFEX no longer blocks `/data/adb/ksud` because the LKM disabled it before
  the bootstrap runs.
- Bundled `ksud` is the exact Samsung KDP/RKP/DEFEX KernelSU late-load build
  for `a36xq-A366EXXSBCZG3`; it renames `/data/local/tmp/.ksud-stage` onto
  `/data/adb/ksud` before loading its embedded module.
- `libdfroot.so` is now the standalone official exploit executable (not JNI)
  and `libbootstrap.so` is the UMH bootstrap executable. The app runs
  `libdfroot.so`, streams its output to the log, and keeps its Compose UI,
  boot chain, kernel guard and supervisor.
- GitHub CI builds `dfroot-android15-6.6.ko` in the Samsung DDK container and
  feeds it into the APK build. Old DirtyFrag stage-2/libc hook chain removed.

## What changed in 4.8.21

- Stage 1 stays `/vendor/bin/modprobe`; changing that target prevented the
  libc++ hook from firing and the retrigger loop destabilized the device.
- Stage 2 is split in two phases inside the libc hook. Phase A runs as
  modprobe/toolbox, loads the KO to set SELinux permissive, and then
  re-execs `/system/bin/logcat` with the sentinel argv[0] `dfroot-stage2`.
  Phase B matches that sentinel, copies ksud from the memfd to
  `/data/adb/ksud`, bind-mounts it over logcat and launches ksud. DEFEX
  no longer sees a `/vendor/bin/toolbox` executable touching `/data`.
- Marker snapshot moved before hook installation so a stage-1 marker created
  while hooks are being patched is not mistaken for a pre-existing file.
- Removed the ineffective `prctl(PR_SET_NAME, "logcat")` task rename.

## What changed in 4.8.20

- Stage 1 execs `/vendor/bin/dumpsys` instead of `/vendor/bin/modprobe`.
  DEFEX blocked `task=logcat (/vendor/bin/toolbox)` even after `prctl` changed
  the task name, so DEFEX keys off the executable path. This build crashed
  because the stage-1 trigger stopped firing; superseded by 4.8.21.

## What changed in 4.8.19

- Revert stage 1 to `/vendor/bin/modprobe` and rename the stage-2 task with
  `prctl(PR_SET_NAME, "logcat")` before opening `/data/adb/ksud`. This keeps
  the original libc++ hook trigger while testing whether DEFEX keys off the
  `modprobe` task name instead of the executable path.

## What changed in 4.8.18

- Stage 1 now execs `/system/bin/logcat` instead of `/vendor/bin/modprobe`.
  Samsung DEFEX blocks the `modprobe`/toolbox task from writing `/data`, but
  the same context running as `logcat` was allowed to access `/data/adb/ksud`.
  Stage 2 stages to `/data/adb/ksud` and passes `--stage-from /data/adb/ksud`.

## What changed in 4.8.17

- Drop `--stage-from` and let ksud stage itself from `/proc/self/exe`. Samsung
  DEFEX blocks the `modprobe`/toolbox task from opening `/data` paths, but
  the `ksud` process (task `logcat`, bind-mounted from `/dev/.ksud`) is allowed
  to write `/data/adb/ksud`.

## What changed in 4.8.16

- Stage ksud directly at `/data/adb/ksud` (`--stage-from` the same path).
  `vendor_modprobe` lacks `CAP_DAC_OVERRIDE`, so creating a file in
  `/data/system` or `/data/local/tmp` fails with `EPERM`; `/data/adb` is
  root-owned and already exists, and renaming the file to itself is a no-op.

## What changed in 4.8.15

- Stage ksud through `/data/local/tmp/ksud` instead of `/data/system/ksud`.
  The open of `/data/system/ksud` returned `-EPERM` even with SELinux
  permissive; `/data/local/tmp` is on the same `/data` filesystem so ksud's
  rename to `/data/adb/ksud` still works without the cross-device error.

## What changed in 4.8.14

- Back to `/data/system/ksud` for `--stage-from` (ksud renames it to
  `/data/adb/ksud`, so it must be on `/data`; `/dev/.ksud` is tmpfs and
  fails with EXDEV). Added an open-return diagnostic at `/dev/dfmO`.

## What changed in 4.8.13

- Stage 2 copies ksud to `/dev/.ksud` and passes `--stage-from /dev/.ksud`
  to ksud, so the `/data/system/ksud` write (which fails under enforcing
  SELinux in the `vendor_modprobe` domain) is no longer needed.

## What changed in 4.8.12

- Diagnostic: the ksud copy writes the `read` return value to `/dev/dfmR`
  so the next run can show why the memfd read fails before the write.

## What changed in 4.8.11

- Diagnostic: the ksud copy writes the `write` return value to `/dev/dfmW`
  so the next run can show why `/data/system/ksud` stays 0 bytes.

## What changed in 4.8.10

- Stage 2 now copies ksud once to `/data/system/ksud` and bind-mounts that
  same file over `logcat`; the redundant `/dev/.ksud` copy was the one that
  worked while the second copy wrote 0 bytes.

## What changed in 4.8.9

- Stage 2 reopens the memfd for the `/data/system/ksud` copy instead of
  relying on `lseek`; the second copy was writing a 0-byte file.
- `drop_mutex` waits 50 ms before unlinking `/dev/df` so the app can restore
  the libc++ hook first and init cannot recreate the mutex.

## What changed in 4.8.8

- Restore the libc++ hook as soon as stage 1 fires. `drop_mutex` was unlinking
  `/dev/df` successfully, but init logged again before cleanup restored the
  hook and recreated `/dev/df`, so the retry still saw the mutex held.

## What changed in 4.8.7

- Diagnostic: `drop_mutex` writes the `unlinkat` return value to `/dev/dfmU`
  so the next run can show why the stale `/dev/df` survives.

## What changed in 4.8.6

- Stage markers now open with `O_TRUNC` instead of `O_EXCL`, so a marker left
  by a failed attempt is recreated with a fresh ctime and the snapshot logic
  sees it on the retry. This was why attempt 2 could return `rc=2` with no
  stage-2 markers.
- Attempt gap reduced to 5 s so the retry runs while the boot is still fresh.

## What changed in 4.8.5

- Boot gate now waits for `/data/system` to be touched after boot (directory
  or boot-file mtime past the boot wall time) before running the exploit.
  `BOOT_COMPLETED` alone still fired before `/data/system` was writable, so
  stage 2 failed to write `/data/system/ksud` on the first pass.
- Stage 2 drops the `/dev/df` mutex when either ksud copy fails, so the next
  pass can re-exploit instead of waiting 60 s for a dead `su`.
- Retry ladder starts at 5 s and gate retries are 5 s apart.
- GitHub workflows cache Gradle so incremental builds are faster.

## What changed in 4.8.4

- Skip the exploit on `LOCKED_BOOT_COMPLETED` and wait for `BOOT_COMPLETED`
  (or the unlock broadcasts). `/data/system` is not reliably ready at locked
  boot, so stage 2 could not write `/data/system/ksud` and `ksud late-load`
  loaded KernelSU without installing `su`.

## What changed in 4.8.3

- Boot gate now waits for `sys.user.0.ce_available` before running the
  exploit. The `LOCKED_BOOT_COMPLETED` pass used to run before `/data/system`
  was ready, so stage 2 failed to write `/data/system/ksud` and `ksud
  late-load` loaded KernelSU without installing `su`.

## What changed in 4.8.2

- Fixed the stage-1 module check: `dirtyfrag_init` sets SELinux permissive and
  returns `-E2BIG` to unload itself, so `finit_module` returning `-E2BIG` is now
  treated as success instead of `mod_load_fail`. This was the `/dev/dfm7`
  marker that stopped stage 2 after the module had already done its job.
- `drop_mutex` now clears the `unlinkat` flags register explicitly.

## What changed in 4.8.1

- Fixed the persistent splice helper command parser: `parse_int` now stops at
  the space between `<offset>` and `<len>`, so vendor `r`/`s` commands use the
  real offset instead of a garbage value. This was the `helper status ERR 2`
  failure that aborted patch #2 on the A36.
- Home no longer shows "installed" after a failed pass: only rc 0 or rc 2
  counts as installed; a failed rc still appears in the last-pass line.

## What changed in 4.8.0

- Faster exploit: AES-256 key schedule and HMAC-SHA256 pads are computed once
  per run instead of per 16-byte block; the vendor helper uses buffered status
  reads and `tee` instead of a second file read; the 6 MB `ksud` memfd copy
  uses `copy_file_range`; symbol resolution reads `.dynsym`/`.dynstr` in one
  pass; the trigger waits 100 ms instead of 1 s and retries up to five times.
- Faster chain: `BootChain` reuses one `su` probe per pass, the mutex wait and
  overlay poll back off from 200 ms, and the KG pass skips the no-op Active
  retry and reads/rewrites the client flag in one `su` round-trip.
- Lower idle cost: the Home elapsed/retry ticker stops when nothing is running
  and no retry is armed; the keep service skips redundant `startForeground`
  calls; the root supervisor runs log rotation and ADB checks every 60 s
  instead of every 15 s.

## What changed in 4.7.1

- Home polish: the primary action icon coin uses the secondary tonal accent
  instead of a neutral gray, and a previous-boot auto-root line is shown as
  "Last auto-root: 111 ms" instead of the raw `chain: total ...` metrics line.

## What changed in 4.7.0

- Home was rebuilt with Material 3 Expressive language and no gradients: a
  large tonal hero card with the status pill, animated status color, headline
  title and subtitle, an inline running block with wavy progress and elapsed
  time, and a large primary action with an icon chip.
- Sections now share an expressive header: a tonal icon coin, an uppercase
  label, large rounded surface cards, and consistent 14 dp spacing.
- Root side is a six-tile status grid (heartbeat, supervisor, watchdog, module,
  mutex, scripts) with solid ok/bad containers instead of raw dot rows.
- Chain, device and options cards were restyled with tonal containers, icon
  rows, dividers, and larger touch targets; the existing copy/reboot/manager
  actions and the auto/KG/open-on-unlock switches are unchanged.

## What changed in 4.6.0

- The Log tab is now a human timeline by default: stages (Inicio, Preparación,
  Exploit, Knox Guard, Limpieza, Resultado), a one-line title and detail per
  event, a status dot, relative time, and a summary card with the last result
  and event/stage count. Tap an event to see its original raw line.
- A Technical/Summary chip switches back to the old monospace log for copying
  and debugging; search, follow, copy, clear, export and diagnostics are still
  there.
- `LogParser` maps reporter lines to friendly entries, including the KG line
  (`pre/post/flag/client`), SIM force, overlay, chain, stage 1/2, patch and
  cleanup lines. Unknown lines still appear with their raw text.
- The raw log file and the copy/export output are unchanged.

## What changed in 4.5.9

- `KgPolicy` reads the client prefs through `su --mount-master`. The app has
  its own per-app mount namespace, so plain `su -c cat` inherited that
  namespace, could not see another app's `/data/data`, and returned empty.
  `--mount-master` reaches the global mount namespace where the file lives.
  This is the actual reason every previous flag check reported "unreadable".

## What changed in 4.5.8

- The KG report now carries `flag=` (client `simPolicyUnlock` confirmed) and
  `client=` (the client's cached lock state), and says explicitly when the
  client prefs could not be read through `su`. No silent "?" anymore.

## What changed in 4.5.7

- `runAndRead` gained an explicit output cap. The kgclient prefs XML is over
  16 KB and `simPolicyUnlock` / `lastLockStatusLog` sit near the end, so the
  default cap truncated them and every `KgPolicy` read looked empty even
  though `su` worked. `KgPolicy` now reads with a 512 KB cap.

## What changed in 4.5.6

- `KgPolicy` reaches the kgclient prefs through `su`. The app is untrusted_app
  and the client prefs are mode 700 under another uid, so the in-process file
  reads from 4.5.5 always came back empty; the flag verification and rewrite
  never ran. The rewrite now preserves owner and mode and is only reported as
  successful when the file reads back `simPolicyUnlock=true`.

## What changed in 4.5.5

- KG unlock: `Locked -> Active` counts as a confirmed service unlock, and
  `MANUAL_UNLOCK` cleanup also runs on a still-Active TA, where the service
  call is a no-op but the client-side `simPolicyUnlock` flag is the real
  neutralizer. The result line now also prints the client's own lock state.
- KG flag verification: `KgPolicy` reads and, when needed, rewrites
  `simPolicyUnlock` in the kgclient prefs, so DFRoot can confirm the async
  MANUAL_UNLOCK actually landed instead of assuming it.
- SIM events: `SIM_STATE_CHANGED` is logged on every state, a reinserted tray
  triggers a pass immediately (not on the next tick), and the supervisor
  rewrites `simPolicyUnlock` when a policy fetch clears it while the TA is
  Active.
- Stability: a stale `rooted-at` record from a previous boot is dropped at
  boot-chain start; the UI-visible marker is re-stamped every 20 s and stays
  fresh for 5 minutes; a network callback retries the KG pass as soon as
  connectivity returns after a `-1006`; `stageAsset` retries the rename after
  deleting the stale target.

## What changed in 4.5.4

- The "Open on unlock" launcher no longer jumps into the operator's face.
  Two guards: a device-protected visibility marker written by MainActivity
  (the old static flag never crossed the main/:chain process boundary, so the
  service re-launched over its own UI), and a top-activity check that only
  launches when the resolved home launcher is actually in front. Waking into
  another app — a notification, a game, a video — never yanks DFRoot over it.
- If root is dead or busy, the gate skips instead of guessing.

## What changed in 4.5.3

- Permanent QS fix: when the KG client locks the screen it sets
  `DISABLE_EXPAND` on the status bar and never clears it after DFRoot's
  framework unlock, so the quick-settings panel stays unreachable. The root
  supervisor's kgclient police now detects the live `what1=0x00010000` record
  for the client and kills its process, which drops its binder token and
  clears the flag. The client respawns harmlessly and only re-sets the flag
  on the next real lock, where the next police cycle reapplies the clear.

## What changed in 4.5.2

- A new supervisor reaps every other `dfroot-sup-<v>.sh` process at startup
  (TERM, then KILL after 2 s), heartbeat children included. `sup.pid` only ever
  named the newest pid, so each app upgrade left the previous supervisor
  orphaned to init until reboot — up to nine loops publishing, policing and
  relaunching scripts, and racing on the shared heartbeat tmp file.
- Orphan cleanup verified on hardware: stale supervisors v22–v39 terminated,
  only the current supervisor remains, and the heartbeat `mv` spam in
  `sup.log` stops.

## What changed in 4.5.1

- Dual-SIM state is parsed as a list. `gsm.sim.state=LOADED,ABSENT` no longer
  hides a missing tray, and `ABSENT,ABSENT` / `NOT_READY,ABSENT` trigger the
  SIM force path.
- The SIM broadcast now sends the client's `MANUAL_UNLOCK` immediately, before
  the client's own `SimStateChangeReceiver` can lock. That sets
  `simPolicyUnlock=true`, so `u.c(false)` returns before applying a lock on the
  empty tray.
- The TA path is unchanged and still honest: `unlockScreen` from Active (2) is
  logged as a no-op, while a Locked (3) device still goes through the helper.
- The root supervisor re-disables the client's SIM receiver every 60 s, because
  the client can re-enable it after a policy fetch or self-update.
- `MANUAL_UNLOCK` sends are throttled to one per 10 s per process.

## What changed in 4.5.0

- The native patch path keeps one `crash_dump64`/splicehelper process alive for
  the whole vendor pass instead of forking and exec'ing the helper twice per
  4 KB chunk. Reads, page-cache splices and verification share three pipes
  (commands in, payload out, status out). The one-shot protocol remains for
  compatibility, but the chain uses the daemon.
- `DfrootViewModel` batches log lines, state writes and file appends on a
  dedicated writer thread, so a running exploit no longer recomposes the UI or
  opens the log file once per line.
- `BootId` is cached per process, `Probes.prop` uses `SystemProperties.get`
  instead of forking `getprop` when the hidden API is available, `runAndRead`
  keeps draining a chatty child after its output cap, and the supervisor no
  longer rewrites unchanged boot scripts.
- New **Open on unlock** option: DFRoot comes to the front on unlock or on a
  screen wake when the keyguard is already open. The root supervisor grants
  `SYSTEM_ALERT_WINDOW` so the activity start is exempt from the Android 10+
  background-start restriction.

## What changed in 4.4.1

- The root supervisor restores `adb_enabled` and
  `development_settings_enabled` every 15 s. If Knox Guard, an MDM policy, or
  an accidental toggle turns USB debugging off, it comes back without a cable
  session.
- The check only writes when the setting is not `1`, so a healthy device is
  left alone.
- The daemon is root-side, so it works when the app is force-stopped or the KG
  lock screen is up.
- CI build/tests passed; this revision was not tested on hardware.

## What changed in 4.4.0

- `KgWatchdog.forceFix` unlocks on a SIM `ABSENT` event without waiting for
  the 10 minute periodic cooldown. It keeps a 30 second minimum gap and a
  two-per-ten-minute cap.
- The KG pass disables
  `com.samsung.android.kgclient/.receiver.SimStateChangeReceiver` before the TA
  call. The component is not in `IntegritySeUtil`'s checked set, so the
  integrity path does not re-enable it.
- A manifest `SimReceiver` and a keep-service receiver both catch the protected
  `SIM_STATE_CHANGED` broadcast; the keep tick also checks `gsm.sim.state` as a
  fallback.
- With the client SIM receiver disabled and the TA held at Completed, a missing
  tray cannot drive a SIM-control lock. A boot policy applied before root is
  live still needs the forced pass to recover.
- CI build/tests passed; this revision was not tested on hardware.

## What changed in 4.3.4

- Re-root no longer skips the supervisor repair: `runChain` owns the chain
  claim, and `PostRoot.repair` was rejecting that same caller before
  `launchScript` could run.
- `/dev/dfroot-status` now carries `sup_alive` and `watch_alive` computed by the
  root publisher. The app no longer depends on `stat(/proc/<other-pid>)`, which
  is unreliable for untrusted_app across SELinux builds.
- Re-root logs `su`, `published`, `sup` and `watch`, and succeeds only when the
  supervisor and watchdog both report alive. An incomplete keeper gets its own
  result message instead of a generic su failure.

## What changed in 4.3.3

- The primary button is available again while root is live and reads
  **Re-root**. It can be pressed repeatedly in one boot.
- A live run re-applies the mount-master overlay (and KG fix), upgrades the
  root-side supervisor, waits for `/dev/dfroot-status`, and probes `su`. It
  reports `RE-ROOT OK` or `RE-ROOT FAILED` in the log.
- It does **not** rewrite `libc`, `libc++`, `crash_dump64` or
  `libbinderdebug.so` while they are live. The full DirtyFrag chain runs only
  when `su` is dead and the one-shot `/dev/df` latch is absent.
- A held mutex with dead `su` is still `needs-reboot`: the app cannot clear a
  root-owned tmpfs file without root, so that case still needs the supervisor
  to clear it or a reboot.

## What changed in 4.3.2

- Fixed the device-log blocker: `splicehelper` read modes wrote to fd 0 while
  the parent listened on stdout (fd 1). The helper exited 0 and the parent read
  zero bytes, so patch #2 failed with `read_vendor at 0x0 short read (4096)`.
- A failed first read no longer "restores" uninitialized heap bytes into
  `libbinderdebug.so`: the patcher reports how many original bytes were saved,
  and cleanup restores only those.
- A pre-4.3.1 supervisor is now upgraded even when its legacy heartbeat is
  fresh; the healthy fast path no longer skips `launchScript` forever and
  leaves every new status row unknown.
- An **Upgrade supervisor** button appears when the root side is unpublished
  and su answers. It uses the same launch path as the keeper tick.
- The primary button is disabled while root is live, and `runChain` re-probes
  before `Runner.run`, so a stale UI state cannot re-patch an already rooted
  kernel.

## What changed in 4.3.1

- The root-side card no longer reads root-owned `/data/dfroot`, `/data/adb` and
  `/sys/module` from the app process: SELinux denies those paths to untrusted_app,
  so a healthy supervisor was displayed as absent and the heartbeat as stale.
- The supervisor now publishes one atomic status line to `/dev/dfroot-status`
  (tmpfs, mode 0644, restorecon'd) with the boot id, uptime heartbeat, supervisor
  and watchdog pids, scripts/module/mutex/su flags.
- Unpublished state is `unknown`, not `absent`. Only `/dev/df` is probed directly
  because it is readable; a held mutex is normal after the exploit runs.
- `PostRoot.heartbeatFresh()` uses the published status, so the keep tick no
  longer pays a `su` launch every cycle just because it cannot read
  `/data/dfroot/run/heartbeat`.
- An app update kills the old versioned supervisor and starts the new one, so
  the publisher actually changes on upgrade instead of leaving 4.3.0 running.
- Diagnostics includes the published flag and raw status line.

## What changed in 4.3

- Home shows the real chain state: rooted, needs-reboot, no-allowlist, stalled
  or a retry countdown, read from the `root-stage` file the chain persists.
- A root side card reports heartbeat age, supervisor, watchdog, kernel module,
  exploit mutex and boot scripts from the paths the supervisor publishes.
- The run card shows the live phase and an elapsed timer instead of an
  unlabelled progress bar; the last pass is a structured row (rc, duration,
  action).
- Root-side actions appear only when they apply: reboot (confirmed) on
  needs-reboot, manager deep link and copy-su on no-allowlist.
- The auto-root switch writes its intent to device-protected storage and the
  supervisor honours it, so toggling it off is no longer undone every 2 minutes.
- Bottom navigation replaces the FAB menu; whole-row toggles; status colour
  tokens in the theme; severity colouring and per-pass dividers in the log.
- Diagnostics export includes the chain state, root side, last Knox Guard
  result and `sup.log`.

## What changed in 4.2

- A failed stage no longer poisons the boot: the mutex `/dev/df` is released on
  every hard stage-2 failure, `finit_module -EEXIST` counts as loaded, and
  stale `/dev/dfm*` markers from an earlier pass are ignored.
- Each chunk is read once and reused for retries instead of recomputing IVs
  against half-patched page cache; `crash_dump64` and `libbinderdebug.so` are
  restored after the chain.
- The keep service runs in `:chain` with a file-locked chain claim, so the UI
  cannot start a second exploit over a boot pass.
- `BootChain` stopped holding a class monitor for minutes: `tryLock`, a bounded
  60 s wait on a held mutex, explicit `needs-reboot` and `no-allowlist` states,
  and a 30-minute backoff after six failures in one boot.
- Root-side supervisor v2 re-enables its own components, clears a force-stopped
  package, clears a poisoned mutex while `su` is dead, and has an independent
  `dfroot-watch.sh` respawner.
- The Knox Guard pass no longer blocks the keep tick.

## What changed in 4.1

- Native patching batches 4 KB page-cache chunks instead of forking
  `crash_dump64` for every 16-byte block.
- Stage 2 reports ksud exec success/failure through a pipe instead of a fixed
  wait.
- JNI validates keys, ICV length, port, socket type and paths.
- UI probes only while visible and reuses a fresh root heartbeat.
- The keep service stops when auto-root is off and root is dead.
- Logs rotate at 512 KB and render lazily.
- Native and Java metrics are included in diagnostics.

## Build

Requirements: JDK 21, Android SDK Platform 37, Build Tools 37 and NDK
`29.0.14206865`.

```sh
./create-keystore.sh
./gradlew :app:assembleRelease
```

Fast internal build without R8 or resource shrinking:

```sh
./gradlew :app:assembleRelease -Pdfroot.minify=false
```

Tests and artifact checks:

```sh
./gradlew :app:test
./tools/check-build.sh
```

CI runs the same steps on push, pull request or manual dispatch and uploads the
APK as an artifact. Tag releases need `DFROOT_KEYSTORE_B64`,
`DFROOT_STORE_PASSWORD`, `DFROOT_KEY_ALIAS` and `DFROOT_KEY_PASSWORD` in
repository secrets. Without them, publish the locally signed APK manually.

## Notes

- Return code `0` means the payload root socket, late-load and `su` probe all
  succeeded. KernelSU still controls the allowlist; the app probes `su`.
- The late-loaded KernelSU module is volatile: a reboot removes it and the
  auto-root chain runs again on the next boot.
- The UMH root helper runs in `u:r:kernel:s0` and cannot traverse the app's
  device-protected directory on this kernel. `ksud` is therefore passed to the
  helper through its stdin file descriptor instead of a filesystem copy.
- The virtual KASLR base changes every boot. Never reuse a cached base across
  reboots.
- Never `rmmod kernelsu`; it panics the kernel.
- The Knox Guard TA unlock can write a one-way fuse. Treat it as irreversible.
- This is not a portable root tool.

## Project layout

```
app/src/main/java/df/root/    app, service, state, UI and logs
app/src/main/assets/ksud      KernelSU v3.3.0 Samsung late-load userspace
app/src/main/assets/kgta_helper
payload/src/                  CVE-2026-43499 GhostLock payload + root helper
payload/src/targets/          exact A36 target offsets and oracle profile
tools/                        payload build script and artifact checks
```

## Credits

Exploit work is not mine. Key upstream projects:

- diabl0w, DFRoot: https://github.com/diabl0w/DFRoot
- LSPosed, LSPromise: https://github.com/LSPosed/LSPromise
- polygraphene, DFReroot: https://github.com/polygraphene/DFReroot
- combeng6th, DirtyInit: https://github.com/combeng6th/DirtyInit
- tiann, KernelSU: https://github.com/tiann/KernelSU
- rushiranpise, Root My Galaxy Next: https://github.com/rushiranpise/Root-My-Galaxy-Next
- BuSung-dev, Root My Galaxy Payloads: https://github.com/BuSung-dev/Root-My-Galaxy-Payloads
- marin-m, vmlinux-to-elf: https://github.com/marin-m/vmlinux-to-elf

A36 port and Compose UI: @tsuchinaka

## License

The A36 port, UI and service code are MIT (`LICENSE`). Bundled binaries and
upstream sources keep their own licenses; see `NOTICE.md`.
