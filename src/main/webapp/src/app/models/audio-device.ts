export class AudioDevice {
    id: number = 0;
    // The endpoint ID of Windows, or "default" for the default output of Windows
    key: string = '';
    name: string = '';
    // The most channels the device plays, 0 if unknown
    channels: number = 0;

    constructor(data?: any) {
        if(!data) {
        	return;
        }

        this.id = data.id;
        this.key = data.key;
        this.name = data.name;
        this.channels = data.channels || 0;
    }
}
