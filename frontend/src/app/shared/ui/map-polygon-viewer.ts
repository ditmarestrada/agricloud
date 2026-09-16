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
import { TipoDispositivo } from '../models/dispositivo.model';

const DEFAULT_CENTER: L.LatLngExpression = [39.48, -0.75];
const DEFAULT_ZOOM = 9;

export interface DeviceMarkerData {
  id: string;
  nombre: string;
  estado: string;
  tipo: TipoDispositivo;
  coordenadas: GeoJsonPoint;
}

/**
 * Paths SVG de Lucide (mismo set que `@lucide/angular`) en crudo, porque los
 * marcadores de Leaflet se pintan vía L.divIcon con un string de HTML: no se
 * puede montar ahí un componente/directiva Angular como <svg lucideCpu>.
 * Fuente: https://lucide.dev/icons/cpu · https://lucide.dev/icons/droplet
 */
const DEVICE_ICON_PATH: Record<TipoDispositivo, string> = {
  SENSOR: `<path d="M12 20v2"/><path d="M12 2v2"/><path d="M17 20v2"/><path d="M17 2v2"/><path d="M2 12h2"/><path d="M2 17h2"/><path d="M2 7h2"/><path d="M20 12h2"/><path d="M20 17h2"/><path d="M20 7h2"/><path d="M7 20v2"/><path d="M7 2v2"/><rect x="4" y="4" width="16" height="16" rx="2"/><rect x="8" y="8" width="8" height="8" rx="1"/>`,
  ACTUADOR: `<path d="M12 22a7 7 0 0 0 7-7c0-2-1-3.9-3-5.5s-3.5-4-4-6.5c-.5 2.5-2 4.9-4 6.5C6 11.1 5 13 5 15a7 7 0 0 0 7 7z"/>`,
};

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
      const iconPath = DEVICE_ICON_PATH[device.tipo];

      const marker = L.marker([lat, lng], {
        icon: L.divIcon({
          className: '',
          html: `<div style="display:flex;align-items:center;justify-content:center;width:26px;height:26px;border-radius:9999px;background:${color};border:2px solid var(--color-card);box-shadow:0 1px 2px rgba(0,0,0,0.25);">
            <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="var(--color-card)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${iconPath}</svg>
          </div>`,
          iconSize: [26, 26],
          iconAnchor: [13, 13],
        }),
      }).bindTooltip(device.nombre, { direction: 'top', offset: [0, -13] });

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
