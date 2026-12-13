<!-- Sound -->
## Latency (measured)

From the jump press to the jump being heard, before (SMB3-67 first cut) and after the fixes:

| Source | Before | After | Notes |
|---|---|---|---|
| Simulation tick | 0-17 ms | 0-17 ms | The press is read on the next 60 Hz tick. The jump's sprite waits for the same tick. |
| First play of an effect | ~50 ms, once | 0 | Effects are now loaded when the engine attaches. |
| Lead-in in the file | ~15 ms | 0 | Trimmed by `SoundEffectTrimmer`. |
| OpenAL Soft output buffer | **60 ms** | **22 ms** | Set up from inside the process by `OpenAlSoftConfiguration` (below). |
| Windows audio engine and hardware | not measured | not measured | Outside what OpenAL reports. Bluetooth adds roughly 100-200 ms. |

The renderer is OpenAL Soft 1.23.0, bundled with LWJGL 3.3.2, at 48 kHz with `ALC_REFRESH` 50. That means 20 ms
mixing periods, about three of them queued.

- jME's `AudioNode.playInstance` adds nothing: it binds the buffer and calls `alSourcePlay` straight away
  (`ALAudioRenderer.playSourceInstance`). `play()` on a fresh node, which effects use since SMB3-49, does the same.
- **The OpenAL buffer can be shrunk with an OpenAL Soft config file.** With `period_size = 480` and `periods = 2`
  under `[general]`, the measured source latency drops from 60 ms to **22 ms**. `period_size = 240` measured the
  same 22 ms, which is probably the Windows shared-mode floor.
  - OpenAL Soft reads that config only from a file: the one named by the `ALSOFT_CONF` environment variable, or a
    per-user `%APPDATA%\alsoft.ini` (which would apply to every OpenAL Soft program on the machine). It reads it
    once, when the library loads.
  - Asking at runtime does not work: `alcResetDeviceSOFT` with `ALC_REFRESH` 100, 200 or 400 left the refresh at 50.
- **What the project does: `OpenAlSoftConfiguration`, entirely inside the process.** `GameEngine.start()` calls
  `apply()` just before `super.start()`, which opens the audio device.
  - It writes the two settings to a temp file (`smb3-openal-*.ini`, deleted on exit).
  - It sets `ALSOFT_CONF` to that file in the process's own environment, through `NativeEnvironment`.
  - It runs once per process. A variable already set when the JVM started is left alone, so a config of one's own
    wins.
  - No file, Maven setting or IDE setting is needed, so it works the same from the IDE, from Maven and from the fat
    jar. An earlier version used a project-root `alsoft.ini` plus the variable set by the launcher; it was dropped
    for this reason.
  - A failure is logged as a warning, and sound then plays on OpenAL's defaults.
- **Why setting the variable from inside the process works.** `System.getenv` is a copy taken when the JVM starts,
  and Java has no setter. `NativeEnvironment.set` calls the OS through the Foreign Function API instead:
  `SetEnvironmentVariableW` (kernel32) on Windows, `setenv` (libc) elsewhere.
  - The `OpenAL.dll` LWJGL ships links the C runtime statically: it imports no `ucrtbase` / `api-ms-win-crt-*`.
    Its C runtime therefore copies the process environment (`GetEnvironmentStringsW`) only when the DLL loads,
    which is after the call. LWJGL loads the DLL when jME creates the device, and the variable stays set for every
    later engine in the same process.
  - Measured on two engines started one after the other in one JVM, with no variable set outside: refresh 100 and
    22 ms device latency on both.
  - `setenv` on Linux and macOS is not tried yet.
- **Native access.** The Foreign Function calls are restricted methods: the JDK warns now and will refuse them in a
  future release unless native access is enabled. `pom.xml` adds `Enable-Native-Access: ALL-UNNAMED` to the jar
  manifest (`maven-jar-plugin`), which the Spring Boot fat jar keeps. Runs from the IDE or from tests only print
  the warning, which LWJGL's own `System::load` already triggers.
  - If the JDK ever refuses, the `IllegalCallerException` is caught by `apply()`.
- The trade-off of the small buffer is a smaller safety margin: if the mixer thread misses a 10 ms period, the sound
  crackles. The fix then is `OpenAlSoftConfiguration.PERIODS = 3`, about 32 ms.
