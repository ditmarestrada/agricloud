import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import {
  LucideArrowLeft,
  LucideChevronLeft,
  LucideChevronRight,
  LucideDroplet,
  LucideThermometer,
  LucideCloudRain,
  LucideGauge,
  LucideTriangleAlert,
  LucideZap,
} from '@lucide/angular';
import { SensorLineChart } from '../../shared/ui/sensor-line-chart';
import { TelemetryService } from '../../core/telemetry/telemetry.service';
import { ParcelService } from '../parcels/parcel.service';
import { ParcelaResponse } from '../../shared/models/parcela.model';
import {
  DailySummaryDto,
  HourlyDataPoint,
  LatestHourlyDto,
} from '../../shared/models/telemetry.model';
import { SubtipoDispositivo, SUBTIPO_LABELS } from '../../shared/models/dispositivo.model';

type Tab = 'daily' | 'hourly';

const DAILY_CHART_WINDOW_DAYS = 30;
const DAILY_TABLE_SIZE = 10;
const HOURLY_CHART_WINDOW_HOURS = 48;
const HOURLY_TABLE_SIZE = 10;

@Component({
  selector: 'app-parcel-dashboard',
  imports: [
    RouterLink,
    DatePipe,
    DecimalPipe,
    SensorLineChart,
    LucideArrowLeft,
    LucideChevronLeft,
    LucideChevronRight,
    LucideDroplet,
    LucideThermometer,
    LucideCloudRain,
    LucideGauge,
    LucideTriangleAlert,
    LucideZap,
  ],
  templateUrl: './parcel-dashboard.html',
})
export class ParcelDashboard implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly telemetryService = inject(TelemetryService);
  private readonly parcelService = inject(ParcelService);

  readonly subtipoLabels = SUBTIPO_LABELS;

  readonly fincaId = signal('');
  readonly parcelaId = signal('');
  readonly parcela = signal<ParcelaResponse | null>(null);
  readonly parcelaLoading = signal(false);

  readonly tab = signal<Tab>('daily');

  // ---- Tab "Resumen diario" ----
  readonly latestDaily = signal<DailySummaryDto | null>(null);
  readonly latestDailyLoading = signal(false);

  readonly dailyChartHumedad = signal<HourlyDataPoint[]>([]);
  readonly dailyChartTemperatura = signal<HourlyDataPoint[]>([]);
  readonly dailyChartLoading = signal(false);

  readonly dailyTable = signal<DailySummaryDto[]>([]);
  readonly dailyTableLoading = signal(false);
  readonly dailyTablePage = signal(0);
  readonly dailyTableTotalPages = signal(0);

  // ---- Tab "Agregados horarios" ----
  readonly hourlySensores = signal<LatestHourlyDto[]>([]);
  readonly hourlySummaryLoading = signal(false);
  private hourlyLoadedOnce = false;

  readonly selectedSensor = signal<string | null>(null);
  readonly hourlyChartData = signal<HourlyDataPoint[]>([]);
  readonly hourlyChartLoading = signal(false);
  readonly hourlyTablePage = signal(0);

  readonly hourlyTableTotalPages = computed(() =>
    Math.max(1, Math.ceil(this.hourlyChartData().length / HOURLY_TABLE_SIZE)),
  );
  readonly hourlyTablePageItems = computed(() => {
    const start = this.hourlyTablePage() * HOURLY_TABLE_SIZE;
    // Más reciente primero en la tabla, igual que el resto de listados de la app
    return [...this.hourlyChartData()].reverse().slice(start, start + HOURLY_TABLE_SIZE);
  });

  async ngOnInit(): Promise<void> {
    const fincaId = this.route.snapshot.paramMap.get('fincaId')!;
    const parcelaId = this.route.snapshot.paramMap.get('parcelaId')!;
    this.fincaId.set(fincaId);
    this.parcelaId.set(parcelaId);

    this.parcelaLoading.set(true);
    try {
      const parcela = await firstValueFrom(this.parcelService.getById(fincaId, parcelaId));
      this.parcela.set(parcela);
    } catch {
      this.parcela.set(null);
    } finally {
      this.parcelaLoading.set(false);
    }

    this.loadLatestDaily();
    this.loadDailyChart();
    this.loadDailyTablePage(0);
  }

  switchTab(tab: Tab): void {
    this.tab.set(tab);
    if (tab === 'hourly' && !this.hourlyLoadedOnce) {
      this.hourlyLoadedOnce = true;
      this.loadHourlySummary();
    }
  }

  // ---- Carga: resumen diario ----

  private async loadLatestDaily(): Promise<void> {
    this.latestDailyLoading.set(true);
    try {
      const result = await firstValueFrom(
        this.telemetryService.getLatestDailySummary(this.parcelaId()),
      );
      this.latestDaily.set(result);
    } finally {
      this.latestDailyLoading.set(false);
    }
  }

  private async loadDailyChart(): Promise<void> {
    this.dailyChartLoading.set(true);
    const hasta = new Date();
    const desde = new Date(hasta.getTime() - DAILY_CHART_WINDOW_DAYS * 24 * 60 * 60 * 1000);

    try {
      const result = await firstValueFrom(
        this.telemetryService.getDailySummaryHistory(this.parcelaId(), 0, 100, desde, hasta),
      );
      // El backend devuelve lo más reciente primero — para la gráfica se quiere orden cronológico
      const ascendente = [...result.content].reverse();
      this.dailyChartHumedad.set(
        ascendente.map((d) => ({
          periodStart: d.dayStart,
          valorMedio: d.humedadMedia,
          unidad: '%',
        })),
      );
      this.dailyChartTemperatura.set(
        ascendente.map((d) => ({
          periodStart: d.dayStart,
          valorMedio: d.temperaturaMedia,
          unidad: '°C',
        })),
      );
    } catch {
      this.dailyChartHumedad.set([]);
      this.dailyChartTemperatura.set([]);
    } finally {
      this.dailyChartLoading.set(false);
    }
  }

  async loadDailyTablePage(page: number): Promise<void> {
    this.dailyTableLoading.set(true);
    try {
      const result = await firstValueFrom(
        this.telemetryService.getDailySummaryHistory(this.parcelaId(), page, DAILY_TABLE_SIZE),
      );
      this.dailyTable.set(result.content);
      this.dailyTableTotalPages.set(result.totalPages);
      this.dailyTablePage.set(page);
    } catch {
      this.dailyTable.set([]);
      this.dailyTableTotalPages.set(0);
    } finally {
      this.dailyTableLoading.set(false);
    }
  }

  dailyTablePrev(): void {
    if (this.dailyTablePage() === 0) return;
    this.loadDailyTablePage(this.dailyTablePage() - 1);
  }

  dailyTableNext(): void {
    if (this.dailyTablePage() + 1 >= this.dailyTableTotalPages()) return;
    this.loadDailyTablePage(this.dailyTablePage() + 1);
  }

  // ---- Carga: agregados horarios ----

  private async loadHourlySummary(): Promise<void> {
    this.hourlySummaryLoading.set(true);
    try {
      const result = await firstValueFrom(
        this.telemetryService.getParcelaSummary(this.parcelaId()),
      );
      this.hourlySensores.set(result.sensores);
      if (!this.selectedSensor() && result.sensores.length > 0) {
        this.selectSensor(result.sensores[0].tipoSensor);
      }
    } catch {
      this.hourlySensores.set([]);
    } finally {
      this.hourlySummaryLoading.set(false);
    }
  }

  selectSensor(tipoSensor: string): void {
    this.selectedSensor.set(tipoSensor);
    this.hourlyTablePage.set(0);
    this.loadHourlyChart(tipoSensor);
  }

  private async loadHourlyChart(tipoSensor: string): Promise<void> {
    this.hourlyChartLoading.set(true);
    const hasta = new Date();
    const desde = new Date(hasta.getTime() - HOURLY_CHART_WINDOW_HOURS * 60 * 60 * 1000);

    try {
      const result = await firstValueFrom(
        this.telemetryService.getHourlyAggregates(this.parcelaId(), tipoSensor, desde, hasta),
      );
      this.hourlyChartData.set(result.agregados);
    } catch {
      this.hourlyChartData.set([]);
    } finally {
      this.hourlyChartLoading.set(false);
    }
  }

  hourlyTablePrev(): void {
    if (this.hourlyTablePage() === 0) return;
    this.hourlyTablePage.update((p) => p - 1);
  }

  hourlyTableNext(): void {
    if (this.hourlyTablePage() + 1 >= this.hourlyTableTotalPages()) return;
    this.hourlyTablePage.update((p) => p + 1);
  }

  subtipoLabel(tipoSensor: string): string {
    return this.subtipoLabels[tipoSensor as SubtipoDispositivo] ?? tipoSensor;
  }
}
