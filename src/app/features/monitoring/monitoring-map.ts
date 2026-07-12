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
import { DispositivoResponse } from '../../shared/models/dispositivo.model';
import { FincaResponse } from '../../shared/models/finca.model';
import { ParcelaResponse } from '../../shared/models/parcela.model';

const DEFAULT_CENTER: L.LatLngExpression = [39.48, -0.75];
const DEFAULT_ZOOM = 9;

const ESTADO_COLOR: Record<string, string> = {
  ACTIVO: 'var(--color-status-ok)',
  FALLO: 'var(--color-status-critical)',
  CONFIGURADO: 'var(--color-status-warning)',
  REGISTRADO: 'var(--color-status-warning)',
  INACTIVO: 'var(--color-muted-foreground)',
};

@Component({
  selector: 'app-monitoring-map',
  template: `<div #mapContainer class="w-full h-full rounded-xl overflow-hidden"></div>`,
})
export class MonitoringMap implements OnDestroy {
  readonly finca = input.required<FincaResponse>();
  readonly parcelas = input<ParcelaResponse[]>([]);
  readonly dispositivos = input<DispositivoResponse[]>([]);
  readonly parcelaClick = output<string>();
  readonly deviceClick = output<string>();

  private readonly mapContainer = viewChild.required<ElementRef<HTMLDivElement>>('mapContainer');
  private map?: L.Map;
  private fincaLayer?: L.GeoJSON;
  private parcelasLayer?: L.LayerGroup;
  private markersLayer?: L.LayerGroup;
  private readonly mapReady = signal(false);
  private fittedOnce = false;

  constructor() {
    afterNextRender(() => {
      this.createMap();
      this.mapReady.set(true);
    });

    effect(() => {
      const finca = this.finca();
      const parcelas = this.parcelas();
      if (!this.mapReady() || !this.map) return;
      this.renderFincaYParcelas(finca, parcelas);
    });

    effect(() => {
      const dispositivos = this.dispositivos();
      if (!this.mapReady() || !this.map) return;
      this.renderMarkers(dispositivos);
    });
  }

  private createMap(): void {
    const map = L.map(this.mapContainer().nativeElement).setView(DEFAULT_CENTER, DEFAULT_ZOOM);
    this.map = map;

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap',
      maxZoom: 19,
    }).addTo(map);
  }

  private renderFincaYParcelas(finca: FincaResponse, parcelas: ParcelaResponse[]): void {
    if (!this.map) return;

    this.fincaLayer?.remove();
    this.parcelasLayer?.remove();

    const bounds = L.latLngBounds([]);

    if (finca.poligono) {
      this.fincaLayer = L.geoJSON(finca.poligono, {
        style: {
          color: 'var(--color-muted-foreground)',
          weight: 2,
          dashArray: '6 6',
          fill: false,
          interactive: false,
        },
      }).addTo(this.map);
      bounds.extend(this.fincaLayer.getBounds());
    }

    this.parcelasLayer = L.layerGroup();
    for (const parcela of parcelas) {
      if (!parcela.poligono) continue;

      const layer = L.geoJSON(parcela.poligono, {
        style: {
          color: 'var(--color-primary)',
          weight: 2,
          fillColor: 'var(--color-primary)',
          fillOpacity: 0.1,
        },
      });
      layer.on('click', () => this.parcelaClick.emit(parcela.id));
      layer.bindTooltip(parcela.nombre, { sticky: true });
      layer.addTo(this.parcelasLayer);
      bounds.extend(layer.getBounds());
    }
    this.parcelasLayer.addTo(this.map);

    if (!this.fittedOnce && bounds.isValid()) {
      this.map.fitBounds(bounds, { padding: [24, 24] });
      this.fittedOnce = true;
    }
  }

  private renderMarkers(dispositivos: DispositivoResponse[]): void {
    if (!this.map) return;

    this.markersLayer?.remove();
    this.markersLayer = L.layerGroup();

    for (const d of dispositivos) {
      if (!d.coordenadas) continue;
      const [lng, lat] = d.coordenadas.coordinates;
      const color = ESTADO_COLOR[d.estado] ?? 'var(--color-muted-foreground)';

      const marker = L.circleMarker([lat, lng], {
        radius: 8,
        color: 'var(--color-card)',
        weight: 2,
        fillColor: color,
        fillOpacity: 1,
      }).bindTooltip(d.nombre, { direction: 'top', offset: [0, -8] });

      marker.on('click', () => this.deviceClick.emit(d.id));
      marker.addTo(this.markersLayer);
    }

    this.markersLayer.addTo(this.map);
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }
}
