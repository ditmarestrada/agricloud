import { Component, effect, inject, input, output, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { LucideX } from '@lucide/angular';
import { SensorLineChart } from '../../shared/ui/sensor-line-chart';
import { TelemetryService } from '../../core/telemetry/telemetry.service';
import { HourlyDataPoint } from '../../shared/models/telemetry.model';
import { AlertThresholdService } from '../devices/alert-threshold.service';
import { AlertThresholdResponse } from '../../shared/models/alert-threshold.model';
import { DispositivoResponse, ESTADO_LABELS, SUBTIPO_LABELS } from '../../shared/models/dispositivo.model';

@Component({
  selector: 'app-device-panel',
  imports: [RouterLink, LucideX, SensorLineChart],
  templateUrl: './device-panel.html',
})
export class DevicePanel {
  private readonly telemetryService = inject(TelemetryService);
  private readonly alertThresholdService = inject(AlertThresholdService);

  readonly dispositivo = input.required<DispositivoResponse>();
  readonly close = output<void>();

  readonly estadoLabels = ESTADO_LABELS;
  readonly subtipoLabels = SUBTIPO_LABELS;

  readonly chartData = signal<HourlyDataPoint[]>([]);
  readonly chartUnidad = signal('');
  readonly chartLoading = signal(false);
  readonly threshold = signal<AlertThresholdResponse | null>(null);

  constructor() {
    effect(() => {
      const d = this.dispositivo();
      this.loadHistorico(d);
      this.loadThreshold(d);
    });
  }

  private async loadThreshold(d: DispositivoResponse): Promise<void> {
    this.threshold.set(null);
    if (d.tipo !== 'SENSOR') return;
    try {
      const threshold = await firstValueFrom(this.alertThresholdService.getByDevice(d.id));
      this.threshold.set(threshold);
    } catch {
      // sin umbral configurado todavía — no es un error
    }
  }

  private async loadHistorico(d: DispositivoResponse): Promise<void> {
    this.chartData.set([]);
    if (d.tipo !== 'SENSOR') return; // los actuadores no tienen lecturas históricas

    this.chartLoading.set(true);
    const hasta = new Date();
    const desde = new Date(hasta.getTime() - 7 * 24 * 60 * 60 * 1000); // últimos 7 días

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
}
