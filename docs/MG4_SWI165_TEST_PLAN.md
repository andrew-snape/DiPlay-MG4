# SWI165 release test plan: calls, music, Bluetooth and Wi-Fi

For checking a build on the car before it's called a release. Written for mg4.84.

## Before you start

| Item | Setting |
|---|---|
| Build | The version shown on DiPlay's About page matches the one you built |
| CarPlay audio over Wi-Fi | On |
| Calls over CarPlay only | On (turn off only for section E) |
| Microphone (test) | Automatic, unless the step says otherwise |
| iPhone | Bluetooth on, paired to the car, Low Power Mode off, on the mount |
| Car | Fully off for a few minutes first, so each run starts from a cold start |

Note the time at each step, so it can be matched to the log. Save one diagnostic report at the
end, wait a few seconds, then copy it off.

## A. Start-up

| # | Step | Pass | Log lines to check |
|---|---|---|---|
| A1 | Start the car, open DiPlay, wait for CarPlay | Picture within about 10 s | `AirPlay session active`, `first frame rendered` |
| A2 | Check what's connected over Bluetooth on the iPhone | Car shows as CarPlay only, not as a Bluetooth audio or phone device | `A2DP sink release ... result=true`, `Hands-free release ... result=true` |
| A3 | Wait 60 s | Still nothing on Bluetooth audio or phone | Any `hands-free reconnected ... releasing again` lines (fine if present: the watcher worked) |
| A4 | Parked, save the hotspot details, select Car hotspot, switch the hotspot off and launch the app. Repeat with Connect while the hotspot is off. | Hotspot starts and CarPlay connects without a second tap. If refused, retry and car settings are available. Repeat in Wi-Fi Direct and check the car hotspot stays off. | `Car hotspot enabled=true` during connection. If blocked, check `Car hotspot: enabled=` in the report. |

## B. Music

| # | Step | Pass | Log lines |
|---|---|---|---|
| B1 | Play music for 2 minutes | No stutter, no loud clipping | `audio stats ... underruns=0`, `Audio loss ... resendRequests` (resends being sent is good) |
| B2 | Wheel next, previous | Track changes once per press | `Wheel key: code=5/4 ... -> CarPlay` |
| B3 | Wheel volume up and down, then mute | Volume changes; mute silences | Raw codes 297, 298, 301 |
| B4 | Pause on the iPhone, wait 30 s, play | Resumes within 2 s | New `Audio: playback started` |
| B5 | Car's own radio button, then back to CarPlay | Radio stops; CarPlay music comes back | `car source:` lines |

## C. Calls (CarPlay)

| # | Step | Pass | Log lines |
|---|---|---|---|
| C1 | Outgoing call from CarPlay, 30 s, count out loud | Both sides hear each other; no echo; delay under about a second | `audioType=telephony`, `Microphone telephony: started ... opus=software`, `Microphone telephony stats ... encodeAvgUs` under 10000 |
| C2 | Same call: does the iPhone show the car as CarPlay, not Bluetooth? | CarPlay | No `mode=2` in `Audio environment` |
| C3 | Incoming call while music plays | Rings through the car speakers; music pauses | Look for an `alert` or `telephony` stream and whether it played (see risk R1) |
| C4 | Answer with the steering-wheel phone key | Answers | `Wheel raw key: code=291 ... -> CarPlay call` |
| C5 | End with the phone key | Hangs up | Same |
| C6 | Music after the call | Resumes on its own | `audioType=media` restarts |
| C7 | Call with music paused, then start music mid-call | Call keeps priority; music stays quiet | Focus lines |
| C8 | mg4.93, Wi-Fi, fan on medium, windows up: call someone and talk normally for 30 s, then ask whether you sound clear, echoey or noisy. Repeat with Microphone (test) on each option, noting the time of each call | Calls work on every option; note which one the other person hears best | `Microphone telephony: started source=...` (`refused, MIC` means the car's call processing wasn't used), `Microphone telephony stats ... peakDb= rmsDb= clipped=`: speech around -20 to -6 dB with clipped=0 |

## D. Siri and Maps

| # | Step | Pass | Log lines |
|---|---|---|---|
| D1 | Voice button on the wheel: hold it, then a short press (mg4.93) | Holding opens Siri while still held; letting go does nothing more. A short press opens Siri on release. Note whether the car's own voice assistant also starts | `Wheel raw key: code=287 down=true long=true -> Siri sent=true`; for a short press, `down=false long=false -> Siri sent=true` |
| D2 | "What's the weather in Geelong", three times per Microphone (test) option | Siri hears it correctly | `Microphone speechrecognition: started source=...` |
| D2a | n/a since mg4.96 (USB removed). Was USB CarPlay: record a Voice Memo and dictate a message (upstream #1148) | Both record your voice, not silence | `Microphone speechrecognition: started ... codec=LPCM rate=48000 ... frameMs=10` (or another rate with its frameMs) |
| D2b | mg4.93: hold the voice button, speak a normal sentence at normal volume, once per Microphone (test) option | Siri understands; note which option works best | `Microphone speechrecognition stats ... peakDb= rmsDb= clipped=`: speech should peak around -20 to -6 dB with clipped=0 |
| D2c | mg4.97: Microphone (test) on Automatic. Hold the voice button and say "What's the time?", then "Play Triple J", then call a contact | Siri understands and acts each time | `airplay audio format type=100 audioType=speechrecognition ... rtpClock=24000`, `Microphone speechrecognition: started ... tsStep=480` |
| D2d | mg4.98: **Record microphone** on. Call your own voicemail (or a second phone), leave a 10 second message, then listen to it | Your voice is clear in the message | `Microphone telephony: started ... rtpClock= tsStep=` (expect rtpClock=16000 tsStep=320), `Microphone telephony recording saved file=` |
| D2e | mg4.98: **Record microphone** on, **Siri microphone as PCM** off. Parked, music off. Hold the voice button and dictate "Text Andrew: I will be home at half past five and I am bringing dinner". Note what Siri wrote, then cancel | Siri writes the sentence correctly | `Microphone test: siriFormat=Opus recording=on`, `Microphone speechrecognition stats ... floorDb=`, `recording saved` |
| D2f | mg4.98: turn **Siri microphone as PCM** on, tap **Reconnect now**, and repeat D2e. Check music and Siri's voice still play; if CarPlay has no sound, turn it off again | Siri writes the sentence correctly | `Microphone test: siriFormat=PCM`, `Microphone speechrecognition: started ... codec=LPCM` |
| D2g | mg4.98: with the better format, repeat D2e once per **Microphone (test)** option, then once with music playing | Note which option is best | `Microphone speechrecognition: started source=...` |
| D2h | mg4.98: **Download to iPhone**. Open the zip in Files and play a `mic-...-speechrecognition.wav` and a `mic-...-telephony.wav` | Your voice is clear in both, with no gaps, echo or music | Report line `Microphone test: ... recordings=` lists the files |
| D2j | Software echo suppression (new, after 0.3.3): ring a second phone, have the other person say a few sentences while you stay quiet, then talk over each other, then say a sentence yourself while they are quiet. Repeat once with **Echo suppression on calls** off | The other person does not hear themselves when you are quiet. Your voice is complete when you talk over them or after they stop, with no words clipped at the start. With the switch off the echo returns | `Microphone telephony: started source=MIC ... swEcho=on`; stats lines `echo=on lag=` (a value such as 150ms to 500ms once they speak, not `none`) `corr=` above 0.4, `suppressed=` between 20% and 80% |
| D2k | Call path diagnostics (after 0.3.3): make one call with **Calls over CarPlay only** on, then one with it off, each about 30 s. Download the report | The report says which of the two it was and whether any call audio went through the car's Bluetooth hands-free | `Microphone test: ... callsOverCarPlayOnly=`; `car Bluetooth: hands-free kept connected` (off) or `Hands-free release` lines (on); `hands-free call audio (SCO) state=connected` only if the car's phone took the call; `Audio: mode set=2 ... scoOn=`; `Microphone telephony: echo delay found lag=` |
| D2i | Echo cancellation on calls: ring a second phone and have the other person say a few sentences while you talk | The other person does not hear themselves | `Microphone telephony: started source=MIC ... aec=on` (default since the stock-library finding; `unavailable` or `failed` means no canceller). Repeat once with Microphone (test) on Call processing, and once more with the echo canceller result noted, to compare echo and silence |
| D2l | Parked, use wireless CarPlay on iOS 27.3 and leave Record microphone off. Before using Siri, record two short voice notes and play them back. Try Gemini voice input, ChatGPT dictation, ChatGPT live voice, then Siri. | Each captures the sentence. The mic stops after each request. Maps prompts alone leave it off. | Check `airplay audio format` for `audioType` and `micPort`, then `Microphone` for the start and frame count. A recording without playback may log `started without playback`. |
| D3 | Start an Apple Maps route; wait for a spoken prompt | Prompt is heard; music lowers, then comes back | `audioType=default` or `alert` stream, and whether it played (see risk R1) |
| D4 | Dashboard (Directions on the dashboard on). Drive a route with a few turns | Next turn, distance, street on the cluster. The distance steps (600, 500, 400 ...) with CarPlay's screen and does not count down by odd numbers (537, 512) | `Cluster nav: guidance started`, `Cluster nav: apple=...`, `Cluster nav: distance raw=... phoneText=... units=... shown=...m via phone` |
| D5 | Report location to iPhone (now on by default on MG4). Accept the location prompt once, then drive with Apple Maps open | Maps follows the car; through a tunnel or car park it keeps moving | `wheel speed started`, `first wheel speed`, `gear raw=` lines |
| D5a | mg4.91: same drive as D5 | Maps still follows the car and tunnels | `start-location-information components=[...] intervals={...}`, then `tx=0xfffb` |
| D6 | Select P, R, N and D in turn while parked | Done 2026-11-03: 1 P, 2 R, 3 N, 4 D. mg4.93 sends R and N as such | `MG4 gear raw=2 sent=REVERSE` etc. |
| D7 | Plug in to charge with CarPlay running, then unplug | Apple Maps shows charging while charging, not once it stops | `chargeStatus=` and `charging=` on the MG4 battery line |
| D8 | Switch the headlights on and off (or drive into dusk with auto headlights) | CarPlay turns dark with the headlights and light again without them | `Day/night probe: SYSTEM.screen_day_night_mode=1`, `Dark mode on (car)`, `AirPlay dark mode=dark eventChannelReady=true` |
| D10 | Settings > Car > MG4 vehicle > **Car data** with CarPlay running (no vendor library) | Firmware SWI165; hub connected; properties ready; charge, range, gear and speed match the car and cluster; each value shows where it came from | `MG4 car: hub=connected properties=ready`, `MG4 car: first reading soc=…`, `MG4 gear raw=` |
| D9 | Turn on **MG4 vehicle > Video while parked**, park in P, play a video in a supported iPhone app via CarPlay; then select D | Video plays on the car screen in P; the player closes on leaving P | `video in car allowed=true sent=true` in P, then `allowed=false` on leaving P. Player details only go to logcat, so note what you see |

## E. Bluetooth fall-backs and recovery

| # | Step | Pass | Log lines |
|---|---|---|---|
| E1 | Close DiPlay (home, or swipe away) during music | Car's Bluetooth phone reconnects within about 30 s | `hands-free reconnect requested` |
| E2 | Close DiPlay, then make a call | Call goes over Bluetooth hands-free | n/a |
| E3 | Turn the car off and on again, open DiPlay | CarPlay returns; A1 to A3 pass again | |
| E4 | Calls over CarPlay only off, make a call | Note where it goes (CarPlay or Bluetooth) | `mode=` and stream lines |
| E5 | CarPlay audio over Wi-Fi off (Bluetooth Music mode), play music | Plays over the car's Bluetooth Music | `car source: ... switched`, `source=5 (bluetooth)` |
| E6 | mg4.96: Settings > Connection > iPhone > **Pair another**, with the iPhone's Settings > Bluetooth open | The iPhone appears within 20 s; tapping it shows a code in MG4CPlay and on the iPhone; **Pair** saves it and CarPlay connects without leaving the app. If it falls back to Android settings, note which step | `Pairing: discovery started=`, `found phones=`, `bond requested=`, `pairing request variant=2 handled=true`, `bond result=bonded` (Settings changes section) |

## F. Wi-Fi stress

| # | Step | Pass | Log lines |
|---|---|---|---|
| F1 | Put the iPhone in a pocket or bag for 2 minutes of music | Short skips at most | `Audio loss`: `ap0RxDrop` and `udpRcvbufErrors` stay `+0` (loss in the air, not in the car) |
| F2 | Turn the iPhone's Wi-Fi off for 10 s, then on | CarPlay reconnects by itself within about 30 s | `transport error`, `Reconnecting`, new `AirPlay session active` |
| F3 | During a call, walk 10 m from the car and back | Call carries on over the iPhone, or recovers | Note what happened |
| F4 | Car's own hotspot or Wi-Fi setting changed | n/a: note only | `wireless hotspot backend` line |
| F5 | mg4.87: switch to **Wi-Fi Direct** (car hotspot off, car Wi-Fi on), band **Automatic**, then connect | CarPlay starts; note the band. If it stops with "Wi-Fi Direct is switched off", note it and go back to Car hotspot | `Wi-Fi P2P legacy state=`, `fiveGhzCapable=`, `Wi-Fi P2P legacy plan`, `setChannels`, `Wi-Fi P2P ready mode=LEGACY band=` |
| F6 | If F5 fails or is on 5 GHz and stutters, set band **2.4 GHz only** and repeat | CarPlay starts on 2.4 GHz | `band=2.4 GHz` |
| F7 | Repeat B (music) and C (calls) on Wi-Fi Direct and compare with the car hotspot | Fewer skips and less call static than the hotspot | `Audio loss` lines and `call loss packets=` at hang-up, for both modes |
| F8 | mg4.86 log: with the car hotspot, video and music froze for 1 to 5 s about every 160 s (Android 9's longest gap between Wi-Fi scans while not joined to a network). Car hotspot on, **car Wi-Fi off**, play music with the map showing for at least 10 minutes | No freezes every 160 s | `Receive: video ... interArrivalMaxMs=` stays under 1000 and `audio stats ... underruns=0`; no `Audio loss` bursts with `udpRcvbufErrors=+` about 160 s apart |
| F9 | Repeat F8 with the car Wi-Fi **on** (not joined to a network), for comparison | Note whether the 160 s freezes return | Same lines as F8; note the times of each freeze |
| F10 | mg4.92: 10 minutes or more of music with the map showing, car hotspot, **Wi-Fi high performance** on | Note whether the hiccups line up with scans | `Wi-Fi scan done ... sinceLast=` times against `Audio loss` lines with `udpRcvbufErrors=+` and `interArrivalMaxMs=` over 1000. mg4.91 (2026-11-03): the lock did not stop the ~160 s hiccups |
| F11 | HEVC on, **Colour range (test)** set to **Limited**; compare with H.264 | HEVC no longer washed out | `Video: decoder=...HEVC ... colourRangeHint=limited` and the `output format ... color=` line (H.264 logs `86/1/2`, HEVC `1/1/2` with the default). mg4.92 (2026-11-03): still washed out with Limited |
| F12 | mg4.96: drive 15 minutes with an Apple Maps route and music; note the time of each freeze. Optionally set **Music buffer** to 2000 ms | Each freeze has a `stall=[...]` on a `Receive:` line | Whether `ap0RxPackets` stops while `ap0TxPackets` keeps rising, the `wireless=` signal, `load=` and `gcBlocking=` |

## G. Getting the report

| # | Step | Pass | Log lines |
|---|---|---|---|
| G1 | mg4.88: with wireless CarPlay connected, open MG4CPlay > Settings > Diagnostics, tap **Download to iPhone**, scan the QR code with the iPhone camera and open the link | Safari downloads `MG4CPlay-<time>.txt`; the dialog says it was sent; the file opens in Files and can be AirDropped to the Mac | `Report download served bytes= ms=` |
| G2 | Open the same link again, or wait 5 minutes without scanning | The link no longer loads; after 5 minutes the dialog says the link expired | `Report download expired` |
| G3 | Disconnect CarPlay and open Diagnostics | **Download to iPhone** is greyed out with a short explanation | n/a |

## H. Settings screen

Not yet tried in the car. It applies from the first build with the two-pane Settings screen.

| # | Step | Pass | Log lines |
|---|---|---|---|
| H1 | Install over the last build, open MG4CPlay > Settings | Connection type, iPhone, hotspot details, display, sound and location choices all keep their values | n/a |
| H2 | From Home, open each category (Connection, Display, Sound, Car, Experimental, General, Help, About) | Each is reachable in two taps; nothing is clipped at 1920x720 and the list scrolls | n/a |
| H3 | Connected, change **Frame rate** (a Reconnect row) | A **Reconnect** tag shows on the row and the bar appears. **Reconnect now** reconnects, the bar goes, and the new rate is in use | report lines like `FRAME_RATE = 30` and `Reconnect now after FRAME_RATE` |
| H4 | Connected, change **Dark mode at sunset**, **Car battery on iPhone** or **Video while parked** | Takes effect with no reconnect and no bar | Settings changes list |
| H7 | With **Full screen** on, open MG4CPlay > Settings. Then turn **Full screen** off and reopen Settings | On: the car's white side bar (home, navigation, music, phone, car) is hidden and settings use the full width; swiping from the screen edge shows it briefly. Off: the side bar is shown | n/a |
| H5 | Read Settings in daylight and at night | Text and rows are readable in both | n/a |
| H6 | Save the report | The **Settings changes (newest last)** section lists the changes from H3 and H4 | `--- Settings changes (newest last) ---` |

## I. Stock app ports

Not yet tried in the car. Each step is MG4 only and, unless noted, behind a setting that is off by default (Settings > Sound). Turn one on at a time, reconnect, and note the time.

| # | Step | Pass | Log lines |
|---|---|---|---|
| I1 | Save a report and open Download to iPhone, then open the zip | The report has a `Stock native libraries` section listing each `libjni_carplay*.so` or `libcarplay*.so` with its size (or says none found). The zip has them under `native-libs/`. Save report writes them as `BEGIN-FILE` blocks | `found /system/lib64/libjni_carplay.so size=` |
| I2 | **Show calls to the car** on. Call out from CarPlay, then take an incoming call | Report shows the account registered and each call added; the car's call screen may show the call. Answer and hang up from the car's call screen if it appears. Note any change in call audio | `Telecom: CarPlayPhone account registered`, `Telecom: call INCOMING`, `addNewIncomingCall sent`, `addNewUnknownCall sent`, `Telecom: service create connection ... found=true`, `Telecom: session stopped` |
| I3 | Same on, end CarPlay (close DiPlay) during a call | The Telecom call ends | `Telecom: session stopped; disconnected 1 call(s)` |
| I4 | **Car phone mode for calls** on. Make a call, talk, hang up | Call is audible both ways; note any change in volume, echo or routing against C1 | `Audio: car phone mode on (call track started) result=`, then `off (call track stopped) result=`. `failed` means the hidden call was refused |
| I5 | **Microphone (test)** set to **Stock**. Call someone, then use Siri | Same sources as Automatic; compare with the other options in C8, and check Siri still works | `Microphone telephony: started source=MIC`, `Microphone speechrecognition: started source=VOICE_RECOGNITION` |
| I6 | **Tag music as CarPlay** on, reconnect, play music | Music is audible; the cluster may switch to its CarPlay music page. If music is silent, note it and turn the setting off | `Audio: music track car source=50`, `car source:` lines, `Audio: ready audioType=media ... route=usage` |
| I7 | With the car connected to the iPhone over Bluetooth hands-free, make a native hands-free call (Calls over CarPlay only off) while CarPlay music plays | CarPlay audio steps aside during the call and returns after | `Vendor call status: state=4 type=0`, `Audio: native call started; CarPlay focus released`, `... restored` |
| I8 | Make a CarPlay call where the car's call focus is busy (for example with the car's own phone ringing) | Note whether the focus retry fires | `Audio: focus requested channel=PHONE ... granted=0`, then `Audio: phone focus retry after 200ms granted=` |
| I9 | Turn the screen off and on from the car (display off or standby), with CarPlay running | CarPlay picture returns at once; session stays up | `Display report: state=` with `display off` or `on`; `key frame requested`. Note which `state=` value matched the screen |
| I10 | Hold the voice button, ask Siri a long question, press the wheel mute key while Siri speaks, then press it again | First press silences Siri's voice (music unaffected); the next press, or volume up, restores it. With Siri idle, mute does nothing extra | `Wheel raw key: code=301 ... Siri audio muted`, `Siri: audio muted streams=`, `... restored` |
| I11 | Settings > Display > **Screen size reported to iPhone** set to **Stock (244 x 80 mm)**, reconnect. Compare icon and text size against Automatic | CarPlay still fills the screen at the same picture size; icons and text may draw at a different size. Note which looks better, and whether anything is cut off | `Screen size reported to iPhone: stock physical=244x80mm pixels=`, and `automatic physical=` with the setting back on Automatic |
| I12 | **Narrow-band calls (test)** on, reconnect. Call out from CarPlay, talk, hang up. Then ask Siri a question and play music | Call is audible both ways, probably thinner than C1 (8 kHz). Siri and music sound as before. If the call is silent or CarPlay drops, turn it off and note it | `Call audio formats offered: narrow-band=on out=0x4 in=0x4`, and the call stream's rate (8000) in the audio ready line. Off shows `narrow-band=off` |
| I13 | Start MG4CPlay with the car's MFi setting off, connect as usual, then save a report | The report header has a `Car MFi chip:` line, and the log has `Car MFi chip:` probe lines. Nothing else changes | `Car MFi chip: probe result working id=0x200 mfi=2 certBytes= signatureBytes=128` (or the exact failure, for example `EACCES`, `ENOENT`, `ECONNREFUSED`, `SocketTimeoutException`), `selinux context=`, `enforce=`, device id, cert size, signature size, and timings. Send the report back whatever it says |
| I14 | Only if I13 says `working`: turn **Use car's MFi chip (test)** on (Settings > Car > Authentication), reconnect over Wi-Fi as usual. Check CarPlay connects, then try Siri and a call. Turn it off if it fails | CarPlay connects as before. If the chip can't be used the connection still works on the bundled identity | `Car MFi chip: in use for this session`, then `Car MFi chip: signature count=1 digestBytes=20 signatureBytes=128` for the AirPlay auth, and `iap2 mfi tx=0xaa03 signature bytes=` for iAP2. A fallback shows `Car MFi chip: not used, ...; using the bundled identity` or `...; the next connection uses the bundled identity` |
| I15 | CarPlay disconnected, car volume at normal listening level, cabin quiet: Settings > Sound > **Test call echo**. Wait about 20 s for the result | Both paths report a level; the car path is clearly lower (SWI68: −27.5 dB against −14.3 dB). `path=car failed:` gives the reason the car path wouldn't run here | `Call echo test: started ... carPath=ok`, then one result line per path (also in the report's Settings changes). Download to iPhone before reconnecting to get the WAVs: starting CarPlay deletes them unless Record microphone is on |
| I16 | **Car echo canceller for calls (test)** on, reconnect. Ring a second phone: the other person talks while you stay quiet, then you both talk, then you talk alone. Hang up, then play music and ask Siri | No echo for the other person; both sides clear; no static or silence partway through; music and Siri normal after | `Microphone test: ... carEchoCanceller=ok`; `Audio: ready audioType=telephony route=car phone output (direct, VOICE_CALL, 24000 Hz, device 0x400)`; `Microphone telephony: started source=car phone input (MIC, flag 0x200, 24000 Hz) ... swEcho=off`; `Audio: car phone output closed`. Bad signs: `car call path stalled`, `car input gave no audio`, `native library not loaded` |
| I17 | Microphone (test) on Automatic, **Car microphone processing for Siri (test)** on, reconnect. Fan on medium: ask Siri three things (a message, a place, a song). Repeat one with the switch off | Siri understands at least as well as with it off, with no gaps or cut-off endings | `Microphone test: ... siriCarMic=ok`; `Microphone speechrecognition: started source=car Siri input (VOICE_RECOGNITION, flag 0x100, 24000 Hz)`. Bad signs: `car input gave no audio; switched`, `car Siri input not used (rate=...)` (note the rate) |
| I18 | **Calls get their own audio focus (test)** on, reconnect. Play music, then make a call, talk 20 s, hang up | Music stops for the call and comes back after; the call is clear; the car's screen and volume treat it as a call | `Microphone test: ... callOwnFocus=on`; during the call `Audio: focus requested channel=CALL gain=2 granted=1 tracks=MEDIA,CALL callOwnFocus=on`; after it `Audio: focus requested channel=MEDIA gain=1`. `granted=0` then `phone focus retry` means the car refused it |

## J. Experimental dashboard and wheel features

The map, song, album art, lane guidance and joystick were ported from kennyvv/DiPlay-MG4-Plus. In Plus's car test (2026-11-08, SWI68) the map, song, album art and joystick worked; lane guidance was not tried. MG4Play-derived tests are also listed here. None of these tests has been tried in this SWI165 car. The Plus options are off by default in Settings > Experimental; MG4Play tests are off by default in their settings categories. Turn one on at a time, reconnect where noted, and record the time.

| # | Step | Pass | Log lines |
|---|---|---|---|
| J1 | **Map on the dashboard** set to **Map**, reconnect. Start navigation in Apple Maps. Press the cluster's page button to the Navigation page, then to Music and back | The square in the middle of the cluster shows Apple Maps with the next turn on the Navigation page. On the Music page it goes away and the car's own card shows. Note whether the square lines up with the car's own, and whether the car's navigation card is covered | `Cluster map: requesting 400x400 url=maps:/car/instrumentcluster`, `Cluster map: window on display 1 ...`, `Cluster map: surface ready overlay 400x400`, `Cluster map: stream active=true`, `Cluster map: cluster page=1 shown`, then `cluster page=2 hidden` |
| J2 | With J1 working, try **Next turn** and each **Map element size** (Large, Medium, Small), reconnecting each time | Next turn shows only the turn card. Larger sizes draw the elements smaller. Note which size reads best. If the display is missing the log says so and nothing breaks | `Cluster map: no display 1; the cluster square is not available` or `window refused` if it can't |
| J3 | **Song on the dashboard** on, reconnect, play music from the iPhone, change tracks, pause. Press the cluster to its Music page | The card shows title, artist and album, and a paused mark while paused. It shows only on the Music page. With no song, the car's own card shows | `Cluster song: window on display 1 ..., Cluster song: new song`, `cluster page=2 shown` |
| J4 | With J3 working, turn **Album art on the song card** on, reconnect, change tracks | The cover appears beside the text for the current song and not for the previous one. CarPlay's own behaviour, music and calls stay as before. If CarPlay misbehaves, turn it off and note it | `iap2 artwork transfer id=0x.. bytes=`, `Cluster song: cover id= WxH` |
| J5 | Turn on **Directions on the dashboard** (Settings > Car) and set **Lane guidance on the dashboard** to **Car icons**, reconnect. Navigate on a road with several lanes, with lane guidance showing in CarPlay | The cluster's navigation card shows lane arrows that match CarPlay. If the cluster has no icon for a lane shape it shows a plain arrow | `Cluster nav: lanes "..." from [...] sent=true`, `iap2` lines showing 0x5204 received |
| J6 | Set lanes to **Drawn by MG4CPlay**, reconnect, repeat J5 | A strip of lane arrows is drawn on the navigation card, at the angles the iPhone sends. The car's own lane icons are blank. It clears when guidance ends | `Cluster lanes: window on display 1 ...`, `Cluster nav: lanes "" ...` when cleared |
| J6a | Lane guidance **Off**, reconnect, navigate | Directions behave exactly as before (no lane arrows, no change to CarPlay) | no `Cluster nav: lanes` or `Cluster lanes:` lines |
| J7 | **Steering-wheel joystick for CarPlay** on (no reconnect). With CarPlay on screen, hold the joystick centre for half a second. Move it up and down, left and right, then press the centre. Hold the centre again | A toast says CarPlay control on. Up and down step CarPlay's highlight, left and right nudge, the centre selects, and music does not skip or change volume. Holding again says off and the joystick returns to volume and tracks. Out of CarPlay mode a short centre press still mutes, after about half a second | `Wheel: CarPlay control on`, `Wheel: CarPlay control off`, `Wheel key: code=299 ... (joystick active)`, `Wheel raw key: code=` lines. `Wheel: service connected` may be missing: it logs only once a CarPlay session is attached |
| J8 | Hybrid Bluetooth audio (CarPlay audio over Wi-Fi off), pair the phone, start CarPlay so iOS drops A2DP while hands-free stays up | The Bluetooth settings screen does not open over CarPlay | `car source: no A2DP device connected, hands-free is; leaving source alone` |

## K. Ideas from MG4Play

Not yet tried in the car. K1 and K2 are always on. The rest are SWI165 tests, off by default: turn one on at a time, reconnect, and note the time. Do K5 and K6 parked.

| # | Step | Pass | Log lines |
|---|---|---|---|
| K1 | Make a 2 minute CarPlay call. Count to 50 out loud while the other person checks for gaps. Then ask Siri a long question | No missing or chopped words; Siri hears the whole question | the `Microphone` stats lines: `capturedMs=` keeps up with the call length, `dropped=0`, `queueMax=` small |
| K2 | Only if a call or Siri was silent before: repeat it | You are heard, and the car's own phone still works afterwards | `Microphone: the car had it muted; opened for CarPlay muted=false`, then `Microphone: car mute put back`. No line means it wasn't muted |
| K3 | **Ask for sound as the car's CarPlay (test)** on, reconnect. Play music, use Siri, make a call, then switch to radio and back | All sound plays and radio still takes over. Note anything new on the dashboard or home screen. If sound goes missing, turn it off | `SWI165 tests: ... soundAsCarPlay=on`, `Audio: focus requested ... granted=1` |
| K4 | **Song on the dashboard (test)** on, reconnect, play music with the dashboard on its media page. Repeat with **Tag music as CarPlay (test)** on too. Skip, pause, then end CarPlay | Title, artist, art and progress show and follow changes; wheel next and previous still skip; the song clears at the end. Note which switches it needed | `Cluster media:` lines, and `Song on the dashboard:` near the top of the report |
| K5 | Parked: **Apple Maps on the dashboard (test)** on, reconnect. Go through each dashboard page, start a route, then select reverse | A small map shows only on the navigation page, covers nothing important, and goes away in reverse and when CarPlay ends | `Cluster map: offered on display=` or `Android has no dashboard display; not offered`, `Cluster map: dashboard page=`, `shown`, `hidden` |
| K6 | Parked, car Wi-Fi on: **Keep the car hotspot on 5 GHz (test)** on, connect with Car hotspot. Drive a usual route. Then turn the switch off and check the car's Wi-Fi and hotspot settings | The iPhone joins without a new password and there are fewer freezes. Afterwards the car's Wi-Fi is on and the hotspot's old band is back | `Hotspot 5 GHz: before up=`, `car Wi-Fi paused accepted=true off=true`, `saved band=5GHz channel=... result=true` |
| K7 | Turn **Efficient video (HEVC)** off, reconnect, and scroll quickly in Maps and Music | Picture is clean and touch feels no slower than before. Turn HEVC back on after | `noReorder stream=` and `used=` |
| K8 | Start MG4CPlay and save a report | The car MFi chip line says whether its signature matches its certificate | `matchesCert=true` |

## Known risks to check in code before release

| # | Risk | Why | What to check |
|---|---|---|---|
| R1 | Ringtone and Maps prompts may be silent | They use the navigation channel, which plays as `USAGE_*` audio, not the music stream. Calls were silent on this firmware until they were moved to the music stream | C3 and D3. If silent, route `alert` and `default` to the music stream in Wi-Fi mode, as calls already are |
| R2 | Hands-free given back on every DiPlay close | Leaving CarPlay closes the session (`Activity destroyed`) and reconnects hands-free, then the next session releases it again | E1. If it flaps, keep the session alive in the background instead |
| R3 | No call audio if Wi-Fi drops mid-call | Hands-free is released, so the iPhone has nowhere to send the call except its own earpiece | F3. The iPhone should fall back to its earpiece; confirm |
| R4 | Call and Siri streams can't ask for resends | The iPhone doesn't send a control port for these streams | mg4.84 hides call gaps up to 200 ms (FEC, then concealment); check `call loss` at hang-up |
| R5 | Bluetooth music doesn't come back after CarPlay | A2DP is released and not reconnected on close | E1: check whether Bluetooth music needs a manual reconnect |
| R6 | Siri mishears | Microphone source or processing | D2 results per option |
| R7 | Calls sound noisy or echoey | Automatic uses the plain microphone for calls, as the car's own CarPlay library does. DiPlay attaches an Android echo canceller when available and uses software echo suppression by default. Call processing (`VOICE_COMMUNICATION`) is a test option | C8 and D2j results per option |
| R8 | Music tag may silence music | Tag music as CarPlay plays music by usage instead of the music stream, which this firmware once needed (mg4.65) | I6. If silent, leave it off |

## What to send back

- The diagnostic report.
- The times of each step, with anything that failed.
- For D2: what Siri heard each time, for each Microphone (test) option.
- For C8: how the other person heard you on each Microphone (test) option.
