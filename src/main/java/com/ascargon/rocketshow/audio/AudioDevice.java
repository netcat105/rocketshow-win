package com.ascargon.rocketshow.audio;

import jakarta.xml.bind.annotation.XmlRootElement;
import lombok.Getter;
import lombok.Setter;

import java.util.Objects;

@XmlRootElement
@Getter
@Setter
public class AudioDevice {

    // The key of the default output of Windows, which follows the device chosen in Windows
    public static final String DEFAULT_KEY = "default";

    // Derived from the key, so it stays the same after a restart
    private int id;

    // The endpoint ID of Windows (WASAPI), or DEFAULT_KEY
    private String key;

    private String name;

    // The most channels the device plays, 0 if unknown
    private int channels;

    // The device of a key
    public static int getIdOfKey(String key) {
        return DEFAULT_KEY.equals(key) ? 0 : (key.hashCode() & 0x7FFFFFFF) % 1_000_000_000 + 1;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AudioDevice that = (AudioDevice) o;
        return id == that.id &&
                Objects.equals(key, that.key) &&
                Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, key, name);
    }

}
