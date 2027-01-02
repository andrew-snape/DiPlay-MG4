# Unreleased

# MG4CPlay 0.8.1 (SWI165 fork), 2027-01-02

From a second check of calls, Siri, the microphone and the dashboard against the 0.7.0 car logs. None of it has been tried in the car yet.

- **Declining a call on the car's screen no longer answers it.** With **Show calls to the car** on, declining sent CarPlay the same button as answering. It now sends the decline button. Answering is ignored if the call is already running, as that would hang up. The log says `Telecom: decline from the car -> CarPlay button=3`.
- **One press of the wheel's phone key can't answer and then hang up.** The car may pass the same press on through its own phone system. A second press from there within 1.5 seconds is dropped.
- **Echo is still removed if the car's canceller drops out.** If the car's phone output or microphone wouldn't open or stopped during a call, the call carried on with no echo removal at all. **Echo suppression on calls** now takes over, if it is on. The log says `software echo suppression on`.
- **Turn distances on the dashboard match CarPlay under 1 km.** The app misread the iPhone's code for metres and used its own rounding, so 15 m could show as 10 m and 25 m as 30 m. It now uses the number CarPlay shows. Logs say `via phone`.

# MG4CPlay 0.8.0 (SWI165 fork), 2027-01-02

- **Works with the SnapeOS home screen, if you have it.** SnapeOS 0.8.11 and newer can show on its CarPlay card whether CarPlay is connected, the next turn and the song, with play, pause, skip and a Reconnect button. It can also show a small Apple Maps (test), set in SnapeOS and off by default. The map starts at the iPhone's next connection, and only when **Apple Maps on the dashboard** isn't using the iPhone's second picture. Only SnapeOS signed with the same key is answered. Without SnapeOS nothing starts and nothing changes. Not yet tried in the car.

# MG4CPlay 0.7.1 (SWI165 fork), 2027-01-02

- **Album art stays when you skip to another song on the same album.** With **Song on the dashboard (test)** on, the cover went when the next song came without a picture of its own, as the iPhone does within an album (car log, 2027-01-02). The album's last cover is now kept while the album and artist are the same. The cover also no longer blinks off for a moment as CarPlay starts. The log says `(the album's last one)` when it is used, and when each picture starts. Not yet tried in the car.
- **Download to iPhone shows the whole QR code.** The code now sits beside its text and fits the car's low, wide screen. Its bottom rows were cut off before. Not yet tried in the car.
- **Fewer switches in everyday settings.** Options only used for finding faults are now on one page, Settings > Help > **Tests**. Ones that worked in the car have lost their "(test)" label: show calls to the car, tag music as CarPlay, car echo canceller, song and directions on the dashboard, 5 GHz hotspot and the car's MFi chip. Nothing you had turned on or off changes.
- **Ask for sound as the car's CarPlay (test) is gone.** In the car on 0.7.0 it left CarPlay with no sound: the car took the sound back half a second after giving it, and went to the radio. If it was on, it no longer does anything.
- **Apple Maps on the dashboard asks the car a second way which page is open.** No map showed on 0.7.0 because the car's property service didn't say. The app now asks the car's instrument cluster service first, as MG4Play (Skittle6938/MG4Link) does. If neither answers, the map isn't offered, so the iPhone no longer sends a second picture that nobody sees. Not yet tried in the car.
- **Calls start with a slightly longer buffer.** Over Wi-Fi a call's sound can arrive in bursts, which broke up calls on another head unit. Calls now queue 120 ms before they start, up from about 40 ms. Calls through the car echo canceller are unchanged (upstream DiPlay [#1347](https://github.com/shihabal3amri/DiPlay/pull/1347)). Not yet tried in the car.
- **Safer connection checks.** Nothing on the network can now start a picture, microphone or control session before it proves it is your paired iPhone. Damaged or hostile data is refused instead of crashing the app, and the hotspot password is hidden in message traces (upstream DiPlay [#1425](https://github.com/shihabal3amri/DiPlay/pull/1425), [#1261](https://github.com/shihabal3amri/DiPlay/pull/1261), [#1263](https://github.com/shihabal3amri/DiPlay/pull/1263), [#1264](https://github.com/shihabal3amri/DiPlay/pull/1264), [#1197](https://github.com/shihabal3amri/DiPlay/pull/1197)).
- **Fewer failed connections.** CarPlay keeps going if Bluetooth closes just after the Wi-Fi session starts, the iPhone gets its answer again if the first one was lost, and a burst of route updates after a Wi-Fi stall no longer ends the connection (upstream DiPlay [#1178](https://github.com/shihabal3amri/DiPlay/pull/1178), [#1280](https://github.com/shihabal3amri/DiPlay/pull/1280), [#1348](https://github.com/shihabal3amri/DiPlay/pull/1348)). Not yet tried in the car.

# MG4CPlay 0.7.0 (SWI165 fork), 2027-01-01 (pre-release)

Ideas and car facts from MG4Play (Skittle6938/MG4Link), a CarPlay app for other MG4 firmware. The code here is our own. None of it has been tried on SWI165.

- **Call and Siri microphone no longer waits for the network.** Recording and sending now run on separate threads with a short queue between them, so a slow encode or Wi-Fi send can't make Android drop what you say. MG4Play lost about 30% of the voice on an MG4 when both ran on one thread, as ours did. Always on. The microphone log line adds `capturedMs=`, `dropped=` and `queueMax=`.
- **Muted car microphone is opened for CarPlay.** With Wi-Fi audio, if the car has left Android's microphone muted when a call or Siri starts, it is opened and the mute is put back afterwards. Always on.
- **Ask for sound as the car's CarPlay (test).** Settings > Sound, off, SWI165 only. Asks the car for sound under the name of its own CarPlay app, which the dashboard and home screen may look for.
- **Song on the dashboard (test).** Settings > Car, off, SWI165 only. Sends the title, artist, album, album art and position to the car's own CarPlay media service. It probably needs **Tag music as CarPlay (test)** on as well. Album art comes from the iPhone over iAP2 file transfer, which is new.
- **Apple Maps on the dashboard (test).** Settings > Car, off, SWI165 only. Draws a small live map on the dashboard's navigation page. It only starts if Android lists a second screen, which hasn't been checked on this car; the log says which.
- **Keep the car hotspot on 5 GHz (test).** Settings > Connection, off, SWI165 only. Turns the car's own Wi-Fi off and moves the hotspot to 5 GHz, channel 36 to 48. The name and password stay the same, and turning the switch off puts the old settings back. Saved hotspot details that ask for another band or channel are left alone.
- **Less video delay on H.264.** On Android 9, when the stream says its frames are never reordered, the MediaTek decoder is asked not to hold any back. If the decoder refuses, it starts the old way. HEVC (the default) is unchanged.
- **Car MFi chip probe checks the signature.** The probe now checks the chip's test signature against its own certificate and logs `matchesCert=`.

# MG4CPlay 0.6.0 (SWI165 fork), 2026-12-22 (pre-release)
- **Car hotspot.** On supported MG4s, opening the app or tapping Connect in Car hotspot mode starts the saved hotspot and waits up to 12 seconds for Android to report it ready. If startup fails, you can retry or open car settings. Wi-Fi Direct leaves the car hotspot alone. If the firmware hides the hotspot state, opening the app still asks for it once. Needs a car test (A4).

- **Voice notes and dictation.** Accept app microphone requests on the default and compatibility audio streams (upstream DiPlay [#548](https://github.com/shihabal3amri/DiPlay/pull/548)). For recordings without playback, start the microphone after 500 ms (upstream [#566](https://github.com/shihabal3amri/DiPlay/issues/566)). Calls still wait for playback, and the microphone stays off if CarPlay disconnects during setup. Needs a car test (D2l).

# MG4CPlay 0.5.0 (SWI165 fork), 2026-11-25 (pre-release)

- **Car echo canceller for calls (test, not yet tried on SWI165).** Ported from kennyvv/DiPlay-MG4-Plus 0.2.9-mg4.96-swi68.14, where it removed call echo in an SWI68 car (the other person said the echo was gone; its echo test measured 13.4 dB less echo). The head unit cancels call echo in its audio HAL (Nuance ECNR), but only for call audio on its own "Phone Direct Out" output (device `0x400`, direct `VOICE_CALL` track, 8/16/24 kHz mono) while its "Carplay Phone input" microphone (input flag `0x200`) is open. Java can't open either on Android 9, so a small native library (`libmg4_call_audio.so`) opens them the way the car's own CarPlay library does. 48 kHz calls are halved to 24 kHz on the way out and doubled on the way in. If the output stops taking audio for 0.5 s the call carries on the normal track; if the car microphone gives nothing in 1.5 s the call switches to the plain microphone. Software echo suppression is skipped while the car microphone is in use, and the car microphone is used whatever Microphone (test) is set to, as in the fork. New switch **Car echo canceller for calls (test)** (Settings > Sound, off, SWI165 only; applies on reconnect) and **Test call echo**, which plays a test sound through both paths without a call and reports how much came back (`Call echo test:` lines, WAVs in Download to iPhone). Log: `Microphone test: ... carEchoCanceller=ok`, `Audio: ready audioType=telephony route=car phone output`, `Microphone telephony: started source=car phone input`. Test plan I15 and I16.
- **Car microphone processing for Siri (test, not yet tried on SWI165).** Settings > Sound > Microphone, off, SWI165 only. Siri records from the car's Siri input (`VOICE_RECOGNITION` with the car's `0x100` input flag) at 24 kHz, doubled for a 48 kHz stream, so the car's noise reduction runs, as the car's own CarPlay does. If it gives nothing in 1.5 s, Siri uses the normal microphone. Only used with Microphone (test) on Automatic. From kennyvv/DiPlay-MG4-Plus, where it worked in an SWI68 car. Log: `Microphone speechrecognition: started source=car Siri input (VOICE_RECOGNITION, flag 0x100, 24000 Hz)`, or `car Siri input not used (rate=...)` when the stream's rate doesn't fit. Test plan I17.
- **Calls get their own audio focus (test, not yet tried on SWI165).** Settings > Sound, off, SWI165 only. DiPlay holds one focus request for all CarPlay audio, and music ranked above calls, so while a music stream was open the car saw a music request during the call. With the switch on, a call takes the request ahead of music for the whole call (`GAIN_TRANSIENT`, voice communication, car source 53, with the existing 200 ms retry), as the car's own CarPlay asks, and music takes it back after. The car echo canceller's call path now tags its request with car source 53 too. From kennyvv/DiPlay-MG4-Plus, where it worked in an SWI68 car. Log: `Audio: focus requested channel=CALL ... tracks=MEDIA,CALL callOwnFocus=on`. Test plan I18.
- **Call focus lines reach the report.** The report drops any line containing `PHONE ` in capitals, so `Audio: focus requested channel=PHONE` and the other call focus lines never reached it. Calls now log as `channel=CALL` (from kennyvv/DiPlay-MG4-Plus).

- **Car MFi chip probe fixed for the 3.0 chip (not yet tried in the car).** The 0.4.0 car report (2026-11-13) shows this car has an MFi 3.0 chip (`deviceId=0x300`, 608-byte certificate). Id, serial and certificate read fine, but the probe's test signature used a 20-byte digest, which is the 2.0C size. The chip waits for 32 bytes, so `CreateSignature` timed out after 3 s (`IOException: Try again`), and the session's own chip open then failed the same way and fell back to the bundled identity. The probe now sends 32 bytes to a 3.0 chip. Test plan I13 and I14.

# MG4CPlay 0.4.0 (SWI165 fork), 2026-11-12

- **Car MFi chip probe and test option (not yet tried in the car).** On MG4 the app now asks the car's own MFi authentication chip, through the `mfid` socket, for its device id, serial, certificate size and a signature on a fixed test digest, and logs the result with the exact error if it can't (`Car MFi chip:` lines in the session log, plus a `Car MFi chip:` line in the report header). It is read only and never affects the session. A new switch, **Use car's MFi chip (test)** (Settings > Car > Authentication, off by default), signs the iPhone's authentication (iAP2 and AirPlay auth-setup) with that chip instead of the bundled identity. Applies after reconnect. If the chip can't be read, is a version the app doesn't handle, or fails while signing, that connection (or the rest of the run) uses the bundled identity and the log says why. Test plan I13 and I14.
- **Settings hide the car's side bar.** The settings screen now follows the Full screen choice and hides the car's navigation bar, as CarPlay does. Swipe from the screen edge to bring it back briefly. Not yet tried in the car.
- **Software echo suppression on calls (not yet tried in the car).** The 0.3.3 car log (2026-11-13, call at 06:58) shows `Microphone telephony: started source=MIC ... aec=unavailable`: this head unit has no Android echo canceller, so the other person still heard themselves. Turning **Calls over CarPlay only** off doesn't change this, because the iPhone still sends the call over CarPlay. DiPlay now works out how loud the call audio it plays is, learns the delay and strength of the echo in the microphone, and turns the microphone down while it is no louder than that echo. When you talk over the other person, your voice is louder than the echo and passes through. New switch **Echo suppression on calls** (Settings > Sound, on by default) so it can be compared with it off. The log shows `swEcho=on` on the `Microphone telephony: started` line, and each 5 s stats line adds `echo=on lag=...ms corr= coupling= suppressed=%`. Recordings from **Record microphone (test)** now hold the suppressed audio. Test plan D2j.
- **More call diagnostics (not yet tried in the car).** To tell whether a call also reaches the car's own phone through Bluetooth hands-free: the log now says whether hands-free was kept or released (`car Bluetooth: hands-free kept connected` or the release lines), the hands-free link state after the handoff and on every change, whether the car's Bluetooth call audio opens (`hands-free call audio (SCO) state=`), and any call the car's phone sees (`car phone call changed`). The `Audio: mode set=2` line adds `scoOn= speaker= btA2dp=`. The report header and the session line show `callsOverCarPlayOnly=`. `Microphone telephony: echo delay found lag=...ms` states how long the call takes to come back from the speakers, which also shows the delay callers hear. Test plan D2k.

Also in 0.4.0, ported from the car's stock AllGo CarPlay app (docs/MG4_SWI165_ALLGO_NOTES.md). Also two new options: Screen size reported to iPhone and Narrow-band calls. All MG4 only and **not yet tried in the car**: test plan section I.

- **Show calls to the car (test).** Settings > Sound, off by default. Lists each CarPlay call with the car's Telecom (a `CarPlayPhone` account, as stock does), so the car's phone system and audio policy see a call in progress. Answering or hanging up on the car's call screen presses CarPlay's hook switch. Log lines start `Telecom:`.
- **Car phone mode for calls (test).** Settings > Sound, off by default. Tells the car's audio policy `carplay_source=phone` while a CarPlay call track plays and clears it afterwards and on session stop, as the stock audio library does. Log: `Audio: car phone mode on|off ... result=`.
- **Microphone (stock).** An option under Microphone (test): plain microphone for calls, as the stock library uses. Siri keeps voice recognition. Automatic now uses the same sources; the stock library also sets vendor input flags that Java cannot set.
- **Tag music as CarPlay (test).** Settings > Sound, off by default. Marks the music track as the car's CarPlay source (50), which should switch the cluster to its CarPlay music page. On Android 9 it plays music by usage instead of the music stream, which may change routing: if music goes silent, turn it off. Log: `Audio: music track car source=`.
- **Vendor call listener.** Logs every `onCallStatusChanged` from the car (`Vendor call status:`). When the car's own Bluetooth call starts, CarPlay gives up audio focus and takes it back when the call ends.
- **Phone focus retry.** If a call's audio focus request is refused it is asked for once more after 200 ms, as stock does. Both attempts are logged.
- **Display report.** Logs `com.saic.conn.display.report`. When the display comes back, a key frame is requested. The session is never torn down. Which value means off is unconfirmed.
- **Mute key during Siri.** The wheel mute key mutes Siri's voice while Siri is active; the next press or volume up restores it. Music and calls are not touched. Log: `Wheel raw key: code=301 ... Siri audio muted`.
- **Screen size reported to iPhone.** Settings > Display, MG4 only. Automatic (default) is as before. Stock (244 x 80 mm) sends the car's own app's physical size, which changes how big CarPlay draws icons and text. The picture size is unchanged. Applies after reconnect. Log: `Screen size reported to iPhone:`. Test plan I11.
- **Narrow-band calls (test).** Settings > Sound, off by default. Offers the iPhone only 8 kHz PCM for the call audio stream, in both directions (the stock library reads `persist.sys.carplay.narrow_band` for this). Siri and music are unchanged. Applies after reconnect. Log: `Call audio formats offered:`. Test plan I12.
- **Stock native libraries in diagnostics.** Save report and Download to iPhone now include any `libjni_carplay*.so` and `libcarplay*.so` found in `/system/lib`, `/system/lib64`, `/vendor/lib` and `/vendor/lib64` (read only; sizes are listed in the report).
# MG4CPlay 0.3.3 (SWI165 fork), 2026-11-12

- **Calls use the plain microphone by default (not yet tried in the car).** The car's own CarPlay audio library (`libCarPlayPlatformAudio.so`, pulled from the car 2026-11-12) opens `AudioSource.MIC` for calls and `VOICE_RECOGNITION` for Siri, mono 16-bit, and never `VOICE_COMMUNICATION`. DiPlay now does the same on Automatic; before, calls asked for `VOICE_COMMUNICATION`, which this head unit may refuse or leave silent. The echo canceller is still attached and logged. The log shows `Microphone telephony: started source=MIC ... aec=...`. Test plan D2i and C8. See [docs/MG4_SWI165_ALLGO_NOTES.md](docs/MG4_SWI165_ALLGO_NOTES.md).

# MG4CPlay 0.3.2 (SWI165 fork), 2026-11-11

- **No more `-hud-test` in the version.** The installed app, its report header and the update check now show `0.3.2`, not `0.3.2-hud-test`. The package name is unchanged (`com.shihab.diplay.hudtest`), so 0.3.2 installs over your current build and keeps its settings and pairing. Older installs showing `0.3.1-hud-test` still get the update offered.
- **Cluster turn distance matches CarPlay (not yet tried in the car).** The instrument cluster showed the iPhone's raw distance to the next turn (537 m, then 512 m) while CarPlay's screen showed 600 m, then 500 m. The cluster now gets the value CarPlay shows (the iPhone's display text and units), and if the iPhone does not send one, the raw distance rounded to 100 m above 500 m, 50 m above 100 m and 10 m below. A new distance is sent only when the shown value changes. The log has a `Cluster nav: distance raw=... phoneText=... units=... shown=...m via phone|rounded` line for each change: `via rounded` means the iPhone's display text was missing or not trusted. Test plan D4.

# MG4CPlay 0.3.1 (SWI165 fork), 2026-11-10

- **Call echo fix (not yet tried in the car).** On 2026-11-11 the person on the other end of a call heard themselves, which stock CarPlay in the same car did not do. Calls now turn on Android's echo canceller on the microphone. The log shows `Microphone telephony: started source=VOICE_COMMUNICATION ... aec=on`. If it says `aec=unavailable`, the head unit has no canceller and echo needs another fix. Test plan D2i.

# MG4CPlay 0.3.0 (SWI165 fork), 2026-11-10

First release under the new version scheme (`MAJOR.MINOR.PATCH`, see [docs/VERSIONING.md](docs/VERSIONING.md)). It replaces `0.2.9-mg4.98` and contains the same code, so there is nothing new to test in the car. The in-app update offers it because the numbers compare higher.

- **Version name.** `0.2.9-mg4.N` is retired. The version now lives in `version.properties` and `scripts/bump_version.sh` changes it. `versionCode` carries on from 126.
- **Still not tried in the car** (from mg4.96 to mg4.98): in-app pairing, the two-pane Settings, vendor-library removal, the Siri microphone clock fix, microphone recording and the Siri PCM option. See test plan sections D, E, F and H.

# Test builds before 0.3.0 (0.2.9-mg4.62 to mg4.98)

The entries below are the old per-build notes, kept as history. Each `mg4.N` was one build; `0.3.0` is the first named release.

mg4.98 (test build). Microphone tests for Siri dictation and calls. Not yet tried in the car: test plan D2c to D2h.

- **Why.** Siri hears you but writes the wrong words, and nobody has confirmed callers can hear you. The audio reaches the iPhone on time and at a good level, so this build finds out whether the fault is the timing (fixed in mg4.97, also untested), the Opus encoding or the car's microphone itself.
- **Record microphone (test).** Settings > Sound. Off by default. Keeps the first 10 seconds of each Siri request and each call as a WAV on the car, taken before encoding (the newest 8). **Download to iPhone** then sends one zip with the report and the recordings, so you can listen to what Siri and callers were sent. Turning it off deletes them. The log shows `Microphone <type> recording saved file= bytes=`.
- **Siri microphone as PCM (test).** Settings > Sound. Off by default, applies after a reconnect. Offers Siri plain audio only, so the software Opus encoder is out of the path; calls keep Opus. The log shows `Microphone speechrecognition: started ... codec=LPCM`. If CarPlay loses sound with it on, turn it off: removing Opus from every microphone format did that in mg4.67.
- **Noise floor.** Each `Microphone ... stats` line now ends with `floorDb=`, the quietest 20 ms in the window. If it sits close to `rmsDb`, the cabin is never quiet enough for Siri to hear the end of speech.
- The log and report have a `Microphone test: siriFormat= recording=` line.
- **Other languages removed.** The Simplified Chinese, Arabic, Russian and Spanish translations were about 130 strings behind English and unchecked, so the app is now English only. The **Language** row (Settings > General) and the App language button in the CarPlay menu are gone. A saved language choice is ignored.

mg4.97 (test build). Siri microphone fix. Not yet tried in the car: test plan D2c, D2d.

- **Siri microphone fix.** The microphone's RTP clock always counted at 48 kHz, so when the iPhone asks for Opus at 24 kHz (usual for Siri) or 16 kHz (usual for calls), each 20 ms packet claimed to be 40 ms or 60 ms long and the iPhone heard speech full of gaps. The microphone now counts at the negotiated rate (the same fix upstream #644 made for playback). The 2026-11-04 report showed the microphone sending clean audio at a good level on all three sources, and Siri still failing on each. Calls get the same fix; check callers still hear you clearly. The log now shows `airplay audio format ... audioFormat=0x... rtpClock=` and the microphone line ends with `rtpClock= tsStep=`.

Vendor library and ABRP removed. Not yet tried in the car: test plan D5, D6, D7, D9, D10.

- **Vendor library removed.** The `MG4ABRP` submodule (`EVHardware`) is gone, so CI no longer fails cloning it. Car reads are our own read-only code in `shared/.../vehicle/`: the SAIC hub and its `vehiclecharging` and `vehiclecondition` services, and the car's CarPropertyManager.
- **SWI165 only for car data.** Car reads (battery, range, charging, gear, speed, park) are off on SWI68, SWI69, SWI131, SWI132 and SWI133. SWI69 and the others lose car data; nothing else changes on them.
- **ABRP removed.** The live telemetry uploader, its settings and its account are gone. A saved ABRP account is deleted on first start.
- **Car data page.** Settings > Car > MG4 vehicle > **Car data** shows the firmware, the hub and property state, and each car value with the source that answered.
- **Apps category removed** from the two-pane Settings, since ABRP was its only row.

mg4.96 (test build). Not yet tried in the car: test plan E6, F12.

- **Pair your iPhone inside the app.** On MG4, **Pair another** (or **Open Bluetooth** when no iPhone is paired) now searches for nearby phones in MG4CPlay, lists them, and pairs when you tap one, with the confirm-the-code step shown in the app. It saves the iPhone and connects. If the car's Bluetooth refuses any step, it opens the Android Bluetooth settings as before. Log lines start with `Pairing:` in the Settings changes section of the report.
- **USB CarPlay removed on MG4.** The mg4.95 car log shows the iPhone could not be claimed (`Android could not claim USBMUX interface 1`) and then left the USB bus, which fits the car's own wired CarPlay holding it. That is outside the app's control. The USB button, the USB choice in Settings > Connection and the VPN prompt are gone, and a saved USB choice now means wireless. The USB code stays in the tree, unused.
- **Stall diagnostics.** When audio or video stops arriving for a second or more, the `Receive:` line now ends with `stall=[...]`: hotspot packets in and out, signal, load and garbage collection time, at most once every 10 seconds. The mg4.95 drive showed two 2 to 5 second freezes where both streams stopped together and the car received almost nothing, which points to the Wi-Fi link or the iPhone, not the app. The app cannot raise the kernel's 512 KiB socket buffer cap.
- **Music buffer 2000 ms.** New longest setting. It rides out a short Wi-Fi dropout and adds about a second of music delay. Calls, Siri and prompts are unaffected.

New Settings screen on MG4: built and unit tested, not yet tried in the car (test plan section H).

- **Two-pane Settings on MG4.** A category list on the left (Connection, Display, Sound, Car, Apps, General, Help, About) and the chosen category on the right, like iOS Settings. Short lists (CarPlay size, colour range and so on) open as a page of rows with a tick, not a dialog. Other head units keep the old settings page.
- **Reconnect is clearer.** The **Apply and reconnect** dialog button is gone. Rows that need a reconnect carry a **Reconnect** tag, and changing one while CarPlay runs shows **Some changes apply after CarPlay reconnects. Reconnect now**.
- **Behaviour change.** Dark mode at sunset, Car battery on iPhone and Video while parked no longer reconnect CarPlay by themselves; they take effect straight away.
- **Connection setup is now Settings > Connection** on MG4. Send location to iPhone is under Car > Driving.
- **Settings changes in the report.** The diagnostic report lists the last 40 changes (`--- Settings changes (newest last) ---`).
- **MG4 only.** Removed the code for other cars that came from upstream: the windshield HUD and cluster directions, the ADB battery, wheel-speed and parked readers, the cluster-map screen and its settings, and their steering-wheel key codes. MG4 cluster directions, battery, charging, wheel speed, gear and video while parked are unchanged. Saved battery, connector, low-charge and video choices carry over. Not yet tried in the car.

Four fixes ported from upstream DiPlay ([shihabal3amri/DiPlay](https://github.com/shihabal3amri/DiPlay)). Not yet tested in the car.

- **USB microphone at 48 kHz** (upstream #1148). When the iPhone asks for 48 kHz PCM without naming a packet size, MG4CPlay now sends 10 ms per packet instead of 20 ms, so each packet fits the 1,500-byte link and no longer splits in two. Upstream, those split packets made voice messages, Voice Memos and dictation over USB record silence. Siri (24 kHz) and calls are unchanged. The `Microphone <type>: started` line now shows `codec=` and `frameMs=`.
- **Faster wireless Bonjour** (upstream #972). The address handed to JmDNS already carries its `carplay-…` name, so JmDNS doesn't ask the system resolver for it at start-up.
- **Quieter USB log** (upstream #1144). Bare USB TCP acknowledgements and large writes are logged for the first 50 only; connection opens and closes are always logged. Logcat only.
- **iPhone USB id hidden in the report** (upstream #1141). The hyphenated iPhone USB id (`00008110-001E2C3A0123401E`) is now redacted like other identifiers.

# MG4CPlay 0.2.9-mg4.95 (SWI165 fork), 2026-11-03

- **USB CarPlay now authorises itself when the dialog cannot start.** In the mg4.93 car report the head unit said the VPN dialog existed, so the app launched it and crashed (`CarPlayHostActivity.kt:584`). If that launch fails, the app now falls back to authorising its own VPN, as it does when the dialog is missing. Log: `USB VPN: consent dialog launch failed` then `authorised for this app` or `self-authorisation failed`.

# MG4CPlay 0.2.9-mg4.94 (SWI165 fork), 2026-11-03

- **USB CarPlay no longer crashes on a missing consent dialog.** If launching Android's VPN dialog still fails on this head unit, the app now logs `USB VPN: consent dialog launch failed` and shows that USB CarPlay could not start, instead of closing.
- **Crash report in English.** The previous-crash dialog was in Turkish (from upstream); it now reads Previous crash report, Copy, Close.

# MG4CPlay 0.2.9-mg4.93 (SWI165 fork), 2026-11-03

From the mg4.92 car test.

- **Siri on hold.** Holding the wheel voice button now opens Siri as soon as the car reports it held (about half a second), instead of on release; letting go afterwards does nothing. A short press still opens Siri on release. The log shows `Wheel raw key: code=287 down=true long=true -> Siri sent=true`.
- **USB CarPlay works without the missing dialog.** USB CarPlay needs Android's VPN permission dialog, which this head unit doesn't have, so the app crashed opening it (2026-11-03). Choosing USB now counts as consent: the app (a system app on MG4) authorises its own VPN as the dialog would, for this app only. If that fails it says USB CarPlay could not start, instead of crashing. Log: `USB VPN: authorised for this app without the system dialog` or `self-authorisation failed`.
- **Australian labels.** The charging connector choice reads "CCS2 and Type 2 · Europe and Australia" (the MG4's plug here, and already the default), and the MG4 "Car battery for the iPhone" switch no longer says "needs ADB" (it reads the car directly).
- **Gears.** The selector reads 1 P, 2 R, 3 N, 4 D (car test 2026-11-03), so reverse and neutral now go to the iPhone correctly; before, everything but P was sent as D.
- **Microphone level.** Each `Microphone ... stats` line now ends with `peakDb= rmsDb= clipped=`, to tell a microphone that is too quiet or clipping from a network problem. In the mg4.92 test Siri's audio arrived complete and on time (no drops, encoding 5 ms per 20 ms frame), so its level is the next thing to check.
- **HEVC colour.** Colour range set to Limited still looks washed out with HEVC (test F11), so the car's video plane ignores the range hint. H.264 shows the right colours. No code change yet.

# MG4CPlay 0.2.9-mg4.92 (SWI165 fork), 2026-11-03

From the mg4.91 car report of 2026-11-03.

- **Dark mode follows the car.** The day/night probe found the car's own setting (`screen_day_night_mode`), which switches with the headlights; Android's night mode, and so CarPlay, already follows it. **Dark mode at sunset** is now off by default (a saved choice wins). In the report, `Dark mode on (car)` or `(sunset)` says which decided, and `(car, no position for sunset yet)` when sunset mode has no position; the old log said "sunset" in that case. `AirPlay dark mode=` now reaches the report too.
- **Vehicle lines in the report.** The MG4 wheel speed (`MG4 wheel speed started`, `MG4 first wheel speed`), gear (`MG4 gear raw=`) and charging (`MG4 battery ... chargeStatus= charging=`, on change) lines only went to logcat, which the report doesn't include. They now go to the session log, so tests D5–D7 can be read from a report.
- **Video while parked** label on MG4 no longer says "needs ADB" (#13).
- **Wheel voice button opens Siri.** The car test found the voice button is raw key 287. A press, short or held, opens Siri on release while CarPlay runs. The log shows `Wheel raw key: code=287 ... -> Siri sent=true`.
- **Update check.** Offers the highest newer release rather than the first one GitHub lists, and the diagnostic report shows the last check (`Update check: <time> installed=<version> repo=andrew-snape/DiPlay-MG4 up to date | found <version> | failed <error>`). README corrected: the check has used this fork's releases since mg4.84, not upstream.
- **Wi-Fi scan log.** The mg4.91 drive still showed audio hiccups about every 160 s with the Wi-Fi lock held, and the lost packets were counted by the car's UDP receive buffer (`udpRcvbufErrors`), with nothing lost on the Wi-Fi radio (`ap0RxDrop=+0`). Each scan the head unit finishes is now logged (`Wi-Fi scan done ... sinceLast=`), to check whether scans line up with the hiccups. Read-only; it never starts a scan.

# MG4CPlay 0.2.9-mg4.91 (SWI165 fork), 2026-11-02

Two fixes from upstream [xcertplay](https://github.com/shilapi/xcertplay) 1.4.1. Not yet tested in the car.

- **Wi-Fi high performance.** While wireless CarPlay runs, MG4CPlay holds Android's high-performance Wi-Fi lock, which keeps the car's Wi-Fi out of power saving. It is aimed at the stream freezes about every 160 s (test F10). New switch in **Display and performance**, on by default; turn it off to compare. The log shows `Wireless Wi-Fi lock acquired: mg4cplay:high-performance` (or `unavailable` if the car refuses it).
- **Location sent as the iPhone asks.** Each NMEA sentence (position, course, wheel speed) now goes in its own field, only the types the iPhone requested are sent, and an interval longer than a second is honoured. Before, all of them went in one field every second. The log's `start-location-information` line now shows the intervals too. A request naming no known type still gets everything.

# MG4CPlay 0.2.9-mg4.90 (SWI165 fork), 2026-11-02

Not yet tested in the car. Test plan steps D5–D8 cover it.

- **Car GPS and wheel speed to the iPhone.** **Report location to iPhone** is now on by default on MG4 (a saved choice wins), and asks for location permission once. With it, MG4CPlay sends the car's own wheel speed and gear with the GPS fix, read directly from the car without adb, so Apple Maps keeps moving in tunnels and car parks. Only gear 1 = P is known on SWI165; other gears are sent as D, and the log shows `gear raw=<n>` so a test can identify R.
- **Charging in Apple Maps.** The "charging" flag now comes from the car's charging status: AC (1) or DC (10) is charging; connecting, connected-but-waiting and stopped are not. Without a status it falls back to the plug or power flowing into the pack. The battery log line shows `chargeStatus=` and `charging=`.
- **Dark mode at sunset.** New **Dark mode at sunset** setting in **MG4 vehicle**, on by default. CarPlay goes dark between sunset and sunrise at the car's position, checked every minute and at each connection. The last place is kept, rounded to about 10 km, for start-up before a GPS fix. With no place, or the setting off, it follows the head unit's night mode as before. The log shows `Dark mode on (sunset)`.
- **Day/night probe.** No car day/night signal is known yet. On MG4 the log records Android's night mode, the screen brightness and any setting whose name suggests day/night, and every change to one while CarPlay runs (`Day/night probe:`). The diagnostic report has a `Day/night:` line.

# MG4CPlay 0.2.9-mg4.89 (SWI165 fork), 2026-11-02

Fixes ported from upstream DiPlay 0.2.19–0.2.22 ([shihabal3amri/DiPlay](https://github.com/shihabal3amri/DiPlay)).

- **Call and Siri audio clock** (upstream #644). For 16 kHz and 24 kHz Opus streams (calls, Siri, navigation prompts), DiPlay told the iPhone its playback position at the 48 kHz decode rate, up to 3x too fast. It now counts at the stream's own RTP rate. May help call quality; check whether the far end sounds clearer.
- **Wi-Fi drop detection on Android 9** (upstream #1042). TCP keepalive on the CarPlay control connection, so DiPlay notices about 20 s after the iPhone drops off Wi-Fi and reconnects, instead of a frozen picture until the screen is touched. Worth checking against the 160 s freezes (F8, F9).
- **Pinch and two-finger gestures** (upstream #912). Each finger keeps its own touch slot from press to release, so pinching in Apple Maps no longer jumps when the first finger lifts.
- **Drags over a slow link** (upstream #1134). A drag sends the finger's newest position instead of queueing every old one.
- **Hardening** (upstream #1122, #1123, #1125, #1126, #1128). Control requests, iAP packages, Bonjour probe replies, binary plists and USB network blocks are size-bounded. Screen, iAP, video-settings and event connections, and clock-timing replies, are accepted only from the iPhone that holds the control session. Upstream did not test this in car hotspot mode: if the picture or touch stops working, look for `rejected sender outside the control session` in the report.
- Not ported because the MG4 doesn't need them: upstream #804 (Android 9 here has no audio focus or MediaSession) and #994 (the call mode already returns to `MODE_NORMAL`).

# MG4CPlay 0.2.9-mg4.88 (SWI165 fork), 2026-11-02

- **Download to iPhone (test).** Settings > Diagnostics has a new **Download to iPhone** button next to **Save diagnostic report**, so a report no longer needs a USB stick. During wireless CarPlay the iPhone is already on the car's Wi-Fi (the car hotspot `ap0`, or the Wi-Fi Direct `p2p-*` group), so MG4CPlay builds the same redacted report and serves it once from a small web server bound only to that network's IPv4 address. A dialog shows a QR code and the link; scan it with the iPhone camera, and Safari downloads `MG4CPlay-<time>.txt` to share with AirDrop or save to Files. The link has a random 128-bit one-time path (anything else gets a 404) and stops after one download, after 5 minutes, or when the dialog closes. The button is greyed out in USB mode or when wireless CarPlay isn't connected. The log shows `Report download served bytes= ms=`, `Report download expired` or `Report download stopped`.

# MG4CPlay 0.2.9-mg4.87 (SWI165 fork), 2026-11-02

- **Wi-Fi Direct on Android 9: check it is on first.** mg4.86 car test: 12 tries over 5 restarts, all failed. The channel call never answered (`setChannels ... answered=false`) and every group request came back BUSY (`create rejected code=2`), while the group query still answered. That is how Android 9's Wi-Fi Direct service behaves while it is disabled. DiPlay now reads Android's Wi-Fi Direct state before starting, waits up to 3 s for it to come on, and otherwise stops at once with "Wi-Fi Direct is switched off on this car ... Choose Car hotspot", instead of 8 s of failing calls per try. The log shows `Wi-Fi P2P legacy state= waitedMs= carHotspot=`, and a rejection now names its reason and the state (`create rejected code=2 reason=busy state=`).
- **5 GHz on Automatic.** The MG4 reports no 5 GHz support (`fiveGhzSupported=false`) yet runs its own hotspot on channel 36, so mg4.86 skipped 36 and 149 and planned 2.4 GHz only. A car hotspot saved on 5 GHz now counts as 5 GHz support. The preflight line adds `carHotspotBand=` and `fiveGhzCapable=`.
- mg4.86 car test, car hotspot: sessions connect and run; audio loss bursts show `udpRcvbufErrors` (up to +180) with no Wi-Fi errors (`ap0RxErr`/`ap0RxDrop` +0), so loss was in the car's receive buffer, not the air.

# MG4CPlay 0.2.9-mg4.86 (SWI165 fork), 2026-11-01

- **Wi-Fi Direct on Android 9 (test).** Wi-Fi Direct was hidden on Android 9 because the upstream code needs Android 10 calls to set the group's name, passphrase and channel. MG4CPlay runs as the system user on the MG4, so a separate Android 9 path now uses the older `createGroup` (system-made `DIRECT-xx` name and passphrase, sent to the iPhone over Bluetooth as usual) and the hidden `setWifiP2pChannels` call to steer the channel. Choose **Wi-Fi Direct** in the wireless link settings, with the car's Wi-Fi switch on and the car hotspot off.
- New **Wi-Fi Direct band** choice on Android 9: **Automatic (5 GHz first)** tries channels 36 and 149, then 6, 1 and 11, then the system's own choice; **2.4 GHz only** skips 5 GHz. Each channel gets up to 7 s before the next is tried. The channel is read back from the driver and never assumed.
- On disconnect the group is removed, the persistent group Android 9 saves is deleted, and the channel restriction is cleared so the stock apps are unaffected.
- The log shows `Wi-Fi P2P legacy plan channels=`, `setChannels operating= ... code=`, `create accepted` or `create rejected code=`, and `Wi-Fi P2P ready mode=LEGACY band= channel= frequencyMHz=`.

# MG4CPlay 0.2.9-mg4.85 (SWI165 fork), 2026-11-01

- **Temporary: the diagnostic report carries the stock AllGo apps' code.** The cluster reads CarPlay song details only from the stock `com.allgo.remoteui.mediabrowserservice` media session (see [docs/MG4_SWI165_CLUSTER_MEDIA_NOTES.md](docs/MG4_SWI165_CLUSTER_MEDIA_NOTES.md)). That app is exported with no permission and has a `...RemoteUIMediaBrowserServiceInterface` action that looks like its feed, but its APK has no code: it was compiled ahead of time into `oat/<abi>/*.vdex` and `.odex` beside the APK. On MG4, the report now ends with a `Stock app code` section holding those files for `com.allgo.remoteui.mediabrowserservice` and `com.allgo.rui`, base64-encoded with size and SHA-256 (read-only, 6 MB per file, 12 MB in all). This replaces pulling them with ADB and will be removed once read.

# MG4CPlay 0.2.9-mg4.84 (SWI165 fork), 2026-11-01

- **Hide lost call packets.** mg4.83 car test: calls work over the car's phone path (`call track car source=53`, `mode set=2`, then `mode set=0` at hang-up), but the call had some static. The log shows no loss for 40 s, then 30-60% of call packets missing for the last 25 s (gaps up to 2 s, and the whole Wi-Fi link slowed at the same time). The call stream gives no control port, so nothing can be resent, and the platform decoder skipped the gaps. Wi-Fi calls now decode in software (Concentus): a gap of up to 10 frames (200 ms) is filled from the next packet's in-band FEC where the iPhone includes it, and otherwise with Opus packet-loss concealment. The software decoder warms up with the encoder at connect. The log shows `call decoder=software, hides lost packets` and, at hang-up, `call loss packets= fec= concealed= unfilledGaps=`.
- mg4.83 car test: navigation prompts arrive as stream type 101, `audioType=default`, and play on DiPlay's navigation channel with no loss. The iPhone sends `duckAudio` / `unduckAudio` around each prompt; DiPlay doesn't turn music down for them yet.

# MG4CPlay 0.2.9-mg4.83 (SWI165 fork), 2026-11-01

- **Call audio like the stock CarPlay app.** Read from the car's AllGo CarPlay APK (see [docs/MG4_SWI165_ALLGO_NOTES.md](docs/MG4_SWI165_ALLGO_NOTES.md)): it plays calls as `USAGE_VOICE_COMMUNICATION` tagged with the SAIC car source `key_car_source_type=53`, and puts the car in `MODE_IN_CALL` while the call plays. DiPlay's mg4.65 voice track had neither and was silent, so mg4.66 to mg4.82 played calls on the music stream. Wi-Fi calls now use the stock setup and set `MODE_NORMAL` again when the call track stops. Music is unchanged. The log shows `call track car source=53` and `mode set=2 now=2`. If calls are silent, mg4.82 is the fallback.

# MG4CPlay 0.2.9-mg4.82 (SWI165 fork), 2026-11-01

- **Calls over CarPlay only** is now on by default on MG4 (a saved choice still wins). The mg4.80 log's one call with it off arrived over Wi-Fi, but 0.1 s after it started the car's own Bluetooth phone took audio focus (`focus change=-1`), and the car was still in call mode (`mode=2`) at the next start-up. With hands-free released, the iPhone has only CarPlay to send calls to.

# MG4CPlay 0.2.9-mg4.81 (SWI165 fork), 2026-11-01

- **Calls over CarPlay only:** keep hands-free released for the whole session. mg4.80 released it at handoff (and checked at 2 and 5 s), but the iPhone reconnects it on its own later, and calls then went back to Bluetooth. DiPlay now watches the car's hands-free connection and releases it again each time it reconnects during CarPlay, logging `hands-free reconnected ... releasing again`.
- Microphone: warm up the software Opus encoder when CarPlay connects. mg4.80 showed the first half-second of each call at 23 ms per 20 ms frame (worst 173 ms) before settling at 5 ms, which added delay at the start of every call and Siri request.
- Fix the display list (mg4.79) never appearing: the diagnostic privacy filter drops lines containing `name=`.
- mg4.80 car test: music resend requests now reach the iPhone (the music stream's SETUP carries `controlPort`; call and Siri streams don't). Hands-free release works. Steering-wheel raw codes confirmed: 297 volume up, 298 volume down, 299 previous, 300 next, 3 home.

# MG4CPlay 0.2.9-mg4.80 (SWI165 fork), 2026-11-01

- New **MG4 vehicle > Directions on the dashboard (test)** (SWI165, off by default). Sends CarPlay's next turn, distance, street, remaining distance and time to the instrument cluster's navigation area. Read from the car's own APKs: the cluster takes navigation from `com.saicmotor.adapterservice`, whose exported `MapService` accepts the sat-nav's guidance (`guideStatusChange`, `guideInfosChange`, `roadInfoChange`, `remainingDistanceChange`, `remainingTimesChange`) and relays it to the cluster app and the cluster ECU. CarPlay maneuver types are mapped to the cluster's own turn icons. The stock CarPlay app does not do this on SWI165. Each turn change is logged (`Cluster nav:`).

# MG4CPlay 0.2.9-mg4.79 (SWI165 fork), 2026-11-01

- Log every Android display once per session (id, name, size, density, flags, whether it accepts presentations), to find out whether the SWI165 instrument cluster is an Android display. If it is, CarPlay's own instrument-cluster map could be shown there, as upstream does on other cars.

# MG4CPlay 0.2.9-mg4.78 (SWI165 fork), 2026-11-01

- Steering-wheel keys, from the car's SystemUI (`PhysicalKeysBroadcastReceiver`): SystemUI receives raw key codes (297 volume up, 298 volume down, 299 previous, 300 next, 301 mute, 291 phone, 286 and 17 the custom keys, 288 HVAC, 3 home) and reformats the wheel rocker to KEY_CODE 1 to 5 in the wheel's default mode (6 to 10 and 11 to 15 in its other modes). DiPlay now also logs every raw key (`Wheel raw key:`), so the voice button's code can be identified.
- With **Calls over CarPlay only** on, a short press of the steering-wheel phone key answers or ends the CarPlay call (CarPlay telephony hook switch).

# MG4CPlay 0.2.9-mg4.77 (SWI165 fork), 2026-11-01

- New **Display and performance > Colour range (test)**: from the video (default), limited (video range) or full (PC range). Whites still look washed out next to USB CarPlay with both HEVC and H.264, so the codec isn't the cause. The likeliest remaining cause is the colour range the car's video plane assumes: limited-range video shown as full range gives grey blacks and dim whites. The choice is passed to the decoder with BT.709 and SDR transfer, and logged on the decoder line (`colourRangeHint=`) next to the decoder's own output colour.

# MG4CPlay 0.2.9-mg4.76 (SWI165 fork), 2026-11-01

- **Efficient video (HEVC)** is back in Display and performance on MG4, still on by default. Whites still look slightly washed out next to USB CarPlay, and the stock AllGo app (read from its APK) decodes H.264 with a plain decoder format, while DiPlay uses HEVC. Turning the switch off sends H.264 like the stock app, to compare. The log's video output line records the colour standard, range and transfer for each.

# MG4CPlay 0.2.9-mg4.75 (SWI165 fork), 2026-11-01

- **Square corners** is now on by default on SWI165 (confirmed on the car in mg4.70) and no longer marked as a test. Other firmware keeps view areas. A saved choice still wins.
- Video stall watchdog: no keyframe requests while CarPlay is hidden behind another app. mg4.71 logged one every ~10 s in that state, each making the iPhone send a full frame nobody could see. A keyframe is still requested when CarPlay comes back.

# MG4CPlay 0.2.9-mg4.74 (SWI165 fork), 2026-11-01

- Ask the iPhone to resend lost audio packets. The mg4.71 counters showed every resend request was skipped because DiPlay didn't know the iPhone's control port; it now takes it from the audio stream's SETUP when given. The log records the request keys and the port.
- New **Audio routing > Microphone (test)** choice: Automatic (default: call processing for calls, voice recognition for Siri), call processing for calls and Siri, or the plain microphone. For comparing how well Siri and callers hear you; the microphone line in the log shows the source used.
- mg4.71 car test (14:01 to 14:16): music, calls and Siri audio arrived almost clean (call and Siri streams lost nothing; music lost a few short bursts). The car's UDP and hotspot counters stayed at zero, so the loss that remains is between the iPhone and the car.

# MG4CPlay 0.2.9-mg4.73 (SWI165 fork), 2026-11-01

- Microphone diagnostics: every 5 s while the microphone runs (calls and Siri), the log records frames sent, audio time against real time, Opus encode time (average and worst), the longest wait for the microphone and the bitrate. If encoding can't keep up on the head unit, the delay grows over a call, and this line shows it.
- Software Opus encoder effort lowered (complexity 5 to 3) so each 20 ms frame encodes well within real time. mg4.70 testing found the microphone laggy compared with USB CarPlay.

# MG4CPlay 0.2.9-mg4.72 (SWI165 fork), 2026-11-01

- New **Audio routing > Calls over CarPlay only** switch (off by default). With Wi-Fi audio, it also disconnects the car's hands-free (HFP) link to the iPhone after handoff, as factory wireless CarPlay does, so the iPhone can't send calls over Bluetooth. The car's own phone screen and call button don't work while CarPlay runs. DiPlay asks the car to reconnect hands-free when CarPlay closes. Each release and reconnect is logged.
- Fix the mg4.71 build: the About screen's update section referred to the settings screen's MG4 check.

# MG4CPlay 0.2.9-mg4.71 (SWI165 fork), 2026-11-01

- Diagnostics for audio loss: every 5 s while packets are missing, the log records resend requests sent to the iPhone, packets recovered, whether resends could be sent at all, and the car's own network counters (UDP receive errors and buffer overflows, and `ap0` hotspot drops and errors). This tells Wi-Fi loss in the air apart from loss inside the head unit. mg4.70 lost about 1 in 7 music packets and half the call packets before they reached DiPlay.
- Settings tidied for MG4. Hidden because the firmware profile sets them: efficient video (HEVC is now always on for MG4), audio focus (Wi-Fi audio takes it; Bluetooth Music must not), advanced audio channel mapping and the music audio channel (MG4 uses the music stream), and in-app updates (they offered upstream builds without this fork's changes). Navigation audio channel stays until Maps prompts are tested.
- Fix the music buffer labels. They read 300, 500 and 1000 ms but set 500, 750 and 1000 ms. They now read 500 ms, 750 ms (default) and 1000 ms.

# MG4CPlay 0.2.9-mg4.70 (SWI165 fork), 2026-11-01

- Test switch for the rounded black corners the iPhone draws on CarPlay (the stock CarPlay app shows square corners). **Display and performance > Square corners (test)** describes the screen without view areas, the way older factory receivers do. Off by default; the log's video renderer line records `viewAreas=true|false`.

# MG4CPlay 0.2.9-mg4.69 (SWI165 fork), 2026-11-01

- Fix: no CarPlay audio at all in mg4.67 and mg4.68. Those builds stopped offering Opus for the microphone on Android 9, and the iPhone then treated the car as screen-only: CarPlay was not offered as an audio output, so music and calls stayed on Bluetooth while DiPlay had released the car's Bluetooth music. DiPlay offers Opus again.
- Call microphone on Android 9: Android 9 has no Opus encoder, so DiPlay now encodes the microphone in software with Concentus, a pure-Java Opus encoder. The platform encoder is still used where one exists. The microphone log line shows which (`opus=software` or `opus=platform`).

# MG4CPlay 0.2.9-mg4.68 (SWI165 fork), 2026-11-01

- Calls: the call audio player stalled on every call in mg4.65 and mg4.66. Call audio arrived from the iPhone and the player was set up, but it never logged stats, focus or an error, even when the call ended, so it was stuck before playing anything. Calls and Siri now write to the car's audio output without waiting, so a car output that never starts can no longer hang the stream. Music is unchanged.
- The diagnostic log now records each step of every audio stream: decoder ready or failed, audio focus requested, kept or not requested, first sound decoded, playback started, the first write error, and a summary when the stream ends. If a stream has not started playing after 6 seconds, the log names the step it is stuck on.
- AVRCP on SWI165 has no disconnect command. The log now says so instead of reporting `NoSuchMethodException`; AVRCP still drops with the A2DP sink.

# MG4CPlay 0.2.9-mg4.67 (SWI165 fork), 2026-11-01

- Fix the call microphone on Android 9. DiPlay offered Opus for microphone input, so the iPhone chose it for calls, but Android 9 has no Opus encoder and the microphone never started (`Microphone telephony: failed`, codec OPUS, in mg4.66). Opus input is now offered only when the head unit has an Opus encoder; otherwise the iPhone sends plain PCM.
- Confirmed on the car in mg4.66: Wi-Fi music, and steering-wheel next and previous (wheel key codes 5 next, 4 previous, 3 mute, 1 volume up).

# MG4CPlay 0.2.9-mg4.66 (SWI165 fork), 2026-11-01

- Wi-Fi audio: steering-wheel next and previous now control CarPlay. On SWI165 the wheel keys arrive as a SystemUI broadcast handled by the car's MediaService, not as Android media keys, so DiPlay listens for that broadcast while CarPlay runs. Every wheel key is logged; mute and volume stay with the car.
- Wi-Fi audio is now the default on SWI165 (other firmware keeps Bluetooth music). The switch under Audio routing is no longer marked experimental and still turns it off.
- In Wi-Fi audio mode, disconnect the car’s Bluetooth music (A2DP and AVRCP) from the iPhone once CarPlay is up, as factory wireless CarPlay does when the phone asks. Hands-free stays connected and pairing is untouched. This replaces an unused upstream release that switched the whole Bluetooth radio off.
- Wi-Fi audio: fix silent phone calls. With audio over Wi-Fi the iPhone sends calls to CarPlay, and the car did not play call audio from DiPlay. On Android 9 call audio now uses the music stream (which reaches the speakers), and the microphone falls back to the plain mic if the car refuses the call-processing source. The log records the microphone source and call audio route.
- Fix the Bluetooth Music switch on SWI165. Read from the car's own MediaService: its Bluetooth interface has no `requestBtAudioFocus` (DiPlay was sending command 15, which does not exist), and `play` (2) is what switches the car to Bluetooth Music. DiPlay now sends only `play` and logs its result, plus the Bluetooth connection and play state.

# MG4CPlay 0.2.9-mg4.65 (SWI165 fork), 2026-11-01

- Bluetooth Music switch: connect to the car's media service when CarPlay starts instead of at the handoff, keep trying for up to 10 seconds, and record each outcome in the diagnostic report (bind refused, not connected, focus or play rejected). mg4.64 logs showed "never answered" after 3 seconds with no reason.
- If the SAIC media service cannot switch the car to Bluetooth Music, fall back to pressing play on the car's A2DP media browser, the method MG4Dash uses. The log says which path ran and whether that service exists on this firmware.
- Car audio source codes now follow MG4Control's on-car measurements and the SWI68 launcher (6 USB, 14 online, 50 CarPlay, 70 Android Auto), and the log adds the current player type.
- More diagnostics for audio testing: the car's audio source before and after the Bluetooth Music switch (and once in Wi-Fi mode), and the head unit's music and call volumes, mute state and audio mode at session start.
- Update Bouncy Castle 1.79 to 1.86 and JmDNS 3.6.3 to 3.6.5 (patch releases).
- Fix the overlay video renderer and Wi-Fi audio switches not appearing. They had been added to an old settings menu that DiPlay no longer opens. They are now in DiPlay's settings: **Display and performance > Overlay video renderer** and **Audio routing > CarPlay audio over Wi-Fi (experimental)**.

# MG4CPlay 0.2.9-mg4.64 (SWI165 fork), 2026-11-01

- Add an optional **CarPlay audio over Wi-Fi (experimental)** switch under Settings (shown from mg4.65). When on, the iPhone sends music over Wi-Fi and DiPlay plays it, DiPlay takes audio focus for music, and the car is no longer switched to Bluetooth Music. Applies when CarPlay reconnects.
- Off by default on every firmware: the car’s Bluetooth Music (hybrid) path is unchanged.
- The log now records the audio mode, firmware, profile and focus setting once per session.
- Not yet tested on the car. Claiming the car’s CarPlay audio source is still to come if the sound does not reach the speakers.

# MG4CPlay 0.2.9-mg4.63 (SWI165 fork), 2026-11-01

- Fix the "connect Bluetooth for audio" prompt appearing on every connect. The check asked the wrong Bluetooth profile (A2DP source instead of the car's A2DP sink), always found nothing after a 3-second wait, and opened Bluetooth settings over CarPlay. The car now switches to Bluetooth Music when the phone is connected, and only prompts when it is known not to be.

# MG4CPlay 0.2.9-mg4.62 (SWI165 fork), 2026-11-01

- Detect the MG4 firmware generation and apply SWI69 or SWI165 settings; unknown firmware keeps the previous behaviour.
- SWI165: use the `com.saicmotor.hmi.launcher` stock launcher; the CarPlay-card shortcut stays off until that card is measured.
- SWI165: draw CarPlay on the hardware video overlay (SurfaceView), like the stock AllGo CarPlay app, to fix the washed-out picture.
- Add **Settings > Window > Overlay video renderer** to choose the video path on any firmware.
- Build script passes the detected Android SDK to Gradle and writes the signed APK to `dist/`.
- README and docs rewritten for this fork, with Mac build and USB-stick install steps.

# DiPlay 0.2.8 — 2026-09-30

- Keep iPhone location reporting active across the wireless Bluetooth-to-Wi-Fi CarPlay handoff; limit location updates to one per second on wireless and USB.
- Add optional ADB wheel-speed and gear reporting for iPhone dead reckoning when GPS is unavailable. Tunnel use has not yet been verified.
- Add optional iOS 27 video playback on the car screen while parked, with iPhone, touchscreen and steering-wheel controls; close playback when leaving P.
- Explain unsupported DRM-protected video such as Apple TV+, which requires a licensed FairPlay receiver.
- Improve playback error reporting and preserve CarPlay when the head unit cannot play a video.

# DiPlay 0.2.7 — 2026-09-29

- App interface in English, Simplified Chinese, Arabic, Russian and Spanish; synchronized Android app-language settings.
- Steering-wheel media controls and long-press Siri on supported BYD firmware while CarPlay is on screen.
- Dashboard display choices: map, turn card, or both; corrected dashboard keyframe recovery.
- Optional ADB feature on supported DiLink 5.0: pause the dashboard map stream when its display mode hides the map.
- Optional ADB battery reporting for Apple Maps, with warning threshold, charging-connector selection and a checked reconnect action.
- Audio playback reliability fixes and clearer dashboard settings.
- Clarify the BYD-only support scope on the README and all five website editions.

# 0.2.0 — BYD navigation and connection improvements

- Standalone windshield HUD arrows, distance and street names on the verified DiLink5.1 firmware; no ADB, root or computer helper.
- Retain contributor cluster/SOME-IP navigation, route parsing, BYD CarPlay icon and display-size presets.
- Fix Car hotspot startup by using scoped IPv6 when available and binding discovery/probing to the AP interface. Physically confirmed on the development car.
- Drain asynchronously decoded audio during packet gaps and rebuild the music buffer after starvation. Wi-Fi Direct is much better in the user retest; occasional audio cutouts remain for a later version.
- Preserve bounded music-buffer choices, USB read improvements and decoder recovery; fix USB request/close races and keep vendor output outside phone callbacks.
- Save audio/video/receive timing and discovery diagnostics without road names or protocol payloads.
- HUD cleanup on normal end/disconnect/off/stale input; interrupted sessions recover on the next app launch. Force-stop may leave guidance visible until reopening.
- Thanks to @romanchukg-cloud and @georgiyrr for PR #3 and vehicle testing.

# 0.1.0 release restored — 2026-09-25

- Rebuilt and signed the APK locally with explicitly supplied runtime authentication assets.
- Restored release downloads; no app behavior or version-code change from 0.1.0.
- Accessory identity remains in the APK only. No credential files enter Git or the source archive.
- Retained generated test identities and public-source credential checks.
- Source/CI builds omit runtime identity assets by default; local packaging requires an explicit external directory.

# Source reset — 2026-09-25

- Withdrew the 0.1.0 APK and removed its release tag.
- Reset the public branch after preserving restricted local incident records.
- Removed static synthetic test private keys; generate test identities at runtime.
- Removed automatic private-asset packaging and disabled the old release build script.
- Added a build guard rejecting credential asset files.
- Replaced the download site with a five-language suspension notice.

The APK was subsequently rebuilt and restored as described above. Existing copies cannot be recalled by a Git history reset.
