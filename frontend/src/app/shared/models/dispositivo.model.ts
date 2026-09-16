import { GeoJsonPoint } from './geo.model';

export type TipoDispositivo = 'SENSOR' | 'ACTUADOR';
export type SubtipoDispositivo =
  | 'HUMEDAD_SUELO'
  | 'TEMPERATURA'
  | 'HUMEDAD_AIRE'
  | 'LLUVIA'
  | 'VALVULA'
  | 'BOMBA';
export type EstadoDispositivo = 'REGISTRADO' | 'CONFIGURADO' | 'ACTIVO' | 'INACTIVO' | 'FALLO';

export interface DispositivoResponse {
  id: string;
  tenantId: string;
  parcelaId: string;
  fincaId: string;
  nombre: string;
  tipo: TipoDispositivo;
  subtipo: SubtipoDispositivo;
  estado: EstadoDispositivo;
  coordenadas?: GeoJsonPoint;
  umbralMinimo?: number;
  umbralMaximo?: number;
  descripcion?: string;
  createdAt: string;
  updatedAt: string;
}

export interface DispositivoRequest {
  parcelaId: string;
  fincaId: string;
  nombre: string;
  tipo: TipoDispositivo;
  subtipo: SubtipoDispositivo;
  descripcion?: string;
  coordenadas?: GeoJsonPoint;
  umbralMinimo?: number;
  umbralMaximo?: number;
}

export interface DispositivoUpdateRequest {
  nombre: string;
  descripcion?: string;
  coordenadas?: GeoJsonPoint;
  umbralMinimo?: number;
  umbralMaximo?: number;
}

export interface EstadoRequest {
  estado: EstadoDispositivo;
}

export interface UmbralRequest {
  umbralMinimo?: number;
  umbralMaximo?: number;
}

/** Etiquetas legibles para mostrar en UI (agricultor no técnico) */
export const SUBTIPO_LABELS: Record<SubtipoDispositivo, string> = {
  HUMEDAD_SUELO: 'Humedad del suelo',
  TEMPERATURA: 'Temperatura',
  HUMEDAD_AIRE: 'Humedad del aire',
  LLUVIA: 'Lluvia',
  VALVULA: 'Válvula',
  BOMBA: 'Bomba',
};

export const ESTADO_LABELS: Record<EstadoDispositivo, string> = {
  REGISTRADO: 'Registrado',
  CONFIGURADO: 'Configurado',
  ACTIVO: 'Activo',
  INACTIVO: 'Inactivo',
  FALLO: 'Fallo',
};

/**
 * Espejo de `EstadoTransicionValidator` en device-service — mantener sincronizado
 * si el backend cambia las transiciones válidas.
 */
export const TRANSICIONES_VALIDAS: Record<EstadoDispositivo, EstadoDispositivo[]> = {
  REGISTRADO: ['CONFIGURADO'],
  CONFIGURADO: ['ACTIVO', 'INACTIVO'],
  ACTIVO: ['INACTIVO', 'FALLO'],
  INACTIVO: ['ACTIVO', 'REGISTRADO'],
  FALLO: ['REGISTRADO', 'INACTIVO'],
};

export const TIPO_LABELS: Record<TipoDispositivo, string> = {
  SENSOR: 'Sensor',
  ACTUADOR: 'Actuador',
};
