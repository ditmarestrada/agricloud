import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { firstValueFrom } from 'rxjs';
import {
  LucideBell,
  LucideCheck,
  LucideChevronLeft,
  LucideChevronRight,
  LucideEyeOff,
  LucideX,
} from '@lucide/angular';
import { AlertStore } from './alert.store';
import { AlertService } from '../../core/alerts/alert.service';
import { WebSocketService } from '../../core/websocket/websocket.service';
import { FarmService } from '../farms/farm.service';
import { ParcelService } from '../parcels/parcel.service';
import { FincaResponse } from '../../shared/models/finca.model';
import { ParcelaResponse } from '../../shared/models/parcela.model';
import {
  AlertResponse,
  EstadoAlerta,
  ESTADO_ALERTA_LABELS,
  Severidad,
  SEVERIDAD_LABELS,
} from '../../shared/models/alerta.model';
import { SubtipoDispositivo, SUBTIPO_LABELS } from '../../shared/models/dispositivo.model';
import { ToastService } from '../../core/layout/toast.service';

@Component({
  selector: 'app-alert-list',
  imports: [
    DatePipe,
    DecimalPipe,
    LucideBell,
    LucideCheck,
    LucideChevronLeft,
    LucideChevronRight,
    LucideEyeOff,
    LucideX,
  ],
  templateUrl: './alert-list.html',
})
export class AlertList implements OnInit {
  readonly alertStore = inject(AlertStore);
  private readonly alertService = inject(AlertService);
  readonly webSocketService = inject(WebSocketService);
  private readonly farmService = inject(FarmService);
  private readonly parcelService = inject(ParcelService);
  private readonly toastService = inject(ToastService);

  readonly severidadLabels = SEVERIDAD_LABELS;
  readonly estadoLabels = ESTADO_ALERTA_LABELS;
  readonly subtipoLabels = SUBTIPO_LABELS;
  readonly severidadOptions: Severidad[] = ['INFO', 'WARNING', 'CRITICAL'];
  readonly estadoOptions: EstadoAlerta[] = ['ACTIVA', 'RESUELTA', 'IGNORADA'];

  readonly fincas = signal<FincaResponse[]>([]);
  readonly parcelas = signal<ParcelaResponse[]>([]);
  readonly detailAlert = signal<AlertResponse | null>(null);
  readonly pendingActionId = signal<string | null>(null);
  readonly justArrivedId = signal<string | null>(null);

  readonly hasFilters = computed(() => {
    const f = this.alertStore.filters();
    return !!(f.fincaId || f.parcelaId || f.severidad || f.estado);
  });

  constructor() {
    // Reacciona a cada alerta nueva que llega por STOMP (la conexión ya la
    // gestiona AppShell). Se pide el detalle completo por id en vez de
    // confiar en el AlertNotification parcial del topic, para no inventar
    // campos (confianza, accionTomada, etc.) que ese mensaje no trae.

    let ultimaProcesadaId = this.webSocketService.lastAlert()?.id ?? null;

    effect(() => {
      const notification = this.webSocketService.lastAlert();
      if (!notification || notification.id === ultimaProcesadaId) return;
      ultimaProcesadaId = notification.id;

      this.handleLiveAlert(notification.id);
    });
  }

  async ngOnInit(): Promise<void> {
    this.alertStore.loadPage(0);
    this.fincas.set(await firstValueFrom(this.farmService.list()));
  }

  private async handleLiveAlert(id: string): Promise<void> {
    try {
      const full = await firstValueFrom(this.alertService.getById(id));
      this.alertStore.prependLive(full);
      this.justArrivedId.set(full.id);
      this.toastService.error(`Nueva alerta: ${full.mensaje}`);   // ← agregar esta línea
      setTimeout(() => {
        if (this.justArrivedId() === full.id) this.justArrivedId.set(null);
      }, 4000);
    } catch {
      // si falla el fetch de detalle, no rompemos la tabla — se verá al recargar
    }
  }

  async onFincaChange(value: string): Promise<void> {
    const fincaId = value || null;
    this.alertStore.setFincaFilter(fincaId);
    this.parcelas.set(fincaId ? await firstValueFrom(this.parcelService.list(fincaId)) : []);
  }

  onParcelaChange(value: string): void {
    this.alertStore.setParcelaFilter(value || null);
  }

  onSeveridadChange(value: string): void {
    this.alertStore.setSeveridadFilter((value as Severidad) || null);
  }

  onEstadoChange(value: string): void {
    this.alertStore.setEstadoFilter((value as EstadoAlerta) || null);
  }

  prevPage(): void {
    if (this.alertStore.page() === 0) return;
    this.alertStore.loadPage(this.alertStore.page() - 1);
  }

  nextPage(): void {
    if (this.alertStore.page() + 1 >= this.alertStore.totalPages()) return;
    this.alertStore.loadPage(this.alertStore.page() + 1);
  }

  async onResolve(id: string, event: Event): Promise<void> {
    event.stopPropagation();
    this.pendingActionId.set(id);
    try {
      const updated = await this.alertStore.resolve(id);
      if (this.detailAlert()?.id === id) this.detailAlert.set(updated);
    } finally {
      this.pendingActionId.set(null);
    }
  }

  async onIgnore(id: string, event: Event): Promise<void> {
    event.stopPropagation();
    this.pendingActionId.set(id);
    try {
      const updated = await this.alertStore.ignore(id);
      if (this.detailAlert()?.id === id) this.detailAlert.set(updated);
    } finally {
      this.pendingActionId.set(null);
    }
  }

  openDetail(alert: AlertResponse): void {
    this.detailAlert.set(alert);
  }

  closeDetail(): void {
    this.detailAlert.set(null);
  }

  /** Nombre de la finca si está entre las cargadas para el filtro, si no el id crudo */
  fincaNombre(fincaId: string): string {
    return this.fincas().find((f) => f.id === fincaId)?.nombre ?? fincaId;
  }

  /** Solo se resuelve si hay filtro de finca activo (si no, no tenemos cargadas todas las parcelas) */
  parcelaNombre(parcelaId: string): string {
    return this.parcelas().find((p) => p.id === parcelaId)?.nombre ?? parcelaId;
  }

  subtipoLabel(tipoSensor: string): string {
    return this.subtipoLabels[tipoSensor as SubtipoDispositivo] ?? tipoSensor;
  }

  severidadClasses(severidad: Severidad): string {
    switch (severidad) {
      case 'CRITICAL':
        return 'bg-status-critical/10 text-status-critical';
      case 'WARNING':
        return 'bg-status-warning/10 text-status-warning';
      default: // INFO
        return 'bg-info/10 text-info';
    }
  }

  estadoClasses(estado: EstadoAlerta): string {
    switch (estado) {
      case 'ACTIVA':
        return 'bg-status-warning/10 text-status-warning';
      case 'RESUELTA':
        return 'bg-status-ok/10 text-status-ok';
      default: // IGNORADA
        return 'bg-muted text-muted-foreground';
    }
  }
}
