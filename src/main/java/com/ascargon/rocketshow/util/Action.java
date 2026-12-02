package com.ascargon.rocketshow.util;

import com.ascargon.rocketshow.api.ActionHttp;
import com.ascargon.rocketshow.lighting.ActionLighting;
import com.ascargon.rocketshow.lighting.designer.ActionScene;
import com.ascargon.rocketshow.lighting.designer.ActionTempo;
import com.ascargon.rocketshow.midi.ActionMidi;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementWrapper;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.WRAPPER_OBJECT)
@JsonSubTypes({
        @JsonSubTypes.Type(value = ActionNull.class, name = "actionNull"),
        @JsonSubTypes.Type(value = ActionTransport.class, name = "actionTransport"),
        @JsonSubTypes.Type(value = ActionMidi.class, name = "actionMidi"),
        @JsonSubTypes.Type(value = ActionLighting.class, name = "actionLighting"),
        @JsonSubTypes.Type(value = ActionHttp.class, name = "actionHttp"),
        @JsonSubTypes.Type(value = ActionScene.class, name = "actionScene"),
        @JsonSubTypes.Type(value = ActionTempo.class, name = "actionTempo")
})
public abstract class Action {

    // Actions to be executed (e.g. by MIDI control or Raspberry GPIO events)
    public enum ActionType {
        NULL,
        TRANSPORT,
        MIDI,
        LIGHTING,
        HTTP,
        SCENE,
        TEMPO
    }

    // Execute this action on remote devices
    private List<String> remoteDeviceNames = new ArrayList<>();

    // Execute this action locally?
    @Getter
    @Setter
    private boolean executeLocally = true;

    @XmlElement(name = "remoteDevice")
    @XmlElementWrapper(name = "remoteDeviceList")
    @SuppressWarnings("WeakerAccess")
    public List<String> getRemoteDeviceNames() {
        return remoteDeviceNames;
    }

    @SuppressWarnings("unused")
    public void setRemoteDeviceNames(List<String> remoteDeviceNames) {
        this.remoteDeviceNames = remoteDeviceNames;
    }

    public abstract ActionType getType();

}
