export type Severidad = 'INFO' | 'WARNING' | 'CRITICAL';
export type EstadoAlerta = 'ACTIVA' | 'RESUELTA' | 'IGNORADA';
export type AlertType =
  | 'HUMEDAD_BAJA'
  | 'HUMEDAD_ALTA'
  | 'TEMPERATURA_ALTA'
  | 'TEMPERATURA_BAJA'
  | 'LLUVIA_INTENSA';

export interface AlertResponse {
  id: string;
  fincaId: string;
  parcelaId: string;
  deviceId: string;
  tipo: AlertType;
  severidad: Severidad;
  mensaje: string;
  valorMedido?: number;
  umbralSuperado?: number;
  estado: EstadoAlerta;
  createdAt: string;
  resolvedAt?: string;
}

/** Mensaje STOMP que llega por /topic/alerts/{tenantId} */
export interface AlertNotification {
  id: string;
  parcelaId: string;
  tipo: AlertType;
  severidad: Severidad;
  mensaje: string;
  createdAt: string;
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
