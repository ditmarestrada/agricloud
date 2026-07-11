import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ParcelaRequest, ParcelaResponse } from '../../shared/models/parcela.model';

@Injectable({ providedIn: 'root' })
export class ParcelService {
  private readonly http = inject(HttpClient);

  private base(fincaId: string): string {
    return `${environment.apiUrl}/farms/${fincaId}/parcelas`;
  }

  list(fincaId: string): Observable<ParcelaResponse[]> {
    return this.http.get<ParcelaResponse[]>(this.base(fincaId));
  }

  getById(fincaId: string, parcelaId: string): Observable<ParcelaResponse> {
    return this.http.get<ParcelaResponse>(`${this.base(fincaId)}/${parcelaId}`);
  }

  create(fincaId: string, payload: ParcelaRequest): Observable<ParcelaResponse> {
    return this.http.post<ParcelaResponse>(this.base(fincaId), payload);
  }

  update(fincaId: string, parcelaId: string, payload: ParcelaRequest): Observable<ParcelaResponse> {
    return this.http.put<ParcelaResponse>(`${this.base(fincaId)}/${parcelaId}`, payload);
  }

  delete(fincaId: string, parcelaId: string): Observable<void> {
    return this.http.delete<void>(`${this.base(fincaId)}/${parcelaId}`);
  }
}
