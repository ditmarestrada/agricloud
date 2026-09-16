import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LucideCpu, LucideDroplet } from '@lucide/angular';
import { DeviceStore } from './device.store';
import { ESTADO_LABELS, SUBTIPO_LABELS } from '../../shared/models/dispositivo.model';

@Component({
  selector: 'app-device-list',
  imports: [RouterLink, LucideCpu, LucideDroplet],
  templateUrl: './device-list.html',
})
export class DeviceList implements OnInit {
  readonly deviceStore = inject(DeviceStore);
  readonly subtipoLabels = SUBTIPO_LABELS;
  readonly estadoLabels = ESTADO_LABELS;

  ngOnInit(): void {
    this.deviceStore.loadAll();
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
