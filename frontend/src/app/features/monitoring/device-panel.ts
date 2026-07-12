import { Component, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LucideX } from '@lucide/angular';
import { DispositivoResponse, ESTADO_LABELS, SUBTIPO_LABELS } from '../../shared/models/dispositivo.model';

@Component({
  selector: 'app-device-panel',
  imports: [RouterLink, LucideX],
  templateUrl: './device-panel.html',
})
export class DevicePanel {
  readonly dispositivo = input.required<DispositivoResponse>();
  readonly close = output<void>();

  readonly estadoLabels = ESTADO_LABELS;
  readonly subtipoLabels = SUBTIPO_LABELS;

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
