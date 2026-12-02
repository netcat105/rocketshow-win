import { Subject, of } from "rxjs";

import { SettingsLightingComponent } from "./settings-lighting.component";
import { Settings } from "../../models/settings";
import { LightingUniverse } from "../../models/lighting-universe";

/**
 * The universes of the lighting, which are saved as soon as they change.
 */
describe("Lighting settings", () => {
  let settingsService: any;
  let updates: { list: LightingUniverse[]; answer: Subject<Object> }[];
  let savedUniverses: LightingUniverse[];
  let component: SettingsLightingComponent;

  function universe(name: string, universeId: number, uuid?: string): LightingUniverse {
    const lightingUniverse = new LightingUniverse();
    lightingUniverse.name = name;
    lightingUniverse.universeId = universeId;
    lightingUniverse.uuid = uuid;
    return lightingUniverse;
  }

  beforeEach(() => {
    updates = [];
    savedUniverses = [];

    settingsService = {
      updateLightingUniverses: (list: LightingUniverse[]) => {
        const answer = new Subject<Object>();
        // What the server keeps: the universes as sent, with UUIDs
        updates.push({ list: list.map((u) => ({ ...u })), answer: answer });
        savedUniverses = list.map((u, index) => universe(u.name, u.universeId, u.uuid || "uuid-" + index));
        return answer;
      },
      getSavedSettings: () => {
        const settings = new Settings();
        settings.lightingUniverseList = savedUniverses;
        return of(settings);
      },
    };

    component = new SettingsLightingComponent(settingsService, { currentState: {}, state: new Subject() } as any);
    component.settings = new Settings();
    component.settings.lightingUniverseList = [universe("Stage", 0, "stage")];
  });

  function answer(index: number) {
    updates[index].answer.next({});
    updates[index].answer.complete();
  }

  it("adds a universe with the next number", () => {
    component.addLightingUniverse();

    expect(updates.length).toBe(1);
    expect(updates[0].list.map((u) => u.universeId)).toEqual([0, 1]);
  });

  it("keeps what was changed while an earlier change was saved", () => {
    component.addLightingUniverse();

    // Typed while the new universe is being saved
    component.settings.lightingUniverseList[1].universeId = 7;
    component.updateLightingUniverseList();

    // One after the other, the second with the number typed
    expect(updates.length).toBe(1);
    answer(0);
    expect(updates.length).toBe(2);
    expect(updates[1].list[1].universeId).toBe(7);
    expect(component.settings.lightingUniverseList[1].universeId).toBe(7);
    expect(component.savingLightingUniverses).toBeTrue();

    answer(1);
    expect(component.settings.lightingUniverseList.map((u) => u.universeId)).toEqual([0, 7]);
    expect(component.settings.lightingUniverseList[1].uuid).toBe("uuid-1");
    expect(component.savingLightingUniverses).toBeFalse();
  });

  it("keeps what is typed while the answer arrives", () => {
    component.addLightingUniverse();
    const added = component.settings.lightingUniverseList[1];

    // Typed, but not yet changed (no blur), when the answer arrives
    added.universeId = 7;
    answer(0);

    expect(component.settings.lightingUniverseList[1]).toBe(added);
    expect(added.universeId).toBe(7);
    expect(added.uuid).toBe("uuid-1");
  });

  it("saves the next change after a failed one", () => {
    component.addLightingUniverse();
    updates[0].answer.error("offline");

    component.settings.lightingUniverseList[1].universeId = 3;
    component.updateLightingUniverseList();
    answer(1);

    expect(updates[1].list[1].universeId).toBe(3);
    expect(component.savingLightingUniverses).toBeFalse();
  });
});
