package com.ascargon.rocketshow.update;

import com.ascargon.rocketshow.RocketShowApplication;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Unmarshaller;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.system.ApplicationHome;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.Date;

@Service
public class DefaultVersionService implements VersionService {

    private final static String VERSION_FILE = "version.xml";

    private final ObjectProvider<BuildProperties> buildProperties;

    public DefaultVersionService(ObjectProvider<BuildProperties> buildProperties) {
        this.buildProperties = buildProperties;
    }

    @Override
    public VersionInfo getCurrentVersionInfo() throws Exception {
        // A version file next to the jar, if there is one. Otherwise the version the jar was built with.
        File file = new File(new ApplicationHome(RocketShowApplication.class).getDir(), VERSION_FILE);

        if (file.exists()) {
            Unmarshaller jaxbUnmarshaller = JAXBContext.newInstance(VersionInfo.class).createUnmarshaller();
            return (VersionInfo) jaxbUnmarshaller.unmarshal(file);
        }

        VersionInfo versionInfo = new VersionInfo();
        BuildProperties properties = buildProperties.getIfAvailable();

        if (properties != null) {
            versionInfo.setVersion(properties.getVersion());

            if (properties.getTime() != null) {
                versionInfo.setDate(Date.from(properties.getTime()));
            }
        }

        return versionInfo;
    }

}
