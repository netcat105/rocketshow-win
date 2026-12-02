
export class HealthStatus {
  healthStatusSeverity: string;
  freeDiskSpacePercentage: number;
  freeMemory: number;
  recentErrorRate: number;
  softwareVersion: string;
  softwareDate: string;
  reasons: string[] = [];

  constructor(data?: any) {
    if (!data) {
      return;
    }

    this.healthStatusSeverity = data.healthStatusSeverity;
    this.freeDiskSpacePercentage = data.freeDiskSpacePercentage;
    this.freeMemory = data.freeMemory;
    this.recentErrorRate = data.recentErrorRate;
    this.softwareVersion = data.softwareVersion;
    this.softwareDate = data.softwareDate;
    this.reasons = data.reasons || [];
  }
}
