package com.ascargon.rocketshow.video;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

// The monitor the videos show on
class DefaultDisplayServiceTest {

    private static final VideoDisplay LAPTOP = new VideoDisplay("\\\\.\\DISPLAY1", "Monitor 1 (1920 x 1080)", 0, 0, 1920, 1080, true);
    private static final VideoDisplay PROJECTOR = new VideoDisplay("\\\\.\\DISPLAY2", "Monitor 2 (1280 x 720)", 1920, 0, 1280, 720, false);

    @Test
    void showsOnTheMonitorOfTheSettings() {
        assertEquals(PROJECTOR, DefaultDisplayService.chooseDisplay(List.of(LAPTOP, PROJECTOR), "\\\\.\\DISPLAY2"));
    }

    @Test
    void showsOnThePrimaryMonitorWithoutOneInTheSettings() {
        assertEquals(LAPTOP, DefaultDisplayService.chooseDisplay(List.of(PROJECTOR, LAPTOP), null));
        assertEquals(LAPTOP, DefaultDisplayService.chooseDisplay(List.of(PROJECTOR, LAPTOP), ""));
    }

    @Test
    void showsOnThePrimaryMonitorWhenTheOneOfTheSettingsIsGone() {
        // E.g. the projector is not connected today
        assertEquals(LAPTOP, DefaultDisplayService.chooseDisplay(List.of(LAPTOP), "\\\\.\\DISPLAY2"));
    }

    @Test
    void showsNowhereWithoutMonitors() {
        assertNull(DefaultDisplayService.chooseDisplay(List.of(), null));
    }

}
