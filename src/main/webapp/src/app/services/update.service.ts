import { HttpClient } from "@angular/common/http";
import { Observable } from "rxjs";
import { map } from "rxjs/operators";
import { Injectable } from "@angular/core";
import { Version } from "../models/version";

@Injectable()
export class UpdateService {
  constructor(
    private http: HttpClient
  ) { }

  // Get the version of the device
  getCurrentVersion(): Observable<Version> {
    return this.http.get("system/current-version").pipe(
      map((response) => {
        return new Version(response);
      })
    );
  }

}
