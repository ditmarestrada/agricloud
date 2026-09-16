import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MonitoringMap } from './monitoring-map';
import { DevicePanel } from './device-panel';
import { MonitoringStore } from './monitoring.store';
import { WebSocketService } from '../../core/websocket/websocket.service';
import { ToastService } from '../../core/layout/toast.service';

@Component({
  selector: 'app-monitoring-live',
  imports: [RouterLink, MonitoringMap, DevicePanel],
  templateUrl: './monitoring-live.html',
})
export class MonitoringLive implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  readonly webSocketService = inject(WebSocketService);
  private readonly toastService = inject(ToastService);
  readonly monitoringStore = inject(MonitoringStore);

  readonly fincaId = signal<string>('');
  readonly selectedDeviceId = signal<string | null>(null);

  readonly selectedDevice = computed(() =>
    this.monitoringStore.dispositivos().find((d) => d.id === this.selectedDeviceId()) ?? null,
  );

  constructor() {
    // Guarda qué alerta había ya al momento de montar el componente, para no
    // reprocesarla si es un valor "viejo" que quedó guardado en el signal
    // compartido (p. ej. al volver a entrar a esta pantalla).
    let ultimaProcesadaId = this.webSocketService.lastAlert()?.id ?? null;

    effect(() => {
      const alerta = this.webSocketService.lastAlert();
      if (!alerta || alerta.id === ultimaProcesadaId) return;
      ultimaProcesadaId = alerta.id;

      const perteneceAEstaFinca = this.monitoringStore
        .parcelas()
        .some((p) => p.id === alerta.parcelaId);

      if (perteneceAEstaFinca) {
        this.monitoringStore.refreshDispositivos();
        this.toastService.error(`Nueva alerta: ${alerta.mensaje}`);
      }
    });
  }
  
  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('fincaId')!;
    this.fincaId.set(id);
    this.monitoringStore.loadFinca(id);
  }

  onDeviceClick(deviceId: string): void {
    this.selectedDeviceId.set(deviceId);
  }

  onParcelaClick(parcelaId: string): void {
    this.router.navigate(['/monitoring', this.fincaId(), 'parcels', parcelaId]);
  }

  closePanel(): void {
    this.selectedDeviceId.set(null);
  }
}
