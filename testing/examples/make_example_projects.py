#!/usr/bin/env python3
"""
Writes the designer projects and the compositions of the two examples a new Rocket Show starts with
(src/main/resources/examples, see ExampleContent.java):

- "Twelve Lights": 12 fixtures of 3 kinds (4 moving heads, 4 RGBW PARs, 4 blinders) on a song at 100 BPM
- "Neon Drive": 18 fixtures on 4 tracks, with markers, chases over the fixtures, fans of colors, curves on the beat,
  circles and sweeps of the heads, fades, a riser and strobes on a song at 128 BPM
- "Grand Finale": a concert of 50 fixtures of 8 kinds (spot and wash moving heads, PARs, LED bars, blinders, strobes,
  lasers, fog machines) on 8 tracks, on a song at 124 BPM

    python3 testing/examples/make_example_projects.py src/main/resources/examples

The music comes from make_example_audio.py.
"""
import copy
import json
import os
import sys
import uuid

UNIVERSE = 'f869189e-4068-4800-a61f-66a1499946fd'
NAMESPACE = uuid.UUID('5f1c3a52-6b3e-4c39-9a4e-0d7f3e1c2b10')

TEMPLATE = os.path.join(os.path.dirname(__file__), '..', '..', 'dist', 'designer_template.json')


def uid(*names):
    return str(uuid.uuid5(NAMESPACE, '/'.join(names)))


def channel(name, capability=None, capabilities=None, default=None, fine=None):
    result = {'fineChannelAliases': fine or [], 'capabilities': capabilities or []}
    if default is not None:
        result['defaultValue'] = default
    if capability:
        result['capability'] = dict({'dmxRange': []}, **capability)
    return result


def mode(name, short, channels):
    return {'channels': [{'repeatFor': [], 'templateChannels': [], 'name': c} for c in channels], 'name': name, 'shortName': short}


def strobe_channel():
    return channel('Strobe', capabilities=[
        {'dmxRange': [0, 9], 'type': 'ShutterStrobe', 'shutterEffect': 'Open'},
        {'dmxRange': [10, 255], 'type': 'ShutterStrobe', 'shutterEffect': 'Strobe', 'speedStart': '1Hz', 'speedEnd': '20Hz'},
    ])


def profiles():
    template = json.load(open(TEMPLATE))
    moving_head = copy.deepcopy(template['fixtureProfiles'][0])

    par = {
        'createdFromFile': False,
        'categories': ['Color Changer'],
        'availableChannels': {
            'Dimmer': channel('Dimmer', {'type': 'Intensity'}),
            'Red': channel('Red', {'type': 'ColorIntensity', 'color': 'Red'}),
            'Green': channel('Green', {'type': 'ColorIntensity', 'color': 'Green'}),
            'Blue': channel('Blue', {'type': 'ColorIntensity', 'color': 'Blue'}),
            'White': channel('White', {'type': 'ColorIntensity', 'color': 'White'}),
            'Strobe': strobe_channel(),
        },
        'templateChannels': {},
        'wheels': {},
        'modes': [mode('6-Channel', '6ch', ['Dimmer', 'Red', 'Green', 'Blue', 'White', 'Strobe'])],
        'uuid': 'generic/example-led-par-rgbw',
        'name': 'LED PAR RGBW (example)',
        'manufacturerName': 'Generic',
        'manufacturerShortName': 'generic',
    }

    blinder = {
        'createdFromFile': False,
        'categories': ['Blinder', 'Strobe'],
        'availableChannels': {
            'Dimmer': channel('Dimmer', {'type': 'Intensity'}),
            'Strobe': strobe_channel(),
        },
        'templateChannels': {},
        'wheels': {},
        'modes': [mode('2-Channel', '2ch', ['Dimmer', 'Strobe'])],
        'uuid': 'generic/example-led-blinder',
        'name': 'LED Blinder (example)',
        'manufacturerName': 'Generic',
        'manufacturerShortName': 'generic',
    }

    wash = {
        'createdFromFile': False,
        'categories': ['Moving Head', 'Color Changer'],
        'availableChannels': {
            'Pan': channel('Pan', {'type': 'Pan', 'angleStart': '0deg', 'angleEnd': '540deg'}, default='50%'),
            'Tilt': channel('Tilt', {'type': 'Tilt', 'angleStart': '0deg', 'angleEnd': '270deg'}, default='50%'),
            'Dimmer': channel('Dimmer', {'type': 'Intensity'}),
            'Red': channel('Red', {'type': 'ColorIntensity', 'color': 'Red'}),
            'Green': channel('Green', {'type': 'ColorIntensity', 'color': 'Green'}),
            'Blue': channel('Blue', {'type': 'ColorIntensity', 'color': 'Blue'}),
            'White': channel('White', {'type': 'ColorIntensity', 'color': 'White'}),
            'Strobe': strobe_channel(),
        },
        'templateChannels': {},
        'wheels': {},
        'modes': [mode('8-Channel', '8ch', ['Pan', 'Tilt', 'Dimmer', 'Red', 'Green', 'Blue', 'White', 'Strobe'])],
        'uuid': 'generic/example-led-wash-moving-head',
        'name': 'LED Wash Moving Head (example)',
        'manufacturerName': 'Generic',
        'manufacturerShortName': 'generic',
    }

    bar = {
        'createdFromFile': False,
        'categories': ['Pixel Bar', 'Color Changer'],
        'availableChannels': {
            'Dimmer': channel('Dimmer', {'type': 'Intensity'}),
            'Red': channel('Red', {'type': 'ColorIntensity', 'color': 'Red'}),
            'Green': channel('Green', {'type': 'ColorIntensity', 'color': 'Green'}),
            'Blue': channel('Blue', {'type': 'ColorIntensity', 'color': 'Blue'}),
            'Strobe': strobe_channel(),
        },
        'templateChannels': {},
        'wheels': {},
        'modes': [mode('5-Channel', '5ch', ['Dimmer', 'Red', 'Green', 'Blue', 'Strobe'])],
        'uuid': 'generic/example-led-bar-rgb',
        'name': 'LED Bar RGB (example)',
        'manufacturerName': 'Generic',
        'manufacturerShortName': 'generic',
    }

    strobe = {
        'createdFromFile': False,
        'categories': ['Strobe'],
        'availableChannels': {
            'Dimmer': channel('Dimmer', {'type': 'Intensity'}),
            'Strobe': strobe_channel(),
        },
        'templateChannels': {},
        'wheels': {},
        'modes': [mode('2-Channel', '2ch', ['Dimmer', 'Strobe'])],
        'uuid': 'generic/example-led-strobe',
        'name': 'LED Strobe (example)',
        'manufacturerName': 'Generic',
        'manufacturerShortName': 'generic',
    }

    # A show laser: its dimmer, one of its built-in patterns, their color and speed
    laser = {
        'createdFromFile': False,
        'categories': ['Laser'],
        'availableChannels': {
            'Dimmer': channel('Dimmer', {'type': 'Intensity'}),
            'Pattern': channel('Pattern', capabilities=[
                {'dmxRange': [0, 9], 'type': 'NoFunction', 'comment': 'Off'},
                {'dmxRange': [10, 49], 'type': 'Effect', 'effectName': 'Fan'},
                {'dmxRange': [50, 89], 'type': 'Effect', 'effectName': 'Tunnel'},
                {'dmxRange': [90, 129], 'type': 'Effect', 'effectName': 'Wave'},
                {'dmxRange': [130, 169], 'type': 'Effect', 'effectName': 'Sheet'},
                {'dmxRange': [170, 255], 'type': 'Effect', 'effectName': 'Random patterns'},
            ]),
            'Color': channel('Color', capabilities=[
                {'dmxRange': [0, 63], 'type': 'ColorPreset', 'comment': 'Green', 'colors': ['#00ff00']},
                {'dmxRange': [64, 127], 'type': 'ColorPreset', 'comment': 'Red', 'colors': ['#ff0000']},
                {'dmxRange': [128, 191], 'type': 'ColorPreset', 'comment': 'Yellow', 'colors': ['#ffff00']},
                {'dmxRange': [192, 255], 'type': 'ColorPreset', 'comment': 'Changing colors'},
            ]),
            'Speed': channel('Speed', {'type': 'EffectSpeed', 'speedStart': 'slow', 'speedEnd': 'fast'}),
        },
        'templateChannels': {},
        'wheels': {},
        'modes': [mode('4-Channel', '4ch', ['Dimmer', 'Pattern', 'Color', 'Speed'])],
        'uuid': 'generic/example-show-laser',
        'name': 'Show Laser RGY (example)',
        'manufacturerName': 'Generic',
        'manufacturerShortName': 'generic',
    }

    fog = {
        'createdFromFile': False,
        'categories': ['Smoke'],
        'availableChannels': {
            'Fog': channel('Fog', capabilities=[
                {'dmxRange': [0, 9], 'type': 'NoFunction'},
                {'dmxRange': [10, 255], 'type': 'Fog', 'fogType': 'Fog', 'fogOutputStart': 'weak', 'fogOutputEnd': 'strong'},
            ]),
        },
        'templateChannels': {},
        'wheels': {},
        'modes': [mode('1-Channel', '1ch', ['Fog'])],
        'uuid': 'generic/example-fog-machine',
        'name': 'Fog Machine (example)',
        'manufacturerName': 'Generic',
        'manufacturerShortName': 'generic',
    }

    return {'head': (moving_head, '9ch', 9), 'par': (par, '6ch', 6), 'blinder': (blinder, '2ch', 2),
            'wash': (wash, '8ch', 8), 'bar': (bar, '5ch', 5), 'strobe': (strobe, '2ch', 2),
            'laser': (laser, '4ch', 4), 'fog': (fog, '1ch', 1)}


class ProjectBuilder:

    def __init__(self, name, bpm):
        self.name = name
        self.bpm = bpm
        self.beat = 60000 / bpm
        self.bar = 4 * self.beat
        self.profiles = profiles()
        self.fixtures = []
        self.groups = {}
        self.presets = []
        self.scenes = []
        self.regions = []
        self.tracks = []
        self.markers = []
        self.next_channel = 0

    # Fixtures

    def add_fixtures(self, group, kind, count, positioning, label):
        profile, mode_name, channels = self.profiles[kind]
        uuids = []
        for i in range(count):
            fixture_uuid = uid(self.name, 'fixture', group, str(i))
            self.fixtures.append({
                'dmxFirstChannel': self.next_channel,
                'positioning': positioning,
                'positionX': 0, 'positionY': 0, 'positionZ': 0,
                'rotationX': 0, 'rotationY': 0, 'rotationZ': 0,
                'uuid': fixture_uuid,
                'profileUuid': profile['uuid'],
                'name': f'{label} {i + 1}',
                'dmxUniverseUuid': UNIVERSE,
                'modeShortName': mode_name,
            })
            self.next_channel += channels
            uuids.append(fixture_uuid)
        self.groups[group] = uuids
        return uuids

    # Presets

    def preset(self, key, name, groups, values=None, steps=None, effects=None, steps_loop=False, steps_phasing_millis=0,
               fade_in=0, fade_out=0, steps_order='forward', channel_values=None):
        preset_uuid = uid(self.name, 'preset', key)
        fixtures = [f for g in groups for f in self.groups[g]]
        effects = effects or []
        if steps is None:
            steps = [(0, None, values or [])]
        step_list = []
        for index, (start, transition, step_values) in enumerate(steps):
            step = {
                'startMillis': start,
                'transitionCurve': 'linear',
                'fixtureChannelValues': channel_values or [],
                'fixtureCapabilityValues': step_values,
                'effectAmounts': [],
                'uuid': uid(self.name, 'preset', key, 'step', str(index)),
            }
            if transition is not None:
                step['transitionMillis'] = transition
            step_list.append(step)

        for index, effect in enumerate(effects):
            effect['uuid'] = uid(self.name, 'preset', key, 'effect', str(index))

        self.presets.append({
            'sortIndex': len(self.presets),
            'colorAuto': True,
            'fixtures': [{'fixtureUuid': f} for f in fixtures],
            'fixtureFolders': [],
            'useGlobalFixtureOrder': True,
            'fixtureChannelValues': channel_values or [],
            'fixtureCapabilityValues': step_list[0]['fixtureCapabilityValues'],
            'steps': step_list,
            'stepsLoop': steps_loop,
            'stepsPhasingMode': 'millis',
            'stepsPhasingMillis': steps_phasing_millis,
            'stepsPhasingCycles': 1,
            'stepsPhasingGroupSize': 1,
            'stepsOrder': steps_order,
            'effects': effects,
            'mirrorPan': False,
            'mirrorTilt': False,
            'fadeInMillis': fade_in,
            'fadeOutMillis': fade_out,
            'fadeInCurve': 'linear',
            'fadeOutCurve': 'linear',
            'uuid': preset_uuid,
            'name': name,
        })
        return preset_uuid

    # Scenes and the timeline

    def scene(self, key, name, presets, color, fade_in=0, fade_out=0, dimmer=1):
        scene_uuid = uid(self.name, 'scene', key)
        self.scenes.append({
            'sortIndex': len(self.scenes),
            'colorAuto': False,
            'expanded': False,
            'presetUuids': presets,
            'dimmer': dimmer,
            'fadeInMillis': fade_in,
            'fadeOutMillis': fade_out,
            'fadeInCurve': 'linear',
            'fadeOutCurve': 'linear',
            'uuid': scene_uuid,
            'name': name,
            'color': color,
        })
        return scene_uuid

    def track(self, name):
        track_uuid = uid(self.name, 'track', name)
        self.tracks.append({'uuid': track_uuid, 'name': name, 'hidden': False, 'solo': False})
        return track_uuid

    def place(self, track, scene, start_bar, end_bar=None, end_millis=None):
        self.regions.append({
            'sceneUuid': scene,
            'startMillis': round(start_bar * self.bar, 3),
            'endMillis': round(end_millis if end_millis is not None else end_bar * self.bar, 3),
            'trackUuid': track,
        })

    def marker(self, name, bar):
        self.markers.append({'uuid': uid(self.name, 'marker', name), 'name': name, 'positionMillis': round(bar * self.bar, 3), 'type': 'label'})

    def project(self, audio_file, duration_millis):
        template = json.load(open(TEMPLATE))
        composition_uuid = uid(self.name, 'composition')
        composition = {
            'syncType': 'audio',
            'audioFileInLibrary': True,
            'beatsPerMinute': self.bpm,
            'timeSignatureUpper': 4,
            'timeSignatureLower': 4,
            'snapToGrid': True,
            'tempoGuessed': False,
            'gridType': 'musical',
            'gridOffsetMillis': 0,
            'gridResolution': 1,
            'durationMillis': duration_millis,
            'markers': self.markers,
            'scenePlaybackRegions': sorted(self.regions, key=lambda r: r['startMillis']),
            'uuid': composition_uuid,
            'name': self.name,
            'audioFileName': audio_file,
            'tracks': self.tracks,
        }
        used_profiles = []
        for fixture in self.fixtures:
            for profile, _, _ in self.profiles.values():
                if profile['uuid'] == fixture['profileUuid'] and profile not in used_profiles:
                    used_profiles.append(profile)

        project = dict(template)
        project.update({
            'selectedSceneUuids': [],
            'stepPreviewRunning': False,
            'previewPreset': False,
            'compositions': [composition],
            'fixtureProfiles': used_profiles,
            'fixtures': self.fixtures,
            'presetFixtures': [{'fixtureUuid': f['uuid'], 'sortIndex': i} for i, f in enumerate(self.fixtures)],
            'universes': [],
            'scenes': self.scenes,
            'presets': self.presets,
            'sceneFolders': [],
            'presetFolders': [],
            'fixtureFolders': [],
            'name': self.name,
            'shareToken': uid(self.name, 'share'),
            'selectedPresetUuid': self.presets[0]['uuid'],
            'selectedStepUuid': self.presets[0]['steps'][0]['uuid'],
            'selectedCompositionUuid': composition_uuid,
        })
        return project


# Values

def color(red, green, blue, white=None):
    values = [
        {'type': 'ColorIntensity', 'valuePercentage': red, 'color': 'Red'},
        {'type': 'ColorIntensity', 'valuePercentage': green, 'color': 'Green'},
        {'type': 'ColorIntensity', 'valuePercentage': blue, 'color': 'Blue'},
    ]
    if white is not None:
        values.append({'type': 'ColorIntensity', 'valuePercentage': white, 'color': 'White'})
    return values


def fanned_color(stops_red, stops_green, stops_blue):
    def fan(name, stops):
        return {'type': 'ColorIntensity', 'color': name, 'valuePercentage': sum(stops) / len(stops),
                'fan': [{'position': i / (len(stops) - 1), 'valuePercentage': v} for i, v in enumerate(stops)]}
    return [fan('Red', stops_red), fan('Green', stops_green), fan('Blue', stops_blue)]


def intensity(value=1.0):
    return [{'type': 'Intensity', 'valuePercentage': value}]


def strobe(speed):
    return [{'type': 'ShutterStrobe', 'valuePercentage': speed, 'shutterEffect': 'Strobe'}]


def pan_tilt(pan=0.0, tilt=0.0, pan_spread=0.0, tilt_spread=0.0):
    return [
        {'type': 'Pan', 'valueDegrees': pan, 'spreadDegrees': pan_spread},
        {'type': 'Tilt', 'valueDegrees': tilt, 'spreadDegrees': tilt_spread},
    ]


def curve(capability, curve_type='sine', length_beats=4, amplitude=1.0, position=0.5, phasing_beats=0.0, duty_cycle=0.5, kind='curve', **extra):
    effect = {
        'visible': True,
        'type': kind,
        'curveType': curve_type,
        'capabilities': [{'dmxRange': [], 'type': capability}] if capability else [],
        'channels': [],
        'lengthMode': 'beats',
        'lengthMillis': 2500,
        'lengthBeats': length_beats,
        'phaseMillis': 0,
        'phaseBeats': 0,
        'amplitude': amplitude,
        'position': position,
        'dutyCycle': duty_cycle,
        'runMode': 'infinite',
        'runCycles': 1,
        'runDurationMillis': 5000,
        'endMode': 'hold',
        'phasingMode': 'beats',
        'phasingMillis': 0,
        'phasingBeats': phasing_beats,
        'phasingCycles': 1,
        'phasingGroupSize': 1,
    }
    effect.update(extra)
    return effect


def circle(length_beats, size_pan, size_tilt, phasing_beats):
    return curve(None, 'sine', length_beats, phasing_beats=phasing_beats, kind='pan-tilt', shape='circle',
                 sizePanDegrees=size_pan, sizeTiltDegrees=size_tilt)


def fog_output(value):
    return [{'type': 'FogOutput', 'valuePercentage': value}]


def laser_look(pattern, color, speed):
    """Raw values of the laser channels: the pattern, its color and speed (0-255, see the profile)"""
    profile = 'generic/example-show-laser'
    return [{'profileUuid': profile, 'channelName': name, 'value': value}
            for name, value in (('Pattern', pattern), ('Color', color), ('Speed', speed))]


# The examples

def twelve_lights():
    p = ProjectBuilder('Twelve Lights', 100)
    p.add_fixtures('heads', 'head', 4, 'topBack', 'Moving head')
    p.add_fixtures('pars', 'par', 4, 'topFront', 'PAR')
    p.add_fixtures('blinders', 'blinder', 4, 'bottomFront', 'Blinder')
    beat = p.beat

    blue_wash = p.preset('blue-wash', 'PARs blue', ['pars'], color(0, 0.25, 1, 0) + intensity())
    warm_wash = p.preset('warm-wash', 'PARs warm', ['pars'], color(1, 0.45, 0.05, 0.3) + intensity())
    chase = p.preset('chase', 'PARs color chase', ['pars'], steps=[
        (0, 0, color(1, 0, 0, 0) + intensity()),
        (beat, 0, color(1, 0, 0.8, 0) + intensity()),
        (2 * beat, 0, color(0, 0.2, 1, 0) + intensity()),
        (3 * beat, 0, color(0, 1, 0.8, 0) + intensity()),
    ], steps_loop=True, steps_phasing_millis=beat / 4)
    pars_white = p.preset('pars-white', 'PARs white', ['pars'], color(1, 1, 1, 1) + intensity())

    heads_still = p.preset('heads-still', 'Heads amber fan', ['heads'], color(1, 0.5, 0, 0.2) + intensity() + pan_tilt(0, -40, 60, 0))
    heads_circle = p.preset('heads-circle', 'Heads circling', ['heads'], color(0.6, 0, 1, 0) + intensity() + pan_tilt(0, -35, 40, 0),
                            effects=[circle(4, 50, 25, 1)])
    heads_white = p.preset('heads-white', 'Heads white into the audience', ['heads'], color(0, 0, 0, 1) + intensity() + pan_tilt(0, -70, 80, 0))

    blinders_hit = p.preset('blinders-hit', 'Blinders full', ['blinders'], intensity())
    blinders_strobe = p.preset('blinders-strobe', 'Blinders strobe', ['blinders'], intensity() + strobe(0.8))

    s_intro = p.scene('intro', 'Intro', [blue_wash], '#3355ff', fade_in=4 * p.bar, dimmer=0.6)
    s_verse = p.scene('verse', 'Verse', [warm_wash], '#ff9933', fade_in=beat)
    s_chorus = p.scene('chorus', 'Chorus chase', [chase], '#ff33cc')
    s_end_pars = p.scene('end-pars', 'End white', [pars_white], '#ffffff', fade_out=2500)
    s_heads_still = p.scene('heads-still', 'Heads fan', [heads_still], '#ffaa00', fade_in=2 * beat)
    s_heads_circle = p.scene('heads-circle', 'Heads circle', [heads_circle], '#9933ff')
    s_heads_end = p.scene('heads-end', 'Heads audience', [heads_white], '#eeeeff', fade_out=2500)
    s_hit = p.scene('hit', 'Blinder hit', [blinders_hit], '#ffee88', fade_out=p.bar * 0.9)
    s_strobe = p.scene('strobe', 'Strobe', [blinders_strobe], '#ffffaa')

    wash = p.track('PARs')
    beams = p.track('Moving heads')
    hits = p.track('Blinders')

    p.marker('Intro', 0)
    p.marker('Verse 1', 4)
    p.marker('Chorus 1', 12)
    p.marker('Verse 2', 20)
    p.marker('Chorus 2', 24)
    p.marker('End', 32)

    end = 32 * p.bar + 3000
    p.place(wash, s_intro, 0, 4)
    p.place(wash, s_verse, 4, 12)
    p.place(wash, s_chorus, 12, 20)
    p.place(wash, s_verse, 20, 24)
    p.place(wash, s_chorus, 24, 32)
    p.place(wash, s_end_pars, 32, end_millis=end)

    p.place(beams, s_heads_still, 4, 12)
    p.place(beams, s_heads_circle, 12, 20)
    p.place(beams, s_heads_still, 20, 24)
    p.place(beams, s_heads_circle, 24, 32)
    p.place(beams, s_heads_end, 32, end_millis=end)

    p.place(hits, s_hit, 12, 13)
    p.place(hits, s_hit, 24, 25)
    p.place(hits, s_strobe, 31, 32)
    p.place(hits, s_hit, 32, 33)

    return p, 'twelve_lights.mp3'


def neon_drive():
    p = ProjectBuilder('Neon Drive', 128)
    p.add_fixtures('heads', 'head', 6, 'topBack', 'Moving head')
    p.add_fixtures('top', 'par', 4, 'topFront', 'PAR front')
    p.add_fixtures('floor', 'par', 4, 'bottomBack', 'PAR floor')
    p.add_fixtures('blinders', 'blinder', 4, 'bottomFront', 'Blinder')
    beat = p.beat

    # The fronts
    purple = p.preset('purple', 'Front purple', ['top'], color(0.5, 0, 1, 0) + intensity())
    build_chase = p.preset('build-chase', 'Front magenta chase', ['top'], steps=[
        (0, 0, color(1, 0, 0.6, 0) + intensity()),
        (beat / 2, 0, color(1, 0, 0.6, 0) + intensity(0)),
    ], steps_loop=True, steps_phasing_millis=beat / 8)
    rainbow = p.preset('rainbow', 'Front rainbow chase', ['top'], steps=[
        (0, 0, color(1, 0, 0, 0) + intensity()),
        (beat, 0, color(1, 0.6, 0, 0) + intensity()),
        (2 * beat, 0, color(0, 1, 0.2, 0) + intensity()),
        (3 * beat, 0, color(0, 0.8, 1, 0) + intensity()),
        (4 * beat, 0, color(0.2, 0, 1, 0) + intensity()),
        (5 * beat, 0, color(1, 0, 0.8, 0) + intensity()),
    ], steps_loop=True, steps_phasing_millis=beat / 2)
    front_white = p.preset('front-white', 'Front white', ['top'], color(1, 1, 1, 1) + intensity())

    # The floor
    floor_breath = p.preset('floor-breath', 'Floor cyan breathing', ['floor'], color(0, 0.8, 1, 0) + intensity(),
                            effects=[curve('Intensity', 'sine', 8, amplitude=0.8, position=0.55, phasing_beats=1)])
    floor_kick = p.preset('floor-kick', 'Floor magenta on the kick', ['floor'], color(1, 0, 0.7, 0) + intensity(),
                          effects=[curve('Intensity', 'square', 1, amplitude=1, position=0.5, duty_cycle=0.3)])
    floor_gradient = p.preset('floor-gradient', 'Floor sunset fan', ['floor'],
                              fanned_color([1, 1, 0.6, 0.2], [0.1, 0.4, 0, 0], [0, 0, 0.6, 1]) + intensity())

    # The heads
    heads_sweep = p.preset('heads-sweep', 'Heads blue sweep', ['heads'], color(0, 0.3, 1, 0) + intensity() + pan_tilt(0, -45, 90, 0),
                           effects=[curve('Pan', 'sine', 8, amplitude=0.25, position=0.5, phasing_beats=0.5)])
    heads_circle = p.preset('heads-circle', 'Heads magenta-cyan circles', ['heads'],
                            fanned_color([1, 0.5, 0], [0, 0.3, 1], [0.8, 1, 1]) + [{'type': 'ColorIntensity', 'valuePercentage': 0, 'color': 'White'}]
                            + intensity() + pan_tilt(0, -40, 100, 0),
                            effects=[circle(2, 60, 30, 0.25)])
    heads_tilt = p.preset('heads-tilt', 'Heads slow nod', ['heads'], color(0.2, 0, 1, 0) + intensity(0.7) + pan_tilt(0, -30, 120, 0),
                          effects=[curve('Tilt', 'triangle', 16, amplitude=0.2, position=0.5, phasing_beats=2)])
    heads_white = p.preset('heads-white', 'Heads white fan', ['heads'], color(0, 0, 0, 1) + intensity() + pan_tilt(0, -60, 140, 0),
                           effects=[curve('Intensity', 'square', 0.5, amplitude=1, position=0.5, phasing_beats=0.125)])

    # The blinders
    blinders_hit = p.preset('blinders-hit', 'Blinders full', ['blinders'], intensity())
    # Rising over the two bars of the scene, once
    blinders_rise = p.preset('blinders-rise', 'Blinders rising', ['blinders'], intensity(),
                             effects=[curve('Intensity', 'sawtooth', 8, amplitude=1, position=0.5, runMode='cycles', runCycles=1)])
    blinders_strobe = p.preset('blinders-strobe', 'Blinders strobe', ['blinders'], intensity() + strobe(1))

    s_intro = p.scene('intro', 'Intro purple', [purple], '#7a33ff', fade_in=8 * p.bar, dimmer=0.7)
    s_breath = p.scene('breath', 'Floor breathing', [floor_breath], '#33ddff', fade_in=2 * p.bar)
    s_build = p.scene('build', 'Build chase', [build_chase], '#ff3399')
    s_drop = p.scene('drop', 'Drop rainbow', [rainbow], '#ffcc00')
    s_kick = p.scene('kick', 'Floor on the kick', [floor_kick], '#ff00aa')
    s_sunset = p.scene('sunset', 'Floor sunset', [floor_gradient], '#ff7744', fade_in=p.bar, fade_out=p.bar)
    s_sweep = p.scene('sweep', 'Heads sweep', [heads_sweep], '#3366ff', fade_in=p.bar)
    s_circle = p.scene('circle', 'Heads circles', [heads_circle], '#cc33ff')
    s_nod = p.scene('nod', 'Heads nodding', [heads_tilt], '#4422aa', fade_in=2 * p.bar, fade_out=beat)
    s_heads_white = p.scene('heads-white', 'Heads white flicker', [heads_white], '#ffffff')
    s_hit = p.scene('hit', 'Blinder hit', [blinders_hit], '#ffee88', fade_out=p.bar)
    s_rise = p.scene('rise', 'Blinder riser', [blinders_rise], '#ffdd66')
    s_strobe = p.scene('strobe', 'Strobe', [blinders_strobe], '#ffffaa')
    s_end = p.scene('end', 'End white', [front_white, heads_white], '#f0f0ff', fade_out=3500)
    s_end_hit = p.scene('end-hit', 'End hit', [blinders_hit], '#ffee88', fade_out=3000)

    front = p.track('Front PARs')
    floor = p.track('Floor PARs')
    beams = p.track('Moving heads')
    hits = p.track('Blinders')

    for name, bar in (('Intro', 0), ('Build', 8), ('Drop', 16), ('Break', 32), ('Final drop', 40), ('End', 48)):
        p.marker(name, bar)

    end = 48 * p.bar + 4000

    # Intro: purple fading in, the floor breathing in the second half
    p.place(front, s_intro, 0, 8)
    p.place(floor, s_breath, 4, 16)
    # Build: the chase, the heads sweeping, the riser and the strobe at its end
    p.place(front, s_build, 8, 16)
    p.place(beams, s_sweep, 8, 16)
    p.place(hits, s_rise, 14, 16)
    p.place(hits, s_strobe, 15.5, 16)
    # Drop
    p.place(front, s_drop, 16, 32)
    p.place(floor, s_kick, 16, 32)
    p.place(beams, s_circle, 16, 32)
    p.place(hits, s_hit, 16, 17)
    p.place(hits, s_hit, 24, 25)
    # Break
    p.place(floor, s_sunset, 32, 40)
    p.place(beams, s_nod, 32, 40)
    p.place(hits, s_rise, 38, 40)
    # Final drop
    p.place(front, s_drop, 40, 48)
    p.place(floor, s_kick, 40, 48)
    p.place(beams, s_heads_white, 40, 44)
    p.place(beams, s_circle, 44, 48)
    p.place(hits, s_hit, 40, 41)
    p.place(hits, s_strobe, 47, 48)
    # End
    p.place(front, s_end, 48, end_millis=end)
    p.place(hits, s_end_hit, 48, end_millis=end)

    return p, 'neon_drive.mp3'


def grand_finale():
    p = ProjectBuilder('Grand Finale', 124)
    p.add_fixtures('spots', 'head', 8, 'topBack', 'Spot')
    p.add_fixtures('washes', 'wash', 8, 'topFront', 'Wash')
    p.add_fixtures('front', 'par', 6, 'topFront', 'PAR front')
    p.add_fixtures('floor', 'par', 6, 'bottomBack', 'PAR floor')
    p.add_fixtures('bars', 'bar', 10, 'bottomBack', 'LED bar')
    p.add_fixtures('blinders', 'blinder', 6, 'bottomFront', 'Blinder')
    p.add_fixtures('strobes', 'strobe', 2, 'topBack', 'Strobe')
    p.add_fixtures('lasers', 'laser', 2, 'topBack', 'Laser')
    p.add_fixtures('fog', 'fog', 2, 'bottomBack', 'Fog machine')
    beat = p.beat
    bar = p.bar

    # Spots
    spots_sweep = p.preset('spots-sweep', 'Spots white sweep up', ['spots'], color(0, 0, 0, 1) + intensity() + pan_tilt(0, -20, 90, 0),
                           effects=[curve('Pan', 'sine', 16, amplitude=0.2, phasing_beats=1)])
    spots_fan = p.preset('spots-fan', 'Spots amber fan', ['spots'], color(1, 0.5, 0, 0.4) + intensity() + pan_tilt(0, -50, 120, 0))
    spots_ballyhoo = p.preset('spots-ballyhoo', 'Spots ballyhoo', ['spots'], color(0, 0, 0, 1) + intensity() + pan_tilt(0, -40, 100, 0),
                              effects=[circle(2, 80, 40, 0.25)])
    spots_up = p.preset('spots-up', 'Spots white to the sky', ['spots'], color(0, 0, 0, 1) + intensity() + pan_tilt(0, 60, 140, 0),
                        effects=[curve('Intensity', 'square', 1, phasing_beats=0.125, duty_cycle=0.5)])
    spots_color_circle = p.preset('spots-color-circle', 'Spots red-blue circles', ['spots'],
                                  fanned_color([1, 0, 1, 0], [0, 0, 0, 0], [0, 1, 0, 1]) + [{'type': 'ColorIntensity', 'valuePercentage': 0, 'color': 'White'}]
                                  + intensity() + pan_tilt(0, -35, 110, 0), effects=[circle(4, 70, 35, 0.5)])

    # Washes
    washes_blue = p.preset('washes-blue', 'Washes deep blue nod', ['washes'], color(0, 0.1, 1, 0) + intensity() + pan_tilt(0, -45, 80, 0),
                           effects=[curve('Tilt', 'sine', 16, amplitude=0.1, phasing_beats=2)])
    washes_amber = p.preset('washes-amber', 'Washes amber circle', ['washes'], color(1, 0.45, 0, 0.2) + intensity() + pan_tilt(0, -40, 90, 0),
                            effects=[circle(8, 30, 15, 1)])
    washes_fan = p.preset('washes-fan', 'Washes magenta-cyan fan', ['washes'],
                          fanned_color([1, 0.5, 0], [0, 0.4, 1], [1, 1, 1]) + [{'type': 'ColorIntensity', 'valuePercentage': 0, 'color': 'White'}]
                          + intensity() + pan_tilt(0, -40, 120, 0), effects=[circle(4, 40, 20, 0.5)])
    washes_purple = p.preset('washes-purple', 'Washes purple', ['washes'], color(0.5, 0, 1, 0) + intensity(0.6) + pan_tilt(0, -50, 60, 0))
    washes_rainbow = p.preset('washes-rainbow', 'Washes rainbow sweep', ['washes'],
                              fanned_color([1, 1, 0, 0, 0.6], [0, 0.7, 1, 0.4, 0], [0, 0, 0, 1, 1]) + [{'type': 'ColorIntensity', 'valuePercentage': 0, 'color': 'White'}]
                              + intensity() + pan_tilt(0, -45, 140, 0), effects=[curve('Pan', 'sine', 4, amplitude=0.15, phasing_beats=0.5)])
    washes_warm = p.preset('washes-warm', 'Washes warm white', ['washes'], color(1, 0.7, 0.4, 1) + intensity() + pan_tilt(0, -45, 60, 0))

    # PARs
    front_blue = p.preset('front-blue', 'Front blue', ['front'], color(0, 0.2, 1, 0) + intensity())
    front_amber = p.preset('front-amber', 'Front amber', ['front'], color(1, 0.5, 0, 0.5) + intensity())
    front_chase = p.preset('front-chase', 'Front red-magenta chase', ['front'], steps=[
        (0, 0, color(1, 0, 0, 0) + intensity()),
        (beat, 0, color(1, 0, 0.7, 0) + intensity()),
    ], steps_loop=True, steps_phasing_millis=beat / 3)
    front_rainbow = p.preset('front-rainbow', 'Front rainbow chase', ['front'], steps=[
        (i * beat, 0, c + intensity()) for i, c in enumerate([color(1, 0, 0, 0), color(1, 0.6, 0, 0), color(0, 1, 0.2, 0),
                                                              color(0, 0.7, 1, 0), color(0.3, 0, 1, 0), color(1, 0, 0.8, 0)])
    ], steps_loop=True, steps_phasing_millis=beat / 2)
    front_white = p.preset('front-white', 'Front white', ['front'], color(1, 1, 1, 1) + intensity())
    floor_kick = p.preset('floor-kick', 'Floor on the kick', ['floor'], color(1, 0, 0.3, 0) + intensity(),
                          effects=[curve('Intensity', 'square', 1, duty_cycle=0.3)])
    floor_cyan = p.preset('floor-cyan', 'Floor cyan on the kick', ['floor'], color(0, 0.8, 1, 0) + intensity(),
                          effects=[curve('Intensity', 'square', 1, duty_cycle=0.3)])

    # LED bars
    bars_breath = p.preset('bars-breath', 'Bars blue breathing', ['bars'], color(0, 0.3, 1) + intensity(),
                           effects=[curve('Intensity', 'sine', 8, amplitude=0.8, position=0.5, phasing_beats=0.4)])
    bars_amber_chase = p.preset('bars-amber-chase', 'Bars amber chase', ['bars'], color(1, 0.4, 0) + intensity(),
                                effects=[curve('Intensity', 'sine', 2, amplitude=1, phasing_beats=0.2)])
    bars_rainbow = p.preset('bars-rainbow', 'Bars rainbow', ['bars'], steps=[
        (i * beat / 2, 0, c + intensity()) for i, c in enumerate([color(1, 0, 0), color(1, 1, 0), color(0, 1, 0), color(0, 1, 1), color(0, 0, 1), color(1, 0, 1)])
    ], steps_loop=True, steps_phasing_millis=beat / 4)
    bars_sunset = p.preset('bars-sunset', 'Bars sunset', ['bars'],
                           fanned_color([1, 1, 0.8, 0.4, 0.1], [0.1, 0.4, 0, 0, 0], [0, 0, 0.4, 0.8, 1]) + intensity(0.7))
    bars_white_chase = p.preset('bars-white-chase', 'Bars white chase', ['bars'], color(1, 1, 1) + intensity(),
                                effects=[curve('Intensity', 'square', 1, duty_cycle=0.2, phasing_beats=0.1)])
    bars_kick = p.preset('bars-kick', 'Bars magenta on the beat', ['bars'], color(1, 0, 0.8) + intensity(),
                         effects=[curve('Intensity', 'square', 0.5, duty_cycle=0.4, phasing_beats=0.05)])

    # Blinders and strobes
    blinders_hit = p.preset('blinders-hit', 'Blinders full', ['blinders'], intensity())
    blinders_rise = p.preset('blinders-rise', 'Blinders rising', ['blinders'], intensity(),
                             effects=[curve('Intensity', 'sawtooth', 16, runMode='cycles', runCycles=1)])
    strobes = p.preset('strobes', 'Strobes fast', ['strobes'], intensity() + strobe(1))
    strobes_blinders = p.preset('strobes-blinders', 'Blinders strobe', ['blinders'], intensity() + strobe(0.7))

    # Lasers: pattern, color, speed
    lasers_fan = p.preset('lasers-fan', 'Lasers green fan', ['lasers'], intensity(), channel_values=laser_look(30, 30, 120))
    lasers_tunnel = p.preset('lasers-tunnel', 'Lasers red tunnel', ['lasers'], intensity(), channel_values=laser_look(70, 100, 200))
    lasers_random = p.preset('lasers-random', 'Lasers changing patterns', ['lasers'], intensity(), channel_values=laser_look(200, 220, 230))
    lasers_sheet = p.preset('lasers-sheet', 'Lasers yellow sheet', ['lasers'], intensity(), channel_values=laser_look(150, 160, 60))

    # Fog
    fog_haze = p.preset('fog-haze', 'Fog light', ['fog'], fog_output(0.35))
    fog_burst = p.preset('fog-burst', 'Fog burst', ['fog'], fog_output(1))

    # Scenes
    sc = p.scene
    s_spots_sweep = sc('spots-sweep', 'Spots sweep', [spots_sweep], '#ddddff', fade_in=2 * bar)
    s_spots_fan = sc('spots-fan', 'Spots fan', [spots_fan], '#ffaa33', fade_in=beat)
    s_spots_ballyhoo = sc('spots-ballyhoo', 'Spots ballyhoo', [spots_ballyhoo], '#ffffff')
    s_spots_up = sc('spots-up', 'Spots flicker up', [spots_up], '#eeeeff')
    s_spots_circle = sc('spots-circle', 'Spots color circles', [spots_color_circle], '#aa33ff')
    s_washes_blue = sc('washes-blue', 'Washes blue', [washes_blue], '#2233ff', fade_in=4 * bar)
    s_washes_amber = sc('washes-amber', 'Washes amber', [washes_amber], '#ff9922', fade_in=beat)
    s_washes_fan = sc('washes-fan', 'Washes fan', [washes_fan], '#cc44ff')
    s_washes_purple = sc('washes-purple', 'Washes purple', [washes_purple], '#6622cc', fade_in=bar, fade_out=beat)
    s_washes_rainbow = sc('washes-rainbow', 'Washes rainbow', [washes_rainbow], '#44ffaa')
    s_washes_warm = sc('washes-warm', 'Washes warm', [washes_warm], '#ffddaa', fade_in=bar, fade_out=4 * bar)
    s_front_blue = sc('front-blue', 'Front blue', [front_blue], '#3355ff', fade_in=8 * bar, dimmer=0.6)
    s_front_amber = sc('front-amber', 'Front amber', [front_amber], '#ffaa44', fade_in=beat)
    s_front_chase = sc('front-chase', 'Front chase', [front_chase], '#ff2266')
    s_front_rainbow = sc('front-rainbow', 'Front rainbow', [front_rainbow], '#ffcc00')
    s_front_outro = sc('front-outro', 'Front amber fading', [front_amber], '#cc8833', fade_out=6 * bar)
    s_floor_kick = sc('floor-kick', 'Floor kick', [floor_kick], '#ff0055')
    s_floor_cyan = sc('floor-cyan', 'Floor cyan kick', [floor_cyan], '#00ccff')
    s_bars_breath = sc('bars-breath', 'Bars breathing', [bars_breath], '#3366ff', fade_in=2 * bar)
    s_bars_amber = sc('bars-amber', 'Bars amber chase', [bars_amber_chase], '#ff8800')
    s_bars_rainbow = sc('bars-rainbow', 'Bars rainbow', [bars_rainbow], '#88ff00')
    s_bars_sunset = sc('bars-sunset', 'Bars sunset', [bars_sunset], '#ff6644', fade_in=bar, fade_out=beat)
    s_bars_white = sc('bars-white', 'Bars white chase', [bars_white_chase], '#ffffff')
    s_bars_kick = sc('bars-kick', 'Bars on the beat', [bars_kick], '#ff00cc')
    s_bars_outro = sc('bars-outro', 'Bars amber breathing', [bars_breath], '#ffaa55', fade_out=4 * bar)
    s_hit = sc('hit', 'Blinder hit', [blinders_hit], '#ffee88', fade_out=bar)
    s_rise = sc('rise', 'Blinder riser', [blinders_rise], '#ffdd66')
    s_strobes = sc('strobes', 'Strobes', [strobes, strobes_blinders], '#ffffaa')
    s_lasers_fan = sc('lasers-fan', 'Lasers green fan', [lasers_fan], '#00ff44')
    s_lasers_tunnel = sc('lasers-tunnel', 'Lasers red tunnel', [lasers_tunnel], '#ff2200')
    s_lasers_random = sc('lasers-random', 'Lasers changing', [lasers_random], '#ffaa00')
    s_lasers_sheet = sc('lasers-sheet', 'Lasers yellow sheet', [lasers_sheet], '#ffff00')
    s_fog_haze = sc('fog-haze', 'Fog light', [fog_haze], '#999999')
    s_fog_burst = sc('fog-burst', 'Fog burst', [fog_burst], '#cccccc')
    s_end = sc('end', 'End white', [front_white, washes_warm, spots_fan], '#f8f8ff', fade_out=5000)
    s_end_hit = sc('end-hit', 'End hit', [blinders_hit], '#ffee88', fade_out=4000)

    t_spots = p.track('Spots')
    t_washes = p.track('Washes')
    t_pars = p.track('Front PARs')
    t_floor = p.track('Floor PARs')
    t_bars = p.track('LED bars')
    t_hits = p.track('Blinders & strobes')
    t_lasers = p.track('Lasers')
    t_fog = p.track('Fog')

    for name, at in (('Intro', 0), ('Verse', 8), ('Chorus', 24), ('Breakdown', 32), ('Build', 40), ('Drop', 48),
                     ('Drop 2', 56), ('Outro', 64), ('End', 72)):
        p.marker(name, at)

    end = 72 * bar + 5000
    place = p.place

    # Intro: haze, blue washes and fronts fading in, the spots sweeping in the second half
    place(t_fog, s_fog_haze, 0, 8)
    place(t_washes, s_washes_blue, 0, 8)
    place(t_pars, s_front_blue, 0, 8)
    place(t_bars, s_bars_breath, 2, 8)
    place(t_spots, s_spots_sweep, 4, 8)
    # Verse: amber
    place(t_spots, s_spots_fan, 8, 24)
    place(t_washes, s_washes_amber, 8, 24)
    place(t_pars, s_front_amber, 8, 24)
    place(t_bars, s_bars_amber, 8, 24)
    place(t_lasers, s_lasers_sheet, 16, 24)
    # Chorus: the hit, the fog, colors chasing, the lasers fanning
    place(t_hits, s_hit, 24, 25)
    place(t_fog, s_fog_burst, 24, 25)
    place(t_spots, s_spots_ballyhoo, 24, 32)
    place(t_washes, s_washes_fan, 24, 32)
    place(t_pars, s_front_chase, 24, 32)
    place(t_bars, s_bars_rainbow, 24, 32)
    place(t_lasers, s_lasers_fan, 24, 32)
    place(t_hits, s_strobes, 31.5, 32)
    # Breakdown: dark and purple, haze
    place(t_washes, s_washes_purple, 32, 40)
    place(t_bars, s_bars_sunset, 32, 40)
    place(t_fog, s_fog_haze, 32, 40)
    # Build: the floor on the kick, bars chasing in white, the spots flickering up, the blinders rising
    place(t_floor, s_floor_cyan, 40, 48)
    place(t_bars, s_bars_white, 40, 48)
    place(t_spots, s_spots_up, 44, 48)
    place(t_washes, s_washes_purple, 40, 44)
    place(t_hits, s_rise, 44, 48)
    place(t_hits, s_strobes, 47, 48)
    # Drop: everything
    place(t_hits, s_hit, 48, 49)
    place(t_fog, s_fog_burst, 48, 50)
    place(t_fog, s_fog_haze, 50, 56)
    place(t_spots, s_spots_circle, 48, 56)
    place(t_spots, s_spots_ballyhoo, 56, 64)
    place(t_washes, s_washes_rainbow, 48, 64)
    place(t_pars, s_front_rainbow, 48, 64)
    place(t_floor, s_floor_kick, 48, 64)
    place(t_bars, s_bars_kick, 48, 64)
    place(t_lasers, s_lasers_tunnel, 48, 56)
    place(t_lasers, s_lasers_random, 56, 64)
    place(t_hits, s_hit, 56, 57)
    place(t_fog, s_fog_burst, 56, 57)
    place(t_fog, s_fog_haze, 57, 64)
    place(t_hits, s_strobes, 63, 64)
    # Outro: warm, fading out
    place(t_washes, s_washes_warm, 64, 72)
    place(t_pars, s_front_outro, 64, 72)
    place(t_bars, s_bars_outro, 64, 72)
    # The last hit
    place(t_pars, s_end, 72, end_millis=end)
    place(t_hits, s_end_hit, 72, end_millis=end)
    place(t_lasers, s_lasers_random, 72, 73)

    return p, 'grand_finale.mp3'


COMPOSITION_XML = '''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<composition>
    <durationMillis>{duration}</durationMillis>
    <fileList>
        <audioFile>
            <active>true</active>
            <durationMillis>{duration}</durationMillis>
            <loop>false</loop>
            <name>{audio}</name>
            <offsetMillis>0</offsetMillis>
            <type>AUDIO</type>
        </audioFile>
    </fileList>
    <name>{name}</name>
</composition>
'''

# The lengths of the music (make_example_audio.py), as the media library reads them from the MP3s
DURATIONS = {'twelve_lights.mp3': 79830, 'neon_drive.mp3': 94041, 'grand_finale.mp3': 144405}

if __name__ == '__main__':
    target = sys.argv[1] if len(sys.argv) > 1 else '.'
    os.makedirs(os.path.join(target, 'designer'), exist_ok=True)
    os.makedirs(os.path.join(target, 'compositions'), exist_ok=True)

    for make in (twelve_lights, neon_drive, grand_finale):
        builder, audio = make()
        duration = DURATIONS[audio]
        project = builder.project(audio, duration)
        with open(os.path.join(target, 'designer', builder.name + '.json'), 'w') as file:
            json.dump(project, file, indent=2)
            file.write('\n')
        with open(os.path.join(target, 'compositions', builder.name + '.xml'), 'w') as file:
            file.write(COMPOSITION_XML.format(duration=duration, audio=audio, name=builder.name))
        print(f'{builder.name}: {len(builder.fixtures)} fixtures on {builder.next_channel} channels, {len(builder.presets)} presets, '
              f'{len(builder.scenes)} scenes, {len(builder.regions)} regions on {len(builder.tracks)} tracks')
