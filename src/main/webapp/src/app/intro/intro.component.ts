import { Component, ElementRef, OnInit, ViewChild } from '@angular/core';
import { SettingsService } from '../services/settings.service';
import { TranslateService } from '@ngx-translate/core';
import { AuthService } from '../services/auth.service';
import { Router } from '@angular/router';
import { ToastGeneralErrorService } from '../services/toast-general-error.service';

@Component({
  selector: 'app-intro',
  templateUrl: './intro.component.html',
  styleUrls: ['./intro.component.scss'],
  standalone: false
})
export class IntroComponent {

  currentStep = 1;
  maxStep = 1;
  language: string = 'en';
  deviceName: string = '';
  adminPassword1: string = '';
  adminPassword2: string = '';
  passwordsDontMatch: boolean = false;

  loading: boolean = false;

  constructor(
    public settingsService: SettingsService,
    private translateService: TranslateService,
    private authService: AuthService,
    private router: Router,
    private toastGeneralErrorService: ToastGeneralErrorService
  ) {
  }

  switchLanguage(language: string) {
    this.language = language;
    this.translateService.use(language);
  }

  validatePassword() {
    this.passwordsDontMatch = false;

    if (this.adminPassword1 === this.adminPassword2) {
      return;
    }

    this.passwordsDontMatch = true;
  }

  // The admin password is the last step
  finishAdminPw() {
    this.validatePassword();
    if (this.passwordsDontMatch) {
      return;
    }
    this.finish();
  }

  finish() {
    this.loading = true;

    this.translateService.get('intro.default-unit-name').subscribe((result) => {
      if (!this.deviceName) {
        this.deviceName = result;
      }

      this.authService.setup(
        this.language,
        this.deviceName,
        this.adminPassword1
      ).subscribe({
        next: () => {
          this.authService.init().subscribe(() => {
            this.settingsService.settingsChanged.next();

            window.location.replace(window.location.origin);
          });
        },
        error: (err) => {
          this.toastGeneralErrorService.show(err);
          this.loading = false;
        }
      });
    });
  }

  nextStep(): void {
    if (this.currentStep < 3) {
      this.currentStep++;
      this.maxStep = this.currentStep;
    }
  }

  prevStep(): void {
    if (this.currentStep > 1) {
      this.currentStep--;
    }
  }

  goToStep(step: number): void {
    if (step >= 1 && step <= 3 && step <= this.maxStep) {
      this.currentStep = step;
    }
  }

}