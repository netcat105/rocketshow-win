// A network adapter of the computer, to send the lighting from
export class DmxNetworkInterface {
  name: string = "";
  address: string = "";

  constructor(data?: any) {
    if (!data) {
      return;
    }

    this.name = data.name;
    this.address = data.address;
  }
}
