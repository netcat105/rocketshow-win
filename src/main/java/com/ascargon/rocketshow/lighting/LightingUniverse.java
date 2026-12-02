package com.ascargon.rocketshow.lighting;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.xml.bind.annotation.XmlRootElement;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@XmlRootElement
@Getter
@Setter
public class LightingUniverse {

    private String uuid = String.valueOf(UUID.randomUUID());
    private String name;

    private DmxProtocol protocol = DmxProtocol.ARTNET;

    // The universe of the protocol: the port-address for Art-Net (0-32767), the universe for sACN (1-63999)
    private Integer universeId;

    // An IP address or host name to send to. Empty: Art-Net is broadcast, sACN goes to the multicast address of the
    // universe.
    private String destination;

    // Of earlier releases, which sent through OLA: only read, to take over the universe
    @Getter(onMethod_ = @JsonIgnore)
    private Integer olaUniverseId;

    // Of earlier releases, the OLA device (e.g. "E1.31 (DMX over ACN) [192.168.1.200]"): only read, to take over the
    // protocol and the destination
    @Getter(onMethod_ = @JsonIgnore)
    private String olaOutputPortDevice;

    // Takes over the universe of an earlier release, which sent through OLA. True when something changed.
    public boolean migrateFromOla() {
        boolean changed = false;

        if (olaUniverseId != null) {
            if (universeId == null) {
                universeId = olaUniverseId;
            }

            olaUniverseId = null;
            changed = true;
        }

        if (olaOutputPortDevice != null) {
            String device = olaOutputPortDevice;

            if (device.contains("E1.31") || device.toLowerCase().contains("sacn")) {
                protocol = DmxProtocol.SACN;
            } else if (device.toLowerCase().replace("-", "").contains("artnet")) {
                protocol = DmxProtocol.ARTNET;
            }

            // The address of a node, e.g. "ArtNet [192.168.1.200]"
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\[(\\d{1,3}(\\.\\d{1,3}){3})]").matcher(device);
            if ((destination == null || destination.isBlank()) && matcher.find()) {
                destination = matcher.group(1);
            }

            olaOutputPortDevice = null;
            changed = true;
        }

        if (protocol == null) {
            protocol = DmxProtocol.ARTNET;
            changed = true;
        }

        return changed;
    }

}
