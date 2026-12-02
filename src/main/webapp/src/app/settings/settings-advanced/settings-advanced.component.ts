import { Component, OnInit, OnDestroy } from "@angular/core";
import { SettingsService } from "../../services/settings.service";
import { Settings } from "../../models/settings";
import { saveAs } from "file-saver/FileSaver";
import { HttpClient } from "@angular/common/http";
import { finalize, map } from "rxjs/operators";
import { Subscription } from "rxjs";
import { BsModalService } from "ngx-bootstrap/modal";
import { HealthDialogComponent } from "../health-dialog/health-dialog.component";

@Component({
    selector: "app-settings-advanced",
    templateUrl: "./settings-advanced.component.html",
    styleUrls: ["./settings-advanced.component.scss"],
    standalone: false
})
export class SettingsAdvancedComponent implements OnInit, OnDestroy {
  private settingsChangedSubscription: Subscription;

  settings: Settings;
  downloadLogsLoading: boolean = false;

  loggingLevelList: string[] = [];

  constructor(
    private settingsService: SettingsService,
    private http: HttpClient,
    private modalService: BsModalService
  ) {
    this.loggingLevelList.push("INFO");
    this.loggingLevelList.push("DEBUG");
    this.loggingLevelList.push("TRACE");
  }

  private loadSettings() {
    this.settingsService
      .getSettings()
      .pipe(
        map((result) => {
          this.settings = result;
        })
      )
      .subscribe();
  }

  ngOnInit() {
    this.loadSettings();

    this.settingsChangedSubscription =
      this.settingsService.settingsChanged.subscribe(() => {
        this.loadSettings();
      });
  }

  ngOnDestroy() {
    this.settingsChangedSubscription.unsubscribe();
  }

  private downloadFile(blob: Blob) {
    saveAs(blob, "logs.zip");
  }

  downloadLogs() {
    if (this.downloadLogsLoading) {
      return;
    }

    this.downloadLogsLoading = true;

    this.http
      .get("system/download-logs", { responseType: "blob" })
      .pipe(
        finalize(() => {
          this.downloadLogsLoading = false;
        })
      )
      .subscribe((blob) => {
        this.downloadFile(blob);
      });
  }

  // Only reads, so no warning
  showHealth() {
    this.modalService.show(HealthDialogComponent, {
      keyboard: true,
      class: "modal-lg",
    });
  }
}
