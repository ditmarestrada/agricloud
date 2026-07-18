import {
  Component,
  ElementRef,
  OnDestroy,
  afterNextRender,
  effect,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import * as L from 'leaflet';
import { GeoJsonPoint, GeoJsonPolygon } from '../models/geo.model';

const DEFAULT_CENTER: L.LatLngExpression = [39.48, -0.75];
const DEFAULT_ZOOM = 9;

export interface DeviceMarkerData {
  id: string;
  nombre: string;
  estado: string;
  coordenadas: GeoJsonPoint;
}

/** Parcela con su recuento total de dispositivos, para pintarla como polígono clicable con badge */
export interface ParcelaSummaryMarker {
  id: string;
  poligono: GeoJsonPolygon;
  deviceCount: number;
}

const ESTADO_COLOR: Record<string, string> = {
  ACTIVO: 'var(--color-status-ok)',
  FALLO: 'var(--color-status-critical)',
  CONFIGURADO: 'var(--color-status-warning)',
  REGISTRADO: 'var(--color-status-warning)',
  INACTIVO: 'var(--color-muted-foreground)',
};

@Component({
  selector: 'app-map-polygon-viewer',
  template: `<div #mapContainer class="w-full h-full rounded-xl overflow-hidden"></div>`,
})
export class MapPolygonViewer implements OnDestroy {
  readonly polygon = input.required<GeoJsonPolygon>();
  readonly referencePolygons = input<GeoJsonPolygon[]>([]);
  readonly markers = input<DeviceMarkerData[]>([]);
  readonly markerClick = output<string>();
  /** Parcelas clicables con su badge de cantidad de dispositivos (uso: detalle de finca) */
  readonly parcelaMarkers = input<ParcelaSummaryMarker[]>([]);
  readonly parcelaClick = output<string>();

  private readonly mapContainer = viewChild.required<ElementRef<HTMLDivElement>>('mapContainer');
  private map?: L.Map;
  private mainLayer?: L.GeoJSON;
  private referenceLayer?: L.GeoJSON;
  private markerLayer?: L.LayerGroup;
  private parcelaMarkersLayer?: L.LayerGroup;
  private readonly mapReady = signal(false);

  constructor() {
    afterNextRender(() => {
      this.createMap();
      this.mapReady.set(true);
    });

    // Reactivo de verdad: se re-ejecuta cada vez que polygon()/referencePolygons()
    // cambian, no solo en la creación inicial (los datos pueden llegar después,
    // por ejemplo si el padre todavía está haciendo un await de carga async).
    effect(() => {
      const polygon = this.polygon();
      const references = this.referencePolygons();
      if (!this.mapReady() || !this.map) return;
      this.renderLayers(polygon, references);
    });

    effect(() => {
      const markers = this.markers();
      if (!this.mapReady() || !this.map) return;
      this.renderMarkers(markers);
    });

    effect(() => {
      const parcelas = this.parcelaMarkers();
      if (!this.mapReady() || !this.map) return;
      this.renderParcelaMarkers(parcelas);
    });
  }

  private createMap(): void {
    const map = L.map(this.mapContainer().nativeElement, {
      zoomControl: true,
      dragging: true,
      scrollWheelZoom: false, // evita capturar el scroll de la página al pasar el mouse
    }).setView(DEFAULT_CENTER, DEFAULT_ZOOM);
    this.map = map;

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap',
      maxZoom: 19,
    }).addTo(map);
  }

  private renderLayers(polygon: GeoJsonPolygon, references: GeoJsonPolygon[]): void {
    if (!this.map) return;

    this.mainLayer?.remove();
    this.referenceLayer?.remove();

    this.mainLayer = L.geoJSON(polygon, {
      style: {
        color: 'var(--color-primary)',
        weight: 2,
        fillColor: 'var(--color-primary)',
        fillOpacity: 0.15,
      },
    }).addTo(this.map);

    const bounds = this.mainLayer.getBounds();

    if (references.length > 0) {
      this.referenceLayer = L.geoJSON(references, {
        style: {
          color: 'var(--color-muted-foreground)',
          weight: 2,
          dashArray: '6 6',
          fill: false,
          interactive: false,
        },
      }).addTo(this.map);
      bounds.extend(this.referenceLayer.getBounds());
    }

    this.map.fitBounds(bounds, { padding: [16, 16] });
  }

  private renderMarkers(markers: DeviceMarkerData[]): void {
    if (!this.map) return;

    this.markerLayer?.remove();
    this.markerLayer = L.layerGroup();

    for (const device of markers) {
      const [lng, lat] = device.coordenadas.coordinates;
      const color = ESTADO_COLOR[device.estado] ?? 'var(--color-muted-foreground)';

      const marker = L.circleMarker([lat, lng], {
        radius: 8,
        color: 'var(--color-card)',
        weight: 2,
        fillColor: color,
        fillOpacity: 1,
      }).bindTooltip(device.nombre, { direction: 'top', offset: [0, -8] });

      marker.on('click', () => this.markerClick.emit(device.id));
      marker.addTo(this.markerLayer);
    }

    this.markerLayer.addTo(this.map);
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }

  private renderParcelaMarkers(parcelas: ParcelaSummaryMarker[]): void {
    if (!this.map) return;

    this.parcelaMarkersLayer?.remove();
    this.parcelaMarkersLayer = L.layerGroup();

    for (const p of parcelas) {
      const polygonLayer = L.geoJSON(p.poligono, {
        style: {
          color: 'var(--color-primary)',
          weight: 2,
          fillColor: 'var(--color-primary)',
          fillOpacity: 0.1,
        },
      });
      polygonLayer.on('click', () => this.parcelaClick.emit(p.id));
      polygonLayer.addTo(this.parcelaMarkersLayer);

      const center = polygonLayer.getBounds().getCenter();
      const badge = L.marker(center, {
        icon: L.divIcon({
          className: '',
          html: `<div style="cursor:pointer;background:var(--color-primary);color:var(--color-primary-foreground);border:2px solid var(--color-card);border-radius:9999px;min-width:22px;height:22px;display:flex;align-items:center;justify-content:center;font-size:11px;font-weight:600;padding:0 6px;box-shadow:0 1px 2px rgba(0,0,0,0.25);">${p.deviceCount}</div>`,
          iconSize: [22, 22],
          iconAnchor: [11, 11],
        }),
      });
      badge.on('click', () => this.parcelaClick.emit(p.id));
      badge.addTo(this.parcelaMarkersLayer);
    }

    this.parcelaMarkersLayer.addTo(this.map);
  }
}
