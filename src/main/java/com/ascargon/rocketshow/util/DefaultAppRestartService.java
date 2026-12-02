package com.ascargon.rocketshow.util;

import com.ascargon.rocketshow.RocketShowApplication;
import org.springframework.stereotype.Service;

@Service
public class DefaultAppRestartService implements AppRestartService {

    @Override
    public void restart() {
        RocketShowApplication.restart();
    }

}
