import { Component, effect, inject, input, output, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { LucideX, LucideChevronLeft, LucideChevronRight } from '@lucide/angular';
import { SensorLineChart } from '../../shared/ui/sensor-line-chart';
import { TelemetryService } from '../../core/telemetry/telemetry.service';
import { AlertService } from '../../core/alerts/alert.service';
import { WebSocketService } from '../../core/websocket/websocket.service';
import { HourlyDataPoint } from '../../shared/models/telemetry.model';
import { AlertResponse } from '../../shared/models/alerta.model';
import { DispositivoResponse, ESTADO_LABELS, SUBTIPO_LABELS } from '../../shared/models/dispositivo.model';

const ALERTAS_POR_PAGINA = 10;

@Component({
  selector: 'app-device-panel',
  imports: [RouterLink, LucideX, LucideChevronLeft, LucideChevronRight, SensorLineChart, DatePipe, DecimalPipe],
  templateUrl: './device-panel.html',
})
export class DevicePanel {
  private readonly telemetryService = inject(TelemetryService);
  private readonly alertService = inject(AlertService);
  private readonly webSocketService = inject(WebSocketService);

  readonly dispositivo = input.required<DispositivoResponse>();
  readonly close = output<void>();

  readonly estadoLabels = ESTADO_LABELS;
  readonly subtipoLabels = SUBTIPO_LABELS;

  readonly chartData = signal<HourlyDataPoint[]>([]);
  readonly chartUnidad = signal('');
  readonly chartLoading = signal(false);

  readonly alertas = signal<AlertResponse[]>([]);
  readonly alertasLoading = signal(false);
  readonly alertasPage = signal(0);
  readonly alertasTotalPages = signal(0);

  constructor() {
    // Al cambiar de dispositivo (nuevo click en el mapa), recarga todo desde cero
    effect(() => {
      const d = this.dispositivo();
      this.loadHistorico(d);
      this.alertasPage.set(0);
      this.loadAlertas(d.id, 0);
    });

    // Streaming real: la alerta del WS se pinta al instante, sin volver a
    // llamar a la API. Solo si estamos viendo la página 0 (la más reciente) —
    // si el usuario está paginando hacia atrás, no le movemos el suelo.
    effect(() => {
      const notification = this.webSocketService.lastAlert();
      if (!notification) return;

      const esDeEsteDispositivo = notification.deviceId === this.dispositivo().id;
      if (!esDeEsteDispositivo || this.alertasPage() !== 0) return;

      // Evita duplicados si por lo que sea la misma alerta ya está en la lista
      if (this.alertas().some((a) => a.id === notification.id)) return;

      const nueva: AlertResponse = {
        id: notification.id,
        fincaId: notification.fincaId,
        parcelaId: notification.parcelaId,
        deviceId: notification.deviceId,
        tipoSensor: notification.tipoSensor,
        tipoAlerta: notification.tipoAlerta,
        severidad: notification.severidad,
        mensaje: notification.mensaje,
        estado: 'ACTIVA',
        occurredAt: notification.occurredAt,
      };

      // Se inserta arriba y se recorta a ALERTAS_POR_PAGINA — el resto sigue
      // disponible paginando, solo que ya no "en vivo" sino recargado de la API
      this.alertas.update((lista) => [nueva, ...lista].slice(0, ALERTAS_POR_PAGINA));
    });
  }

  private async loadHistorico(d: DispositivoResponse): Promise<void> {
    this.chartData.set([]);
    if (d.tipo !== 'SENSOR') return; // los actuadores no tienen lecturas históricas

    this.chartLoading.set(true);
    const hasta = new Date();
    const desde = new Date(hasta.getTime() - 8 * 60 * 60 * 1000); // últimas 8 horas

    try {
      const result = await new Promise<{ agregados: HourlyDataPoint[]; unidad: string }>(
        (resolve, reject) => {
          this.telemetryService
            .getHourlyAggregates(d.parcelaId, d.subtipo, desde, hasta)
            .subscribe({ next: resolve, error: reject });
        },
      );
      this.chartData.set(result.agregados);
      this.chartUnidad.set(result.unidad);
    } catch {
      this.chartData.set([]);
    } finally {
      this.chartLoading.set(false);
    }
  }

  private async loadAlertas(deviceId: string, page: number): Promise<void> {
    this.alertasLoading.set(true);
    try {
      const result = await firstValueFrom(
        this.alertService.list({ deviceId, page, size: ALERTAS_POR_PAGINA }),
      );
      this.alertas.set(result.content);
      this.alertasTotalPages.set(result.totalPages);
      this.alertasPage.set(page);
    } catch {
      this.alertas.set([]);
      this.alertasTotalPages.set(0);
    } finally {
      this.alertasLoading.set(false);
    }
  }

  irAPaginaAnterior(): void {
    if (this.alertasPage() === 0) return;
    this.loadAlertas(this.dispositivo().id, this.alertasPage() - 1);
  }

  irAPaginaSiguiente(): void {
    if (this.alertasPage() + 1 >= this.alertasTotalPages()) return;
    this.loadAlertas(this.dispositivo().id, this.alertasPage() + 1);
  }

  estadoClasses(estado: string): string {
    switch (estado) {
      case 'ACTIVO':
        return 'bg-status-ok/10 text-status-ok';
      case 'FALLO':
        return 'bg-status-critical/10 text-status-critical';
      case 'CONFIGURADO':
      case 'REGISTRADO':
        return 'bg-status-warning/10 text-status-warning';
      default:
        return 'bg-muted text-muted-foreground';
    }
  }

  /** Mismo vocabulario que Severidad de alert-service (INFO/WARNING/CRITICAL) */
  severidadClasses(severidad?: string): string {
    switch (severidad) {
      case 'CRITICAL':
        return 'bg-status-critical/10 text-status-critical';
      case 'WARNING':
        return 'bg-status-warning/10 text-status-warning';
      default:
        return 'bg-muted text-muted-foreground';
    }
  }
}
