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
})
export class SensorLineChart implements OnDestroy {
  readonly dataPoints = input<HourlyDataPoint[]>([]);
  readonly unidad = input<string>('');
  readonly loading = input<boolean>(false);

  private readonly canvas = viewChild.required<ElementRef<HTMLCanvasElement>>('canvas');
  private chart?: Chart;
  private readonly canvasReady = signal(false);

  constructor() {
    afterNextRender(() => this.canvasReady.set(true));

    effect(() => {
      const points = this.dataPoints();
      const unidad = this.unidad();
      if (!this.canvasReady()) return;
      this.render(points, unidad);
    });
  }

  private render(points: HourlyDataPoint[], unidad: string): void {
    this.chart?.destroy();

    const ctx = this.canvas().nativeElement.getContext('2d');
    if (!ctx) return;

    const style = getComputedStyle(document.documentElement);
    const primary = style.getPropertyValue('--color-primary').trim() || '#16a34a';
    const muted = style.getPropertyValue('--color-muted-foreground').trim() || '#71717a';

    this.chart = new Chart(ctx, {
      type: 'line',
      data: {
        labels: points.map((p) =>
          new Date(p.periodStart).toLocaleString('es-ES', { day: '2-digit', month: '2-digit', hour: '2-digit' }),
        ),
        datasets: [
          {
            label: unidad ? `Valor medio (${unidad})` : 'Valor medio',
            data: points.map((p) => p.valorMedio ?? null),
            borderColor: primary,
            backgroundColor: primary,
            tension: 0.3,
            pointRadius: 2,
            spanGaps: true,
          },
        ],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { legend: { display: false } },
        scales: {
          x: { ticks: { color: muted, maxTicksLimit: 6 }, grid: { display: false } },
          y: { ticks: { color: muted }, grid: { color: 'rgba(128,128,128,0.15)' } },
        },
      },
    });
  }

  ngOnDestroy(): void {
    this.chart?.destroy();
  }
}
