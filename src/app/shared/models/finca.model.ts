import { GeoJsonPolygon } from './geo.model';

export interface FincaResponse {
  id: string;
  tenantId: string;
  nombre: string;
  descripcion?: string;
  ubicacion?: string;
  poligono?: GeoJsonPolygon;
  createdAt: string;
  updatedAt: string;
}

export interface FincaRequest {
  nombre: string;
  descripcion?: string;
  ubicacion?: string;
  poligono?: GeoJsonPolygon;
}
