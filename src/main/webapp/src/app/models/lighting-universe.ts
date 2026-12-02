export type DmxProtocol = "ARTNET" | "SACN";

export class LightingUniverse {
  uuid: string;
  name: string = "";
  protocol: DmxProtocol = "ARTNET";
  // The Art-Net port-address (0-32767) or the sACN universe (1-63999)
  universeId: number = 1;
  // An IP address or host name. Empty: Art-Net broadcast, sACN multicast.
  destination: string = "";

  constructor(data?: any) {
    if (!data) {
      return;
    }

    this.uuid = data.uuid;
    this.name = data.name;
    this.protocol = data.protocol || "ARTNET";
    this.universeId = data.universeId;
    this.destination = data.destination || "";
  }
}
