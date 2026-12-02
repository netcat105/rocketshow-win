package com.ascargon.rocketshow.util;

import org.springframework.stereotype.Service;


@Service
public class DefaultOperatingSystemInformationService implements OperatingSystemInformationService {

    private final OperatingSystemInformation operatingSystemInformation = new OperatingSystemInformation();

    public DefaultOperatingSystemInformationService() {
        String operatingSystem = System.getProperty("os.name").toLowerCase();
        String architectureType = System.getProperty("sun.arch.data.model").toLowerCase();

        if (operatingSystem.contains("windows")) {
            operatingSystemInformation.setType(OperatingSystemInformation.Type.WINDOWS);
        } else if (operatingSystem.contains("mac os x")) {
            operatingSystemInformation.setType(OperatingSystemInformation.Type.OS_X);
        } else if (operatingSystem.contains("linux")) {
            operatingSystemInformation.setType(OperatingSystemInformation.Type.LINUX);
        } else if (operatingSystem.contains("hp-ux")) {
            operatingSystemInformation.setType(OperatingSystemInformation.Type.HP_UNIX);
        } else if (operatingSystem.contains("hpux")) {
            operatingSystemInformation.setType(OperatingSystemInformation.Type.HP_UNIX);
        } else if (operatingSystem.contains("solaris")) {
            operatingSystemInformation.setType(OperatingSystemInformation.Type.SOLARIs);
        } else if (operatingSystem.contains("sunos")) {
            operatingSystemInformation.setType(OperatingSystemInformation.Type.SUN_OS);
        }

        if (architectureType.equals("32")) {
            operatingSystemInformation.setArchitectureType(OperatingSystemInformation.ArchitectureType.T32);
        } else if (architectureType.equals("64")) {
            operatingSystemInformation.setArchitectureType(OperatingSystemInformation.ArchitectureType.T64);
        }
    }

    @Override
    public OperatingSystemInformation getOperatingSystemInformation() {
        return operatingSystemInformation;
    }

}
