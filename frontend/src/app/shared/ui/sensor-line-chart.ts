import {
  Component,
  ElementRef,
  OnDestroy,
  afterNextRender,
  effect,
  input,
  signal,
  viewChild,
} from '@angular/core';
import { Chart, registerables } from 'chart.js';
import { HourlyDataPoint } from '../models/telemetry.model';

Chart.register(...registerables);

@Component({
  selector: 'app-sensor-line-chart',
  template: `<canvas #canvas></canvas>`,
  host: { class: 'block relative w-full h-full' }
})
export class SensorLineChart implements OnDestroy {
  readonly dataPoints = input<HourlyDataPoint[]>([]);
  readonly unidad = input<string>('');
  readonly loading = input<boolean>(false);
  /** Si es true, añade las series de mínimo y máximo además de la media (requiere que los HourlyDataPoint las traigan) */
  readonly showMinMax = input<boolean>(false);

  private readonly canvas = viewChild.required<ElementRef<HTMLCanvasElement>>('canvas');
  private chart?: Chart;
  private readonly canvasReady = signal(false);

  constructor() {
    afterNextRender(() => this.canvasReady.set(true));

    effect(() => {
      const points = this.dataPoints();
      const unidad = this.unidad();
      const showMinMax = this.showMinMax();
      if (!this.canvasReady()) return;
      this.render(points, unidad, showMinMax);
    });
  }

  private render(points: HourlyDataPoint[], unidad: string, showMinMax: boolean): void {
    this.chart?.destroy();

    const ctx = this.canvas().nativeElement.getContext('2d');
    if (!ctx) return;

    const style = getComputedStyle(document.documentElement);
    const primary = style.getPropertyValue('--color-primary').trim() || '#16a34a';
    const accent = style.getPropertyValue('--color-accent').trim() || '#d97706';
    const info = style.getPropertyValue('--color-info').trim() || '#0284c7';
    const muted = style.getPropertyValue('--color-muted-foreground').trim() || '#71717a';

    const datasets = [
      {
        label: unidad ? `Media (${unidad})` : 'Media',
        data: points.map((p) => this.round2(p.valorMedio)),
        borderColor: primary,
        backgroundColor: primary,
        tension: 0.3,
        pointRadius: 2,
        spanGaps: true,
      },
    ];

    if (showMinMax) {
      datasets.push({
        label: unidad ? `Máximo (${unidad})` : 'Máximo',
        data: points.map((p) => this.round2(p.valorMaximo)),
        borderColor: accent,
        backgroundColor: accent,
        tension: 0.3,
        pointRadius: 0,
        spanGaps: true,
        borderDash: [4, 3],
        borderWidth: 1.5,
      } as (typeof datasets)[number]);
      datasets.push({
        label: unidad ? `Mínimo (${unidad})` : 'Mínimo',
        data: points.map((p) => this.round2(p.valorMinimo)),
        borderColor: info,
        backgroundColor: info,
        tension: 0.3,
        pointRadius: 0,
        spanGaps: true,
        borderDash: [4, 3],
        borderWidth: 1.5,
      } as (typeof datasets)[number]);
    }

    this.chart = new Chart(ctx, {
      type: 'line',
      data: {
        labels: points.map((p) =>
          new Date(p.periodStart).toLocaleString('es-ES', { day: '2-digit', month: '2-digit', hour: '2-digit' }),
        ),
        datasets,
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { legend: { display: showMinMax, labels: { color: muted, boxWidth: 12 } } },
        scales: {
          x: { ticks: { color: muted, maxTicksLimit: 6 }, grid: { display: false } },
          y: { ticks: { color: muted }, grid: { color: 'rgba(128,128,128,0.15)' } },
        },
      },
    });
  }

  private round2(value: number | null | undefined): number | null {
    if (value == null || !Number.isFinite(value)) return null;
    return Math.round(value * 100) / 100;
  }

  ngOnDestroy(): void {
    this.chart?.destroy();
  }
}
