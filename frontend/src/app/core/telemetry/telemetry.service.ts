import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, of } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  HourlyAggregateHistoryDto,
  ParcelaSummaryDto,
  AlertEdgeDto,
  DailySummaryDto,
} from '../../shared/models/telemetry.model';
import { SpringPage } from '../../shared/models/spring-page.model';

@Injectable({ providedIn: 'root' })
export class TelemetryService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/telemetry`;

  /** Última lectura por sensor + resumen del día — la llamada clave para dashboards */
  getParcelaSummary(parcelaId: string): Observable<ParcelaSummaryDto> {
    return this.http.get<ParcelaSummaryDto>(`${this.baseUrl}/parcela/${parcelaId}/summary`);
  }

  /** Último resumen diario de la parcela. El backend devuelve 404 si todavía no hay ninguno. */
  getLatestDailySummary(parcelaId: string): Observable<DailySummaryDto | null> {
    return this.http
      .get<DailySummaryDto>(`${this.baseUrl}/parcela/${parcelaId}/daily/latest`)
      .pipe(catchError(() => of(null)));
  }

  /**
   * Histórico paginado de resúmenes diarios — a diferencia de `getHourlyAggregates`,
   * este SÍ pagina en el backend (page/size van directo al `GetDailySummaryQuery`).
   * `desde`/`hasta` son opcionales aquí (a diferencia de hourly): sin filtro, el
   * backend devuelve todo el histórico.
   */
  getDailySummaryHistory(
    parcelaId: string,
    page: number,
    size: number,
    desde?: Date,
    hasta?: Date,
  ): Observable<SpringPage<DailySummaryDto>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (desde) params = params.set('desde', desde.toISOString());
    if (hasta) params = params.set('hasta', hasta.toISOString());

    return this.http.get<SpringPage<DailySummaryDto>>(
      `${this.baseUrl}/parcela/${parcelaId}/daily`,
      { params },
    );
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

  /**
   * Historial de eventos de alerta de un dispositivo concreto, paginado.
   * `desde`/`hasta` son obligatorios en el backend — si no se pasan, se usa
   * un rango amplio (último año) para que en la práctica funcione como
   * "todo el historial", solo paginado.
   */
  getDeviceAlertHistory(
    deviceId: string,
    page: number,
    size: number,
    desde?: Date,
    hasta?: Date,
  ): Observable<SpringPage<AlertEdgeDto>> {
    const rangoHasta = hasta ?? new Date();
    const rangoDesde = desde ?? new Date(rangoHasta.getTime() - 365 * 24 * 60 * 60 * 1000);

    const params = new HttpParams()
      .set('deviceId', deviceId)
      .set('desde', rangoDesde.toISOString())
      .set('hasta', rangoHasta.toISOString())
      .set('page', page)
      .set('size', size);

    return this.http.get<SpringPage<AlertEdgeDto>>(`${this.baseUrl}/edge-alerts`, { params });
  }
}
