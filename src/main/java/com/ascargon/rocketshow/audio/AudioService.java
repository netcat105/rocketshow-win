package com.ascargon.rocketshow.audio;

import com.ascargon.rocketshow.settings.Settings;
import org.freedesktop.gstreamer.elements.BaseSink;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public interface AudioService {

    // The audio outputs of Windows, the default one first
    List<AudioDevice> getAudioDevices();

    int getMaxAvailableSinkChannels();

    // A name of the device, which GStreamer takes in the names of the elements
    String getAudioDeviceElementName(AudioDevice audioDevice);

    BaseSink getGstAudioSink(AudioDevice audioDevice, boolean provideClock);

    int getChannelCountByAudioDevice(Settings settings, AudioDevice audioDevice);

    List<AudioDevice> getAudioDeviceInUseList(Settings settings);

}
