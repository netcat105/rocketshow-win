# Rocket Show for Windows

Rocket Show is a system to automate and play shows including audio, video, lighting (DMX over Art-Net or sACN) and
MIDI. This fork runs natively on Windows 11 (x64) instead of a Raspberry Pi.

Check the website of the original project: https://rocketshow.net

> Full Windows guide: [docs/windows.md](docs/windows.md). iOS app: add the PC manually; Safari works on port 8080,
> the app does not connect yet.

## Usage

### Install

1. Install Java 21 or newer, e.g. Temurin from https://adoptium.net
2. Install the GStreamer runtime for **MSVC 64 bit** from https://gstreamer.freedesktop.org/download/ (the *Complete*
   installation). It plays the audio and the video.
3. Unpack the distribution (`rocketshow.jar`, `designer_template.json`, `start.bat`) into any folder, e.g.
   `C:\RocketShow`.
4. Double-click `start.bat`. It starts Rocket Show and opens http://localhost:8080 in the browser. Closing the window
   stops Rocket Show.

Rocket Show keeps its data (settings, compositions, sets, media, designer projects, logs) in `Documents\RocketShow`.
Start it with `start.bat -Drocketshow.directory=D:\Show` to use another folder.

### Control from the network

Rocket Show listens on the whole network: tablets, phones and other Rocket Show units reach it on
`http://<IP address of the PC>:8080` (`ipconfig` shows the address, e.g. `192.168.1.20`). Give the PC a fixed address
(or a reservation in the router), so it stays the same.

1. On the first start, Windows asks whether Java may communicate on the network: allow it for **private** networks.
2. Set the network of the PC to *Private* (Settings → Network & internet → the connection → *Private network*). On a
   *Public* network Windows blocks the other devices.
3. If the question didn't come or was denied, allow the port in a PowerShell started as administrator:

   ```powershell
   New-NetFirewallRule -DisplayName "Rocket Show" -Direction Inbound -Protocol TCP -LocalPort 8080 -Action Allow -Profile Private
   ```

To keep Rocket Show to this PC only, start it with `start.bat -Dserver.address=127.0.0.1`. Another port:
`start.bat -Dserver.port=80`.

### What a new installation starts with

- **Twelve Lights**: a composition with its music and a designer project of 12 fixtures of 3 kinds (4 moving heads,
  4 RGBW PARs, 4 blinders): washes, a color chase, circling heads, blinder hits and a strobe.
- **Neon Drive**: a composition with 18 fixtures on 4 tracks of the designer, with markers for its parts, chases over
  the fixtures, fans of colors, a floor flashing on the kick, sweeps and circles of the heads, risers and strobes.
- **Grand Finale**: a concert of 50 fixtures of 8 kinds on 8 tracks: 8 spot and 8 wash moving heads, 12 PARs (front and
  floor), 10 LED bars, 6 blinders, 2 strobes, 2 lasers and 2 fog machines. Haze in the intro, an amber verse, a chorus
  with lasers and a burst of fog, a purple breakdown, a build with a rising blinder and strobes, a drop with everything
  and a warm outro.
- The set **Examples** with all three.
- The lighting universe **Stage**: Art-Net universe 0, sent to the broadcast address of the network.

The examples are installed on the first start only: what you delete stays deleted. The music of the examples is
synthesized by `testing/examples/make_example_audio.py`, the projects are made by
`testing/examples/make_example_projects.py`.

### Audio

The audio buses play on the devices Windows has (WASAPI). Choose the device of each bus in the settings
(*Audio*). *Windows default output* follows the default device of Windows.

### Video

Videos play fullscreen (Direct3D 11) on the monitor chosen in the settings (*Video*), in a window without frame that
never takes the focus. Without a choice, they play on the primary monitor.

### Lighting

The universes are sent with Art-Net (UDP port 6454) or sACN (E1.31, UDP port 5568), chosen per universe in the settings
(*Lighting*): to the broadcast (Art-Net) or the multicast group (sACN) of the network, or to the IP address of a node.
Choose the network adapter, if the PC has several. The values are sent again about every second, so the nodes keep them.

### MIDI

The MIDI devices of Windows (USB interfaces, virtual ports like loopMIDI, ...) are listed in the settings (*MIDI*).

### Documentation

Refer to [the docs](./docs/index.md) to find out how to use Rocket Show. Parts of them still describe the Raspberry
Pi of the original project.

## Development

### Build

Needs the JDK 21, Rust and, on Windows, Git Bash for the shell scripts. The Maven wrapper installs Node.js and builds
the web app itself.

1. Build the lighting engine once (and again when Rocket Show moves to another revision of it):
   `sh testing/build-lighting-engine.sh`. It needs Rust with the target `wasm32-unknown-unknown`
   (`rustup target add wasm32-unknown-unknown`); the build fails without it, see
   [docs/lighting-engine.md](./docs/lighting-engine.md).
2. Build: `mvnw.cmd clean package -DskipTests` (`./mvnw` in Git Bash, on Linux or macOS). The jar is
   `target\rocketshow.jar`.
3. Start: `java -jar target\rocketshow.jar` (with GStreamer on the PATH, see `dist\start.bat`)
4. Open the web app on http://localhost:8080

To skip the tests and the build of the web app (e.g. when only the server changed):

```bat
mvnw.cmd package -Dskip.npm -DskipTests && java -jar target\rocketshow.jar
```

### Documentation screenshots

The screenshots on [rocketshow.net/docs](https://rocketshow.net/docs) are taken from the built web app with demo data
instead of a device. Retake them after changing a screen, see [docs/screenshots/README.md](./docs/screenshots/README.md).

### Testing

- Server: `mvnw.cmd test -Dskip.npm`. The tests playing media need GStreamer; without it they are skipped.
- Web app: `npx ng test --watch=false` in `src/main/webapp`
- Smoke test of the built jar in a browser (initial setup, examples, compositions, sets, designer, settings, Art-Net):
  start the jar, then `npm install`, `npx playwright install chromium` and `node smoke.mjs` in `testing/smoke`

See [testing/README.md](./testing/README.md) for the test strategy. Its device self-test and hardware-in-the-loop rig
are the ones of the Raspberry Pi and not part of this fork.

### Local Angular frontend development

While developing the web app, an Angular server reloads it on every change:

1. Start Rocket Show (the backend) on http://localhost:8080
2. Install the npm packages (forced because of some dependency conflicts): `cd src/main/webapp && npm install --force`
3. Start the server: `npx ng serve`. It talks to the backend set as `localBackend` in
   `src/main/webapp/src/environments/environment.ts` (`localhost:8080`).
4. Open the web app: http://localhost:4200

### Debugging

Set GST_DEBUG before starting to debug GStreamer, e.g. in a command prompt in the folder of Rocket Show:

```bat
set GST_DEBUG=3
start.bat
```

Pipelines can be tested with the tools in the folder bin of GStreamer (e.g.
`C:\Program Files\gstreamer\1.0\msvc_x86_64\bin`):

```bat
gst-launch-1.0 videotestsrc ! videoconvert ! d3d11videosink
gst-launch-1.0 playbin uri=file:///C:/Users/me/Documents/RocketShow/media/audio/neon_drive.mp3
gst-device-monitor-1.0 Audio/Sink
```

The log is in `Documents\RocketShow\log`.

### Health check

Use the following HTTP endpoint to check the health (available without security): `GET /api/system/health`

## Deployment

The CI (`.github/workflows/ci.yml`) builds the distribution for Windows (artifact `rocketshow-windows`: the jar,
`designer_template.json` and `start.bat`) and starts it on Windows with the GStreamer runtime. To build it yourself in PowerShell:

```powershell
.\mvnw.cmd clean package -DskipTests
New-Item -ItemType Directory -Force target\windows\RocketShow
Copy-Item target\rocketshow.jar, dist\designer_template.json, dist\start.bat target\windows\RocketShow
Compress-Archive -Force target\windows\RocketShow target\RocketShow-windows.zip
```

## Code structure

### Server

#### Overview

The Rocket Show server is written in Java 21 and uses Spring
Boot ([https://spring.io/projects/spring-boot](https://spring.io/projects/spring-boot)).
GStreamer ([https://gstreamer.freedesktop.org/](https://gstreamer.freedesktop.org/)), a framework written in C, is the
multimedia playback backend. It is installed on its own and called through JNA (gst1-java-core).

Spring services are autowired into each other (dependency injection). The interface is named XyService, the
corresponding implementation is called DefaultXyService.

The class RocketShowApplication serves as the application entry point. Some beans are initialized in the correct order.

There is a player service, which organises all composition players (responsible for the playback of a single
composition). Parallel playbacks are possible as well.

The code is structured in different modules, which are described in more details below.

##### Base functionalities

The settings (`settings`, with the examples a new installation gets in `ExampleContent`) and the state kept between
starts (`session`).

##### Api

This module is responsible for the communication with the web app and with other Rocket Show devices. A couple of REST
interfaces are exposed as well as some web sockets for time critical topics or where server push is required.

##### Audio

Services related to audio playback.

The devices of Windows are listed with the device monitor of GStreamer (`DefaultAudioService`). The GStreamer audio
pipeline of each device looks like this:
```
uridecodebin (each audio file of the composition)
-> audioconvert mix-matrix=... (the channels of the file to the ones of its bus)
-> audioresample
-> audiomixer
-> capsfilter audio/x-raw,rate=<audio rate of the settings>,channels=<channels of the buses on the device>
(-> level, for the monitor of the web app)
(-> tee, with branches measuring the buses the lights follow)
-> queue
-> volume
-> audioconvert
-> audioresample (to the format Windows mixes in)
-> wasapi2sink (wasapisink, if missing)
```

##### Composition

The compositions, the sets and the media files.

##### GStreamer

Finding GStreamer on Windows (`DefaultGstreamerInitService`) and Rocket Show specific calls to its C API.

##### Health

The health of the unit shown in the web app: little free disk space, a universe which can't be sent, recent errors in
the log (e.g. GStreamer missing).

##### Lighting

Sends the universes with Art-Net or sACN to the nodes on the network (`DmxOutputService`, `ArtNetPacket`,
`SacnPacket`). Services for designer project playback also lie here.

The designer projects are played by the lighting engine shared with the designer (`Rocket-Show/lighting-engine`),
loaded as WebAssembly (`lighting/engine`): `lighting/designer` keeps the projects, migrates the old ones and hands the
engine what plays. See [docs/lighting-engine.md](./docs/lighting-engine.md).

##### MIDI

MIDI input, output routing and mapping, MIDI timecode, MIDI show control and MIDI machine control, with the MIDI
devices of Windows (`javax.sound.midi`).

##### Online

The link to an account of the online designer.

##### Play

The player service and the composition players, building the GStreamer pipeline of a composition
(`CompositionPipelineBuilder`).

##### Scheduler

Starts compositions based on a timer. A scheduled composition either repeats after a fixed amount of time (e.g. every
5 minutes) or is started at a specific time of the day, daily, on selected weekdays, monthly or yearly. The scheduled
compositions are stored in the settings and are planned again as soon as they are changed.

##### Util

Various utilities used across the project, e.g. `AppDirectories` (the data folder in `Documents\RocketShow`).

##### Video

The monitors of Windows and the window the videos play in (`VideoWindow`, `DisplayService`).

##### Update

The version of Rocket Show.

### Web app

The web app is an Angular application in `src/main/webapp`, built into the jar by Maven. It talks to the server
through the REST API and web sockets. The designer comes from the npm package `@rocketshow/designer`. The texts are
translated in `src/main/webapp/src/assets/i18n` (de, en, es, fr, it, pt, zh).
