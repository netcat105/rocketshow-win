// A monitor of Windows to show the videos on
export class VideoDisplay {
  id: string = "";
  name: string = "";
  width: number = 0;
  height: number = 0;
  primary: boolean = false;

  constructor(data?: any) {
    if (!data) {
      return;
    }

    this.id = data.id;
    this.name = data.name;
    this.width = data.width;
    this.height = data.height;
    this.primary = data.primary;
  }
}
