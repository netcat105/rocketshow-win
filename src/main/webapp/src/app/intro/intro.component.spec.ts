import { IntroComponent } from "./intro.component";

/**
 * The admin password in the setup: both entries have to match before the setup finishes.
 */
describe("Setup of the admin password", () => {
  // The rules only, without the dependencies of the component
  function setup(password1: string, password2: string): IntroComponent {
    const intro = Object.create(IntroComponent.prototype) as IntroComponent;
    intro.adminPassword1 = password1;
    intro.adminPassword2 = password2;
    intro.passwordsDontMatch = false;
    return intro;
  }

  it("refuses two different passwords", () => {
    const intro = setup("secret-1", "secret-2");

    intro.validatePassword();

    expect(intro.passwordsDontMatch).toBeTrue();
  });

  it("accepts the same password twice", () => {
    const intro = setup("secret", "secret");

    intro.validatePassword();

    expect(intro.passwordsDontMatch).toBeFalse();
  });
});
