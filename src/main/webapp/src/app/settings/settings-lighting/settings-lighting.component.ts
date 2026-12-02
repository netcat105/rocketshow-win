import { defer, forkJoin, of, Subject } from "rxjs";
import { Settings } from "../../models/settings";
import { SettingsService } from "../../services/settings.service";
import { Component, OnInit } from "@angular/core";
import { catchError, concatMap, finalize } from "rxjs/operators";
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

  // One update of the universes after the other, each with the universes as they are by then. Only the answer to the
  // last one is taken over: an earlier one would undo what was changed meanwhile (e.g. typing the number of a universe
  // just added).
  private lightingUniverseUpdates = new Subject<void>();
  private pendingLightingUniverseUpdates = 0;

  constructor(
    private settingsService: SettingsService,
    private authService: AuthService
  ) {
    this.lightingUniverseUpdates
      .pipe(
        concatMap(() =>
          defer(() => this.settingsService.updateLightingUniverses(this.settings.lightingUniverseList)).pipe(
            concatMap(() => this.settingsService.getSavedSettings()),
            catchError(() => of(null))
          )
        )
      )
      .subscribe((savedSettings) => {
        this.pendingLightingUniverseUpdates--;

        if (this.pendingLightingUniverseUpdates > 0) {
          return;
        }

        this.savingLightingUniverses = false;

        if (savedSettings) {
          this.takeOverSavedUniverses(savedSettings.lightingUniverseList);
        }
      });
  }

  // Only the saved universes, not the whole settings, which would discard unsaved changes in the other tabs. Of
  // universes still in the list, only the UUIDs new ones got: replacing them would lose what is typed into them while
  // the answer arrives (the next change saves that again).
  private takeOverSavedUniverses(savedUniverses: LightingUniverse[]) {
    const universes = this.settings.lightingUniverseList;

    if (savedUniverses.length !== universes.length) {
      this.settings.lightingUniverseList = savedUniverses;
      return;
    }

    savedUniverses.forEach((savedUniverse, index) => {
      if (!universes[index].uuid) {
        universes[index].uuid = savedUniverse.uuid;
      }
    });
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
    this.pendingLightingUniverseUpdates++;
    this.lightingUniverseUpdates.next();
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
