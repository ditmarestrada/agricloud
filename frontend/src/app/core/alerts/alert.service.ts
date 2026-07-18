import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AlertResponse, EstadoAlerta, Severidad } from '../../shared/models/alerta.model';
import { SpringPage } from '../../shared/models/spring-page.model';

export interface AlertFilters {
  deviceId?: string;
  parcelaId?: string;
  fincaId?: string;
  severidad?: Severidad;
  estado?: EstadoAlerta;
  desde?: string;
  hasta?: string;
  page?: number;
  size?: number;
}

@Injectable({ providedIn: 'root' })
export class AlertService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/alerts`;

  list(filters: AlertFilters): Observable<SpringPage<AlertResponse>> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(filters)) {
      if (value !== undefined && value !== null) {
        params = params.set(key, String(value));
      }
    }
    return this.http.get<SpringPage<AlertResponse>>(this.baseUrl, { params });
  }

  getById(id: string): Observable<AlertResponse> {
    return this.http.get<AlertResponse>(`${this.baseUrl}/${id}`);
  }

  resolve(id: string): Observable<AlertResponse> {
    return this.http.put<AlertResponse>(`${this.baseUrl}/${id}/resolve`, {});
  }

  ignore(id: string): Observable<AlertResponse> {
    return this.http.put<AlertResponse>(`${this.baseUrl}/${id}/ignore`, {});
  }
}
