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

/** Nombrado igual que en el backend (telemetry-service) — evento de alerta
 * detectado y resuelto en el edge, expuesto vía GET /api/telemetry/edge-alerts.
 * Distinto de AlertResponse (alert-service), que es la alerta gestionable
 * con workflow ACTIVA/RESUELTA/IGNORADA. */
export interface AlertEdgeDto {
  id: string;
  tenantId: string;
  fincaId: string;
  parcelaId: string;
  deviceId: string;
  tipoSensor: string;
  valor?: number;
  unidad?: string;
  tipoAlerta?: string;
  severidad?: string;
  confianza?: number;
  accionTomada?: string;
  duracionMinutos?: number;
  decision?: string;
  occurredAt: string;
}
