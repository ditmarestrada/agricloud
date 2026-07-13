import { SubtipoDispositivo } from './dispositivo.model';

/** TipoSensor de alert-service — mismos 4 valores que SUBTIPOS_SENSOR en device-service */
export type TipoSensor = Extract<
  SubtipoDispositivo,
  'HUMEDAD_SUELO' | 'TEMPERATURA' | 'HUMEDAD_AIRE' | 'LLUVIA'
>;

export interface AlertThresholdResponse {
  id: string;
  deviceId: string;
  tipoSensor: TipoSensor;
  valorMinimo?: number;
  valorMaximo?: number;
  activo: boolean;
}

export interface AlertThresholdRequest {
  deviceId: string;
  tipoSensor: TipoSensor;
  valorMinimo?: number;
  valorMaximo?: number;
}
