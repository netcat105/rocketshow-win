package com.ascargon.rocketshow.lighting;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// A network adapter of this computer, to send the lighting from
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DmxNetworkInterface {

    private String name;
    private String address;

}
