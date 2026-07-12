import { GeoJsonPolygon } from './geo.model';

export interface ParcelaResponse {
  id: string;
  tenantId: string;
  fincaId: string;
  nombre: string;
  tipoCultivo?: string;
  poligono?: GeoJsonPolygon;
  createdAt: string;
  updatedAt: string;
}

export interface ParcelaRequest {
  nombre: string;
  tipoCultivo?: string;
  poligono?: GeoJsonPolygon;
}
