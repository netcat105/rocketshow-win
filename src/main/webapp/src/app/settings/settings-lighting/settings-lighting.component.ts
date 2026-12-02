import { forkJoin } from "rxjs";
import { Settings } from "../../models/settings";
import { SettingsService } from "../../services/settings.service";
import { Component, OnInit } from "@angular/core";
import { finalize } from "rxjs/operators";
import { AuthService } from "../../services/auth.service";
import { DmxProtocol, LightingUniverse } from "../../models/lighting-universe";
import { DmxNetworkInterface } from "../../models/dmx-network-interface";

@Component({
  selector: "app-settings-lighting",
  templateUrl: "./settings-lighting.component.html",
  styleUrls: ["./settings-lighting.component.scss"],
  standalone: false
})
export class SettingsLightingComponent implements OnInit {
  settings: Settings;
  networkInterfaceList: DmxNetworkInterface[] = [];
  loading: boolean = true;
  savingLightingUniverses: boolean = false;
  lightingUniverseSortableOptions = {
    onUpdate: () => this.updateLightingUniverseList(),
  };

  constructor(
    private settingsService: SettingsService,
    private authService: AuthService
  ) {
  }

  private loadSettings() {
    if (!this.authService.currentState?.authenticated) {
      return;
    }

    this.loading = true;

    forkJoin({
      settings: this.settingsService.getSettings(),
      networkInterfaces: this.settingsService.getNetworkInterfaceList(),
    })
      .pipe(
        finalize(() => {
          this.loading = false;
        })
      )
      .subscribe((response) => {
        this.settings = response.settings;
        this.networkInterfaceList = response.networkInterfaces;
      });
  }

  ngOnInit() {
    this.loadSettings();

    this.authService.state.subscribe((state) => {
      if (state.authenticated) {
        this.loadSettings();
      }
    });
  }

  updateLightingUniverseList() {
    this.savingLightingUniverses = true;
    this.settingsService
      .updateLightingUniverses(this.settings.lightingUniverseList)
      .pipe(
        finalize(() => {
          this.savingLightingUniverses = false;
        })
      )
      .subscribe(() => {
        this.settingsService.getSavedSettings().subscribe((savedSettings) => {
          // Only take over the saved universes (e.g. with new UUIDs). Replacing
          // the whole settings would discard unsaved changes in the other tabs.
          this.settings.lightingUniverseList = savedSettings.lightingUniverseList;
        });
      });
  }

  addLightingUniverse() {
    let lightingUniverse = new LightingUniverse();
    lightingUniverse.name =
      "Universe " + (this.settings.lightingUniverseList.length + 1);
    lightingUniverse.universeId = this.getNextUniverseId();

    this.settings.lightingUniverseList.push(lightingUniverse);
    this.updateLightingUniverseList();
  }

  removeLightingUniverse(index: number) {
    this.settings.lightingUniverseList.splice(index, 1);
    this.updateLightingUniverseList();
  }

  updateLightingUniverseProtocol(lightingUniverse: LightingUniverse, protocol: DmxProtocol) {
    lightingUniverse.protocol = protocol;

    // sACN has no universe 0
    if (protocol === "SACN" && !(lightingUniverse.universeId >= 1)) {
      lightingUniverse.universeId = 1;
    }

    this.updateLightingUniverseList();
  }

  getMinUniverseId(lightingUniverse: LightingUniverse): number {
    return lightingUniverse.protocol === "SACN" ? 1 : 0;
  }

  getMaxUniverseId(lightingUniverse: LightingUniverse): number {
    return lightingUniverse.protocol === "SACN" ? 63999 : 32767;
  }

  private getNextUniverseId(): number {
    let highestUniverseId = 0;

    for (let lightingUniverse of this.settings.lightingUniverseList) {
      if (lightingUniverse.universeId > highestUniverseId) {
        highestUniverseId = lightingUniverse.universeId;
      }
    }

    return highestUniverseId + 1;
  }

  // The adapter of the settings, also when it's not connected right now
  getNetworkInterfaceOptions(): DmxNetworkInterface[] {
    const address = this.settings?.dmxNetworkInterfaceAddress;

    if (address && !this.networkInterfaceList.some((networkInterface) => networkInterface.address === address)) {
      return [new DmxNetworkInterface({ name: "?", address: address }), ...this.networkInterfaceList];
    }

    return this.networkInterfaceList;
  }
}
