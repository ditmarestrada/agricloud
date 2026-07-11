import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { FincaRequest, FincaResponse } from '../../shared/models/finca.model';

@Injectable({ providedIn: 'root' })
export class FarmService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/farms`;

  list(): Observable<FincaResponse[]> {
    return this.http.get<FincaResponse[]>(this.baseUrl);
  }

  getById(fincaId: string): Observable<FincaResponse> {
    return this.http.get<FincaResponse>(`${this.baseUrl}/${fincaId}`);
  }

  create(payload: FincaRequest): Observable<FincaResponse> {
    return this.http.post<FincaResponse>(this.baseUrl, payload);
  }

  update(fincaId: string, payload: FincaRequest): Observable<FincaResponse> {
    return this.http.put<FincaResponse>(`${this.baseUrl}/${fincaId}`, payload);
  }

  delete(fincaId: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${fincaId}`);
  }
}
