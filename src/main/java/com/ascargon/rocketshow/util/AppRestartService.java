package com.ascargon.rocketshow.util;

/**
 * Restarts Rocket Show itself, e.g. after a backup was restored. Not the computer.
 */
public interface AppRestartService {

    void restart() throws Exception;

}
