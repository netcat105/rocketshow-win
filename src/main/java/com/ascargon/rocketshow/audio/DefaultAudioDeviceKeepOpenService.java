package com.ascargon.rocketshow.audio;

import com.ascargon.rocketshow.gstreamer.GstApi;
import com.ascargon.rocketshow.gstreamer.GstPipelineErrors;
import com.ascargon.rocketshow.gstreamer.GstreamerInitService;
import com.ascargon.rocketshow.play.PlayerService;
import com.ascargon.rocketshow.settings.AudioSettingsChangedEvent;
import com.ascargon.rocketshow.settings.SettingsService;
import org.freedesktop.gstreamer.Caps;
import org.freedesktop.gstreamer.Element;
import org.freedesktop.gstreamer.ElementFactory;
import org.freedesktop.gstreamer.Pipeline;
import org.freedesktop.gstreamer.StateChangeReturn;
import org.freedesktop.gstreamer.elements.BaseSink;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps all used audio devices open to avoid plops and cracks when audio starts playing
 */
@Service
public class DefaultAudioDeviceKeepOpenService implements AudioDeviceKeepOpenService {

    private final static Logger logger = LoggerFactory.getLogger(DefaultAudioDeviceKeepOpenService.class);

    private final SettingsService settingsService;
    private final AudioService audioService;
    private final PlayerService playerService;

    // The pipelines keeping the devices open. Kept here, so they're not disposed after they're not used anymore.
    private final List<Pipeline> pipelines = new ArrayList<>();

    // The audio settings changed while a composition played: the devices are opened once nothing plays anymore
    private boolean waitsForNothingPlaying;

    public DefaultAudioDeviceKeepOpenService(
            SettingsService settingsService,
            AudioService audioService,
            PlayerService playerService,

            // import to make sure, Gstreamer is initialized before we use it here
            GstreamerInitService gstreamerInitService
    ) {
        this.settingsService = settingsService;
        this.audioService = audioService;
        this.playerService = playerService;

        this.init();
    }

    public synchronized void init() {
        try {
            openDevices();
        } catch (Exception e) {
            // E.g. GStreamer is missing: the compositions open the devices themselves
            logger.error("Could not keep the audio devices open", e);
        }
    }

    private void openDevices() {
        // Just set the first sink to i
        boolean provideClock = true;

        for (AudioDevice audioDevice : audioService.getAudioDeviceInUseList(settingsService.getSettings())) {
            Pipeline pipeline = new Pipeline();

            Element audiotestsrc = ElementFactory.make("audiotestsrc", "audiotestsrc");
            audiotestsrc.set("wave", 4 /* silence */);
            pipeline.add(audiotestsrc);

            Element audioConvert = ElementFactory.make("audioconvert", "audioconvert");
            pipeline.add(audioConvert);

            Element audioResample = ElementFactory.make("audioresample", "audioresample");
            pipeline.add(audioResample);

            Element capsFilter = ElementFactory.make("capsfilter", "capsfilter");
            Caps caps = GstApi.GST_API.gst_caps_from_string("audio/x-raw,rate=" + settingsService.getSettings().getAudioRate());
            capsFilter.set("caps", caps);
            pipeline.add(capsFilter);

            // Windows mixes the outputs in its own format
            Element sinkConvert = ElementFactory.make("audioconvert", "audiosinkconvert");
            pipeline.add(sinkConvert);

            Element sinkResample = ElementFactory.make("audioresample", "audiosinkresample");
            pipeline.add(sinkResample);

            BaseSink sink = audioService.getGstAudioSink(audioDevice, provideClock);
            pipeline.add(sink);

            audiotestsrc.link(audioConvert);
            audioConvert.link(audioResample);
            audioResample.link(capsFilter);
            capsFilter.link(sinkConvert);
            sinkConvert.link(sinkResample);
            sinkResample.link(sink);

            String key = audioDevice.getKey();
            GstPipelineErrors.onError(pipeline.getBus(), error -> logger.error("Could not keep audio device {} open: {}", key, error));

            // Opens the device right away
            if (pipeline.play() == StateChangeReturn.FAILURE) {
                logger.error("Could not keep audio device {} open", key);
            } else {
                logger.info("Keep audio device {} always open to avoid sound artifacts...", key);
            }

            pipelines.add(pipeline);

            provideClock = false;
        }
    }

    private synchronized void close() {
        for (Pipeline pipeline : pipelines) {
            pipeline.stop();
            pipeline.dispose();
        }

        pipelines.clear();
    }

    // Keep the devices of the changed audio settings open instead, without a restart. All pipelines open with the old
    // settings close first: these and the default composition. A composition playing keeps its devices until it stops,
    // so the devices here are opened once nothing plays.
    @EventListener
    public synchronized void audioSettingsChanged(AudioSettingsChangedEvent event) {
        close();

        try {
            playerService.restartDefaultComposition();
        } catch (Exception e) {
            logger.error("Could not play the default composition again", e);
        }

        if (playerService.isPlayingComposition()) {
            logger.info("The audio settings changed while a composition plays, the audio devices are kept open again after it");
            waitsForNothingPlaying = true;
            return;
        }

        waitsForNothingPlaying = false;
        init();
    }

    // Opens the devices of changed audio settings once the composition, which played when they changed, stopped
    @Scheduled(fixedDelay = 1000)
    public synchronized void openWhenNothingPlays() {
        if (!waitsForNothingPlaying || playerService.isPlayingComposition()) {
            return;
        }

        waitsForNothingPlaying = false;
        init();
    }

}
