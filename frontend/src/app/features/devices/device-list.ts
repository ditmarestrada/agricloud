import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { LucideCpu, LucideDroplet } from '@lucide/angular';
import { DeviceStore } from './device.store';
import { DeviceFilters } from './device.service';
import { FarmService } from '../farms/farm.service';
import { ParcelService } from '../parcels/parcel.service';
import { FincaResponse } from '../../shared/models/finca.model';
import { ParcelaResponse } from '../../shared/models/parcela.model';
import {
  ESTADO_LABELS,
  SUBTIPO_LABELS,
  TIPO_LABELS,
  TipoDispositivo,
  EstadoDispositivo,
} from '../../shared/models/dispositivo.model';

@Component({
  selector: 'app-device-list',
  imports: [RouterLink, LucideCpu, LucideDroplet],
  templateUrl: './device-list.html',
})
export class DeviceList implements OnInit {
  readonly deviceStore = inject(DeviceStore);
  private readonly farmService = inject(FarmService);
  private readonly parcelService = inject(ParcelService);

  readonly subtipoLabels = SUBTIPO_LABELS;
  readonly estadoLabels = ESTADO_LABELS;
  readonly tipoLabels = TIPO_LABELS;

  readonly tipoOptions: TipoDispositivo[] = ['SENSOR', 'ACTUADOR'];
  readonly estadoOptions: EstadoDispositivo[] = [
    'REGISTRADO',
    'CONFIGURADO',
    'ACTIVO',
    'INACTIVO',
    'FALLO',
  ];

  readonly fincas = signal<FincaResponse[]>([]);
  readonly parcelas = signal<ParcelaResponse[]>([]);

  private filters: DeviceFilters = {};

  async ngOnInit(): Promise<void> {
    this.deviceStore.loadAll();
    this.fincas.set(await firstValueFrom(this.farmService.list()));
  }

  async onFincaChange(value: string): Promise<void> {
    const fincaId = value || undefined;
    this.filters = { ...this.filters, fincaId, parcelaId: undefined };
    this.parcelas.set(fincaId ? await firstValueFrom(this.parcelService.list(fincaId)) : []);
    this.deviceStore.loadAll(this.filters);
  }

  onParcelaChange(value: string): void {
    this.filters = { ...this.filters, parcelaId: value || undefined };
    this.deviceStore.loadAll(this.filters);
  }

  onTipoChange(value: string): void {
    this.filters = { ...this.filters, tipo: value || undefined };
    this.deviceStore.loadAll(this.filters);
  }

  onEstadoChange(value: string): void {
    this.filters = { ...this.filters, estado: value || undefined };
    this.deviceStore.loadAll(this.filters);
  }

  /** Clases Tailwind del semáforo según estado del dispositivo */
  estadoClasses(estado: string): string {
    switch (estado) {
      case 'ACTIVO':
        return 'bg-status-ok/10 text-status-ok';
      case 'FALLO':
        return 'bg-status-critical/10 text-status-critical';
      case 'CONFIGURADO':
      case 'REGISTRADO':
        return 'bg-status-warning/10 text-status-warning';
      default: // INACTIVO
        return 'bg-muted text-muted-foreground';
    }
  }
}