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
import '@geoman-io/leaflet-geoman-free';
import { GeoJsonPolygon } from '../models/geo.model';

// Centro por defecto: Comunitat Valenciana (contexto del TFM — agricultores en España)
const DEFAULT_CENTER: L.LatLngExpression = [39.48, -0.75];
const DEFAULT_ZOOM = 9;

@Component({
  selector: 'app-map-polygon-editor',
  template: `<div #mapContainer class="w-full h-full rounded-xl overflow-hidden"></div>`,
})
export class MapPolygonEditor implements OnDestroy {
  readonly polygon = input<GeoJsonPolygon | undefined>(undefined);
  readonly referencePolygons = input<GeoJsonPolygon[]>([]);
  readonly polygonChange = output<GeoJsonPolygon | undefined>();

  private readonly mapContainer = viewChild.required<ElementRef<HTMLDivElement>>('mapContainer');
  private map?: L.Map;
  private drawnLayer?: L.Polygon;
  private referenceLayer?: L.GeoJSON;
  private readonly mapReady = signal(false);
  private initialPolygonApplied = false;

  constructor() {
    afterNextRender(() => {
      this.createMap();
      this.mapReady.set(true);
    });

    // El polígono propio (edición existente) solo se aplica UNA vez, la primera
    // vez que llega un valor — así, si el usuario ya está dibujando a mano,
    // un cambio tardío de este input (ej. datos que llegan async) no le borra
    // el trabajo en curso.
    effect(() => {
      const initial = this.polygon();
      if (!this.mapReady() || !this.map || this.initialPolygonApplied || !initial) return;

      this.drawnLayer = L.geoJSON(initial).getLayers()[0] as L.Polygon;
      this.drawnLayer.addTo(this.map);
      this.map.fitBounds(this.drawnLayer.getBounds());
      this.enableEditListeners(this.drawnLayer);
      this.initialPolygonApplied = true;
    });

    // Las capas de referencia (finca/parcelas hermanas) sí son 100% reactivas,
    // no hay riesgo de pisar trabajo del usuario porque no son editables.
    effect(() => {
      const references = this.referencePolygons();
      if (!this.mapReady() || !this.map) return;

      this.referenceLayer?.remove();
      if (references.length === 0) return;

      this.referenceLayer = L.geoJSON(references, {
        style: {
          color: 'var(--color-muted-foreground)',
          weight: 2,
          dashArray: '6 6',
          fill: false,
          interactive: false,
        },
      }).addTo(this.map);

      // Si todavía no hay polígono propio dibujado, encuadra sobre la referencia
      if (!this.initialPolygonApplied) {
        this.map.fitBounds(this.referenceLayer.getBounds());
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

    // Solo herramienta de polígono habilitada — nada de marcadores/líneas/círculos sueltos aquí
    map.pm.addControls({
      position: 'topleft',
      drawMarker: false,
      drawCircleMarker: false,
      drawPolyline: false,
      drawRectangle: false,
      drawCircle: false,
      drawText: false,
      editMode: true,
      dragMode: true,
      cutPolygon: false,
      removalMode: true,
    });

    map.on('pm:create', (e) => {
      // Solo se permite un polígono por finca — si ya había uno, se reemplaza
      if (this.drawnLayer) {
        this.drawnLayer.remove();
      }
      this.drawnLayer = e.layer as L.Polygon;
      this.initialPolygonApplied = true; // ya no dejar que el effect de arriba lo pise si polygon() llega tarde
      this.enableEditListeners(this.drawnLayer);
      this.emitCurrentPolygon();
    });
  }

  private enableEditListeners(layer: L.Polygon): void {
    layer.on('pm:edit', () => this.emitCurrentPolygon());
    layer.on('pm:remove', () => {
      this.drawnLayer = undefined;
      this.polygonChange.emit(undefined);
    });
  }

  private emitCurrentPolygon(): void {
    if (!this.drawnLayer) return;
    const geoJson = this.drawnLayer.toGeoJSON();
    this.polygonChange.emit(geoJson.geometry as GeoJsonPolygon);
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }
}
