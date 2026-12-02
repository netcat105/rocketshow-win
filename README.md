# Rocket Show for Windows

Rocket Show is a system to automate and play shows including audio, video, lighting (DMX over Art-Net or sACN) and
MIDI. This fork runs natively on Windows 11 (x64) instead of a Raspberry Pi.

Check the website of the original project: https://rocketshow.net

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
Start it with `start.bat -Drocketshow.directory=D:\Show` to use another folder. Other devices on the network reach it
on `http://<name of the PC>:8080` (allow Java in the Windows firewall when asked).

### What a new installation starts with

- **Twelve Lights**: a composition with its music and a designer project of 12 fixtures of 3 kinds (4 moving heads,
  4 RGBW PARs, 4 blinders): washes, a color chase, circling heads, blinder hits and a strobe.
- **Neon Drive**: a composition with 18 fixtures on 4 tracks of the designer, with markers for its parts, chases over
  the fixtures, fans of colors, a floor flashing on the kick, sweeps and circles of the heads, risers and strobes.
- The set **Examples** with both of them.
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

1. Build the lighting engine once (and again when Rocket Show moves to another revision of it):
   `sh testing/build-lighting-engine.sh`. It needs Rust with the target `wasm32-unknown-unknown`
   (`rustup target add wasm32-unknown-unknown`); the build fails without it, see
   [docs/lighting-engine.md](./docs/lighting-engine.md).
2. Build: `./mvnw clean package -Dmaven.test.skip=true`
3. Start: `java -jar target/rocketshow.jar`
4. Open the web app on http://localhost:8080

Use this command to skip tests and NPM build:
```shell
./mvnw package -Dskip.npm -Dmaven.test.skip=true && java -jar target/rocketshow.jar
```

For frequent builds, you might want to comment out the frontend-maven-plugin in the POM and make use of the Maven
parameter `-DskipTests`.

### Documentation screenshots

The screenshots on [rocketshow.net/docs](https://rocketshow.net/docs) are taken from the built web app with demo data
instead of a device. Retake them after changing a screen, see [docs/screenshots/README.md](./docs/screenshots/README.md).

### Testing

See [testing/README.md](./testing/README.md) for the test strategy (unit tests, device self-test and the
hardware-in-the-loop rig) and the open todos.

### Local Angular frontend development

While developing the web app, it might be convenient to start an Angular server:

1. Add this entry to your hosts file (`C:\Windows\System32\drivers\etc\hosts`) to connect to a rocketshow.local server: `127.0.0.1 app.rocketshow.local`. If you connect to another device not behind mDNS rocketshow.local, you need to add the IP with rocketshow.local as well.
2. Install npm packages (force required because some dependency conflicts): `cd src/main/webapp && npm install --force`
3. Start the server with a local backend `npx serve` or a device backend `ng serve --host app.rocketshow.local --port 4200`
4. Open the web application: http://localhost:4200

### Debugging

Set GST_DEBUG before starting to debug GStreamer, e.g. in the window of `start.bat`:

```bat
set GST_DEBUG=3
java -jar rocketshow.jar
```

Pipelines can be tested with gst-launch-1.0 of the GStreamer installation:

```bat
gst-launch-1.0 videotestsrc ! videoconvert ! d3d11videosink
gst-launch-1.0 playbin uri=file:///C:/Users/me/Documents/RocketShow/media/audio/neon_drive.mp3
gst-device-monitor-1.0 Audio/Sink
```

The log is in `Documents\RocketShow\log`.

### Health check and system test

Use the following HTTP endpoint to check the health (available without security): `GET /api/system/health`

Use the following HTTP endpoint to run some system tests (available without security, as long as the initial setup is not yet completed): `POST /api/system/test`

## Deployment

The CI (`.github/workflows/ci.yml`) builds the distribution for Windows (artifact `rocketshow-windows`: the jar,
`designer_template.json` and `start.bat`) and starts it on Windows with the GStreamer runtime. To build it yourself:

```shell
./mvnw clean package -DskipTests
mkdir -p target/windows/RocketShow
cp target/rocketshow.jar dist/designer_template.json dist/start.bat target/windows/RocketShow/
```

## Code structure

### Server

#### Overview

The Rocket Show server is written in Java and uses Spring
Boot ([https://spring.io/projects/spring-boot](https://spring.io/projects/spring-boot)).
Gstreamer ([https://gstreamer.freedesktop.org/](https://gstreamer.freedesktop.org/)), a framework written in C, is
included as multimedia playback backend.

Spring services are autowired into each other (dependency injection). The interface is named XyService, the
corresponding implementation is called DefaultXyService.

The class RocketShowApplication serves as the application entry point. Some beans are initialized in the correct order.

There is a player service, which organises all composition players (responsible for the playback of a single
composition). Parallel playbacks are possible as well.

The code is structured in different modules, which are described in more details below.

##### Base functionalities

A few base services and models lie in the root folder (e.g. settings, session-handling).

##### Api

This module is responsible for the communication with the web app and with other Rocket Show devices. A couple of REST
interfaces are exposed as well as some web sockets for time critical topics or where server push is required.

##### Audio

Services related to audio playback.

The Gstreamer audio pipeline looks like this:
```
uridecodebin
-> audioconvert mix-matrix=...
-> audioresample
-> audiomixer
-> capsfilter audio/x-raw,rate=48000,channels=2
(-> level)
-> queue
-> volume
-> audioconvert
-> audioresample
-> wasapi2sink (wasapisink, if missing)
```

##### Composition

Handling the composition and the composition player.

##### Gstreamer

Rocket Show specific calls to the native Gstreamer C api.

##### Lighting

Sends the universes with Art-Net or sACN to the nodes on the network (`DmxOutputService`, `ArtNetPacket`,
`SacnPacket`). Services for designer project playback also lie here.

The designer projects are played by the lighting engine shared with the designer (`Rocket-Show/lighting-engine`),
loaded as WebAssembly (`lighting/engine`): `lighting/designer` keeps the projects, migrates the old ones and hands the
engine what plays. See [docs/lighting-engine.md](./docs/lighting-engine.md).

##### MIDI

MIDI input, output routing and mapping.

##### Scheduler

Starts compositions based on a timer. A scheduled composition either repeats after a fixed amount of time (e.g. every
5 minutes) or is started at a specific time of the day, daily, on selected weekdays, monthly or yearly. The scheduled
compositions are stored in the settings and are planned again as soon as they are changed.

##### Util

Various utilities used across the project, e.g. `AppDirectories` (the data folder in `Documents\RocketShow`).

##### Video

The monitors of Windows and the window the videos play in (`VideoWindow`, `DisplayService`).

### Web app

TODO
