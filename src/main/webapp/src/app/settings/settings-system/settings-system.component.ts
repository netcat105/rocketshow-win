import { HttpClient } from "@angular/common/http";
import { BsModalService } from "ngx-bootstrap/modal";
import { UpdateService } from "./../../services/update.service";
import { Settings } from "./../../models/settings";
import { Component, OnInit, OnDestroy } from "@angular/core";
import { SettingsService } from "../../services/settings.service";
import { CompositionService } from "../../services/composition.service";
import { Composition } from "../../models/composition";
import { Version } from "../../models/version";
import { catchError, finalize, map } from "rxjs/operators";
import { Subscription } from "rxjs";
import { BackupRestoreDialogComponent } from "../backup-restore-dialog/backup-restore-dialog.component";
import { saveAs } from "file-saver/FileSaver";
import { WaitDialogService } from "../../services/wait-dialog.service";
import { ToastGeneralErrorService } from "../../services/toast-general-error.service";

@Component({
    selector: "app-settings-system",
    templateUrl: "./settings-system.component.html",
    styleUrls: ["./settings-system.component.scss"],
    standalone: false
})
export class SettingsSystemComponent implements OnInit, OnDestroy {
  private settingsChangedSubscription: Subscription;

  selectUndefinedOptionValue: any = undefined;

  settings: Settings;
  compositions: Composition[];
  currentVersion: Version;

  constructor(
    public settingsService: SettingsService,
    private http: HttpClient,
    private compositionService: CompositionService,
    private updateService: UpdateService,
    private modalService: BsModalService,
    private waitDialogService: WaitDialogService,
    private toastGeneralErrorService: ToastGeneralErrorService,
  ) {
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

    this.compositionService
      .getCompositions(true)
      .subscribe((compositions: Composition[]) => {
        this.compositions = compositions;
      });

    this.updateService.getCurrentVersion().subscribe((version: Version) => {
      this.currentVersion = version;
    });
  }

  ngOnDestroy() {
    this.settingsChangedSubscription.unsubscribe();
  }

  switchLanguage(language: string) {
    this.settings.language = language;
  }

  private getCurrentDateString(): string {
    const today: Date = new Date();
    const year: number = today.getFullYear();
    const month: string = String(today.getMonth() + 1).padStart(2, "0");
    const day: string = String(today.getDate()).padStart(2, "0");

    return `${year}-${month}-${day}`;
  }

  private downloadFile(blob: Blob) {
    saveAs(blob, "rocket-show-backup-" + this.getCurrentDateString() + ".tar.gz");
  }

  backupCreate() {
    this.waitDialogService.show("settings.backup.wait-create");
    this.http
      .get("system/create-backup", { responseType: "blob" })
      .pipe(
        catchError((err) => {
          return this.toastGeneralErrorService.show(err);
        }),
        finalize(() => {
          this.waitDialogService.hide();
        })
      )
      .subscribe((blob: any) => {
        this.downloadFile(blob);
      });
  }

  backupRestore() {
    this.modalService.show(BackupRestoreDialogComponent, {
      keyboard: false,
      ignoreBackdropClick: true,
      class: "",
    });
  }
}
