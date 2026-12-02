package com.ascargon.rocketshow.api;

import com.ascargon.rocketshow.video.DisplayService;
import com.ascargon.rocketshow.video.VideoDisplay;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController()
@RequestMapping("${spring.data.rest.base-path}/video")
@CrossOrigin
public class VideoController {

    private final ControllerService controllerService;
    private final DisplayService displayService;

    public VideoController(ControllerService controllerService, DisplayService displayService) {
        this.controllerService = controllerService;
        this.displayService = displayService;
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception exception) {
        return controllerService.handleException(exception);
    }

    // The monitors to show the videos on
    @GetMapping("displays")
    public List<VideoDisplay> getDisplays() {
        return displayService.getDisplays();
    }

}
