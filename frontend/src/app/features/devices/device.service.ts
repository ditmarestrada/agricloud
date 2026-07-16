import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  DispositivoRequest,
  DispositivoResponse,
  DispositivoUpdateRequest,
  EstadoDispositivo,
  EstadoRequest,
  UmbralRequest,
} from '../../shared/models/dispositivo.model';

export interface DeviceFilters {
  parcelaId?: string;
  fincaId?: string;
  tipo?: string;
  estado?: string;
}

@Injectable({ providedIn: 'root' })
export class DeviceService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/devices`;

  list(filters: DeviceFilters = {}): Observable<DispositivoResponse[]> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(filters)) {
      if (value) params = params.set(key, value);
    }
    return this.http.get<DispositivoResponse[]>(this.baseUrl, { params });
  }

  listByParcela(parcelaId: string): Observable<DispositivoResponse[]> {
    return this.http.get<DispositivoResponse[]>(`${this.baseUrl}/parcela/${parcelaId}`);
  }

  getById(deviceId: string): Observable<DispositivoResponse> {
    return this.http.get<DispositivoResponse>(`${this.baseUrl}/${deviceId}`);
  }

  create(payload: DispositivoRequest): Observable<DispositivoResponse> {
    return this.http.post<DispositivoResponse>(this.baseUrl, payload);
  }

  update(deviceId: string, payload: DispositivoUpdateRequest): Observable<DispositivoResponse> {
    return this.http.put<DispositivoResponse>(`${this.baseUrl}/${deviceId}`, payload);
  }

  updateEstado(deviceId: string, estado: EstadoDispositivo): Observable<DispositivoResponse> {
    const payload: EstadoRequest = { estado };
    return this.http.patch<DispositivoResponse>(`${this.baseUrl}/${deviceId}/estado`, payload);
  }

  updateUmbrales(deviceId: string, payload: UmbralRequest): Observable<DispositivoResponse> {
    return this.http.patch<DispositivoResponse>(`${this.baseUrl}/${deviceId}/umbrales`, payload);
  }

  delete(deviceId: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${deviceId}`);
  }
}
