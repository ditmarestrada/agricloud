export type Severidad = 'INFO' | 'WARNING' | 'CRITICAL';
export type EstadoAlerta = 'ACTIVA' | 'RESUELTA' | 'IGNORADA';

/** Simplificado por reducción de alcance — antes había 5 valores (por tipo de
 * umbral cruzado), ahora todo lo que genera el edge es un único tipo. */
export type AlertType = 'IRRIGATION_ALERT';

export interface AlertResponse {
  id: string;
  fincaId: string;
  parcelaId: string;
  deviceId: string;
  tipoSensor: string;
  tipoAlerta: AlertType;
  severidad: Severidad;
  mensaje: string;
  valorMedido?: number;
  unidad?: string;
  confianza?: number;
  accionTomada?: string;
  duracionMinutos?: number;
  decision?: string;
  estado: EstadoAlerta;
  occurredAt: string;
  resolvedAt?: string;
}

/** Mensaje STOMP que llega por /topic/alerts/{tenantId} — SÍ trae deviceId */
export interface AlertNotification {
  id: string;
  fincaId: string;
  parcelaId: string;
  deviceId: string;
  tipoSensor: string;
  tipoAlerta: AlertType;
  severidad: Severidad;
  mensaje: string;
  occurredAt: string;
}

export const SEVERIDAD_LABELS: Record<Severidad, string> = {
  INFO: 'Informativa',
  WARNING: 'Advertencia',
  CRITICAL: 'Crítica',
};

export const ESTADO_ALERTA_LABELS: Record<EstadoAlerta, string> = {
  ACTIVA: 'Activa',
  RESUELTA: 'Resuelta',
  IGNORADA: 'Ignorada',
};
