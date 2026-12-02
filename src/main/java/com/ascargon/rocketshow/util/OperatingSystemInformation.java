package com.ascargon.rocketshow.util;

import jakarta.xml.bind.annotation.XmlRootElement;

@XmlRootElement
public class OperatingSystemInformation {

    public enum Type {
        UNKNOWN, WINDOWS, OS_X, LINUX, HP_UNIX, SOLARIs, SUN_OS
    }

    public enum ArchitectureType {
        UNKNOWN, T32, T64
    }

    private Type type = Type.UNKNOWN;
    private ArchitectureType architectureType = ArchitectureType.UNKNOWN;

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public ArchitectureType getArchitectureType() {
        return architectureType;
    }

    public void setArchitectureType(ArchitectureType architectureType) {
        this.architectureType = architectureType;
    }

}
