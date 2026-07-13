import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  AlertThresholdRequest,
  AlertThresholdResponse,
} from '../../shared/models/alert-threshold.model';

@Injectable({ providedIn: 'root' })
export class AlertThresholdService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/alerts/thresholds`;

  getByDevice(deviceId: string): Observable<AlertThresholdResponse> {
    return this.http.get<AlertThresholdResponse>(`${this.baseUrl}/device/${deviceId}`);
  }

  /** Upsert — el backend decide si crea o actualiza según si ya existe para ese deviceId+tipoSensor */
  createOrUpdate(payload: AlertThresholdRequest): Observable<AlertThresholdResponse> {
    return this.http.post<AlertThresholdResponse>(this.baseUrl, payload);
  }

  delete(thresholdId: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${thresholdId}`);
  }
}
