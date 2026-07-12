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

// Icono propio (SVG inline, mismo trazo que Lucide "map-pin") en vez del PNG
// por defecto de Leaflet — evita el problema clásico de rutas de imagen rotas
// con bundlers modernos, y mantiene la iconografía consistente con el resto
// de la app.
const PIN_ICON = L.divIcon({
  className: '',
  html: `
    <svg xmlns="http://www.w3.org/2000/svg" width="32" height="32" viewBox="0 0 24 24"
      fill="var(--color-primary)" stroke="var(--color-primary-foreground)" stroke-width="1.5"
      style="filter: drop-shadow(0 1px 2px rgb(0 0 0 / 0.35))">
      <path d="M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0" />
      <circle cx="12" cy="10" r="3" fill="var(--color-primary-foreground)" stroke="none" />
    </svg>
  `,
  iconSize: [32, 32],
  iconAnchor: [16, 30], // punta del pin apuntando exactamente a la coordenada
});

@Component({
  selector: 'app-map-point-editor',
  template: `<div #mapContainer class="w-full h-full rounded-xl overflow-hidden"></div>`,
})
export class MapPointEditor implements OnDestroy {
  readonly point = input<GeoJsonPoint | undefined>(undefined);
  readonly referencePolygon = input<GeoJsonPolygon | undefined>(undefined);
  readonly pointChange = output<GeoJsonPoint>();

  private readonly mapContainer = viewChild.required<ElementRef<HTMLDivElement>>('mapContainer');
  private map?: L.Map;
  private marker?: L.Marker;
  private readonly mapReady = signal(false);
  private initialPointApplied = false;

  constructor() {
    afterNextRender(() => {
      this.createMap();
      this.mapReady.set(true);
    });

    // Punto ya guardado (edición) — se aplica solo la primera vez que llega
    effect(() => {
      const initial = this.point();
      if (!this.mapReady() || !this.map || this.initialPointApplied || !initial) return;

      const [lng, lat] = initial.coordinates;
      this.placeMarker(lat, lng);
      this.map.setView([lat, lng], 15);
      this.initialPointApplied = true;
    });

    // Contorno de la parcela como referencia — encuadra el mapa si aún no hay punto
    effect(() => {
      const reference = this.referencePolygon();
      if (!this.mapReady() || !this.map || !reference) return;

      const layer = L.geoJSON(reference, {
        style: {
          color: 'var(--color-muted-foreground)',
          weight: 2,
          dashArray: '6 6',
          fill: false,
          interactive: false,
        },
      }).addTo(this.map);

      if (!this.initialPointApplied) {
        this.map.fitBounds(layer.getBounds(), { padding: [16, 16] });
      }
    });
  }

  private createMap(): void {
    const map = L.map(this.mapContainer().nativeElement).setView(DEFAULT_CENTER, DEFAULT_ZOOM);
    this.map = map;

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap',
      maxZoom: 19,
    }).addTo(map);

    map.on('click', (e: L.LeafletMouseEvent) => {
      this.placeMarker(e.latlng.lat, e.latlng.lng);
      this.emitCurrent();
    });
  }

  private placeMarker(lat: number, lng: number): void {
    if (!this.map) return;

    if (this.marker) {
      this.marker.setLatLng([lat, lng]);
      return;
    }

    this.marker = L.marker([lat, lng], { draggable: true, icon: PIN_ICON }).addTo(this.map);
    this.marker.on('dragend', () => this.emitCurrent());
  }

  private emitCurrent(): void {
    if (!this.marker) return;
    const { lat, lng } = this.marker.getLatLng();
    this.pointChange.emit({ type: 'Point', coordinates: [lng, lat] });
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }
}
