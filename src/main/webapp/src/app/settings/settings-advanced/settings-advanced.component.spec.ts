import { SettingsAdvancedComponent } from "./settings-advanced.component";
import { HealthDialogComponent } from "../health-dialog/health-dialog.component";

/**
 * The advanced settings: the health of the unit, which only reads.
 */
describe("Advanced settings", () => {
  let modalService: jasmine.SpyObj<any>;
  let advanced: SettingsAdvancedComponent;

  beforeEach(() => {
    modalService = jasmine.createSpyObj("BsModalService", ["show"]);
    advanced = new SettingsAdvancedComponent(undefined, undefined, modalService);
  });

  it("shows the health in a dialog, without a warning", () => {
    advanced.showHealth();

    expect(modalService.show).toHaveBeenCalledOnceWith(HealthDialogComponent, jasmine.anything());
  });
});
