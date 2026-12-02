package com.ascargon.rocketshow.settings;

import jakarta.xml.bind.annotation.XmlRootElement;

@XmlRootElement
public class Capabilities {

    private boolean gstreamer = true;

    public boolean isGstreamer() {
        return gstreamer;
    }

    public void setGstreamer(boolean gstreamer) {
        this.gstreamer = gstreamer;
    }

}
