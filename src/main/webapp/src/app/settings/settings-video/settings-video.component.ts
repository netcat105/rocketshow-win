import { SettingsService } from './../../services/settings.service';
import { Component, OnInit } from '@angular/core';
import { Settings } from '../../models/settings';
import { VideoDisplay } from '../../models/video-display';
import { forkJoin } from 'rxjs';

@Component({
    selector: 'app-settings-video',
    templateUrl: './settings-video.component.html',
    styleUrls: ['./settings-video.component.scss'],
    standalone: false
})
export class SettingsVideoComponent implements OnInit {

  settings: Settings;
  displayList: VideoDisplay[] = [];

  constructor(
    private settingsService: SettingsService,
  ) { }

  private loadSettings() {
    forkJoin({
      settings: this.settingsService.getSettings(),
      displays: this.settingsService.getVideoDisplayList(),
    }).subscribe(response => {
      this.settings = response.settings;
      this.displayList = response.displays;
    });
  }

  ngOnInit() {
    this.loadSettings();
  }

  // The monitor of the settings, also when it's not connected right now
  getDisplayOptions(): VideoDisplay[] {
    const id = this.settings?.videoDisplay;

    if (id && !this.displayList.some(display => display.id === id)) {
      return [new VideoDisplay({ id: id, name: id }), ...this.displayList];
    }

    return this.displayList;
  }

}
