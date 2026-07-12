import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  HourlyAggregateHistoryDto,
  ParcelaSummaryDto,
} from '../../shared/models/telemetry.model';

@Injectable({ providedIn: 'root' })
export class TelemetryService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/telemetry`;

  /** Última lectura por sensor + resumen del día — la llamada clave para dashboards */
  getParcelaSummary(parcelaId: string): Observable<ParcelaSummaryDto> {
    return this.http.get<ParcelaSummaryDto>(`${this.baseUrl}/parcela/${parcelaId}/summary`);
  }

  /** Serie histórica horaria para graficar — requiere tipoSensor y rango de fechas */
  getHourlyAggregates(
    parcelaId: string,
    tipoSensor: string,
    desde: Date,
    hasta: Date,
  ): Observable<HourlyAggregateHistoryDto> {
    const params = new HttpParams()
      .set('tipoSensor', tipoSensor)
      .set('desde', desde.toISOString())
      .set('hasta', hasta.toISOString());
    return this.http.get<HourlyAggregateHistoryDto>(
      `${this.baseUrl}/parcela/${parcelaId}/hourly`,
      { params },
    );
  }
}
