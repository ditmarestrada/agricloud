export interface HourlyDataPoint {
  periodStart: string;
  valorMedio?: number;
  valorMinimo?: number;
  valorMaximo?: number;
  numLecturas?: number;
  unidad: string;
}

export interface HourlyAggregateHistoryDto {
  parcelaId: string;
  tipoSensor: string;
  unidad: string;
  agregados: HourlyDataPoint[];
}

export interface LatestHourlyDto {
  parcelaId: string;
  tipoSensor: string;
  unidad: string;
  valorMedio?: number;
  valorMinimo?: number;
  valorMaximo?: number;
  periodStart: string;
  receivedAt: string;
}

export interface DailySummaryDto {
  id: string;
  tenantId: string;
  fincaId: string;
  parcelaId: string;
  dayStart: string;
  humedadMedia?: number;
  temperaturaMedia?: number;
  lecturasRecibidas?: number;
  alertasCriticas?: number;
  riegosNormales?: number;
  riegosUrgentes?: number;
  receivedAt: string;
}

/** GET /parcela/{id}/summary — endpoint clave para dashboards: última lectura por sensor + resumen de hoy */
export interface ParcelaSummaryDto {
  parcelaId: string;
  sensores: LatestHourlyDto[];
  resumenHoy?: DailySummaryDto;
}

/** Nombrado distinto de AlertResponse (alert-service) — mismo nombre "AlertDto" en el
 * backend de telemetry-service, pero es una entidad completamente distinta (evento
 * de telemetría bruto, no la alerta gestionable con estado ACTIVA/RESUELTA/IGNORADA). */
export interface TelemetryAlertDto {
  id: string;
  tenantId: string;
  fincaId: string;
  parcelaId: string;
  deviceId: string;
  tipoSensor: string;
  valor?: number;
  unidad?: string;
  confianza?: number;
  accionTomada?: string;
  occurredAt: string;
  receivedAt: string;
}
