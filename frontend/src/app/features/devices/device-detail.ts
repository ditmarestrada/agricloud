import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ReactiveFormsModule, FormBuilder } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { LucideTrash2 } from '@lucide/angular';
import { ConfirmService } from '../../core/layout/confirm.service';
import { ToastService } from '../../core/layout/toast.service';
import { extractErrorMessage } from '../../core/api/http-error.util';
import {
  ESTADO_LABELS,
  EstadoDispositivo,
  SUBTIPO_LABELS,
  TRANSICIONES_VALIDAS,
} from '../../shared/models/dispositivo.model';
import { AlertThresholdResponse, TipoSensor } from '../../shared/models/alert-threshold.model';
import { DeviceStore } from './device.store';
import { AlertThresholdService } from './alert-threshold.service';

/** No se puede eliminar un dispositivo en estos estados (EstadoDispositivo.delete() del backend) */
const ESTADOS_NO_ELIMINABLES: EstadoDispositivo[] = ['ACTIVO', 'CONFIGURADO'];

@Component({
  selector: 'app-device-detail',
  imports: [RouterLink, ReactiveFormsModule, LucideTrash2, DecimalPipe],
  templateUrl: './device-detail.html',
})
export class DeviceDetail implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly alertThresholdService = inject(AlertThresholdService);
  readonly deviceStore = inject(DeviceStore);

  readonly deviceId = signal<string>('');
  readonly deleting = signal(false);
  readonly savingUmbrales = signal(false);
  readonly changingEstado = signal(false);

  readonly threshold = signal<AlertThresholdResponse | null>(null);
  readonly loadingThreshold = signal(false);

  readonly estados: EstadoDispositivo[] = ['REGISTRADO', 'CONFIGURADO', 'ACTIVO', 'INACTIVO', 'FALLO'];
  readonly estadoLabels = ESTADO_LABELS;
  readonly subtipoLabels = SUBTIPO_LABELS;

  readonly dispositivo = computed(() =>
    this.deviceStore.dispositivos().find((d) => d.id === this.deviceId()),
  );

  /** Transiciones permitidas desde el estado actual — el resto de botones van deshabilitados */
  readonly transicionesValidas = computed(() => {
    const actual = this.dispositivo()?.estado;
    return actual ? TRANSICIONES_VALIDAS[actual] : [];
  });

  /** Espejo de DeviceService.delete() en el backend — ACTIVO/CONFIGURADO no se pueden borrar */
  readonly puedeEliminar = computed(() => {
    const estado = this.dispositivo()?.estado;
    return estado ? !ESTADOS_NO_ELIMINABLES.includes(estado) : true;
  });

  readonly umbralForm = this.fb.nonNullable.group({
    umbralMinimo: [null as number | null],
    umbralMaximo: [null as number | null],
  });

  async ngOnInit(): Promise<void> {
    const id = this.route.snapshot.paramMap.get('deviceId')!;
    this.deviceId.set(id);

    if (this.deviceStore.dispositivos().length === 0) {
      await this.deviceStore.loadAll();
    }

    const d = this.dispositivo();
    if (d?.tipo === 'SENSOR') {
      await this.cargarUmbral(id);
    }
  }

  private async cargarUmbral(deviceId: string): Promise<void> {
    this.loadingThreshold.set(true);
    try {
      const threshold = await firstValueFrom(this.alertThresholdService.getByDevice(deviceId));
      this.threshold.set(threshold);
      this.umbralForm.patchValue({
        umbralMinimo: threshold.valorMinimo ?? null,
        umbralMaximo: threshold.valorMaximo ?? null,
      });
    } catch {
      // 404 = todavía no tiene umbral configurado, es un estado normal, no un error
      this.threshold.set(null);
    } finally {
      this.loadingThreshold.set(false);
    }
  }

  async cambiarEstado(estado: EstadoDispositivo): Promise<void> {
    this.changingEstado.set(true);
    try {
      await this.deviceStore.updateEstado(this.deviceId(), estado);
      this.toastService.success(`Estado cambiado a "${this.estadoLabels[estado]}"`);
    } catch (err) {
      this.toastService.error(extractErrorMessage(err, 'No se pudo cambiar el estado'));
    } finally {
      this.changingEstado.set(false);
    }
  }

  async guardarUmbrales(): Promise<void> {
    const d = this.dispositivo();
    if (!d) return;

    this.savingUmbrales.set(true);
    const { umbralMinimo, umbralMaximo } = this.umbralForm.getRawValue();

    try {
      const threshold = await firstValueFrom(
        this.alertThresholdService.createOrUpdate({
          deviceId: d.id,
          tipoSensor: d.subtipo as TipoSensor,
          valorMinimo: umbralMinimo ?? undefined,
          valorMaximo: umbralMaximo ?? undefined,
        }),
      );
      this.threshold.set(threshold);
      this.toastService.success('Umbral guardado');
    } catch (err) {
      if (err instanceof HttpErrorResponse && err.status === 503) {
        this.toastService.error('El servicio no responde ahora mismo — inténtalo de nuevo en un momento.');
      } else {
        this.toastService.error(extractErrorMessage(err, 'No se pudo guardar el umbral'));
      }
    } finally {
      this.savingUmbrales.set(false);
    }
  }

  async remove(): Promise<void> {
    const confirmed = await this.confirmService.confirm({
      title: 'Eliminar dispositivo',
      message: 'Esta acción no se puede deshacer.',
      confirmLabel: 'Eliminar',
      danger: true,
    });
    if (!confirmed) return;

    const d = this.dispositivo();
    if (!d) return;

    this.deleting.set(true);
    try {
      await this.deviceStore.remove(this.deviceId());
      this.toastService.success('Dispositivo eliminado');
      this.router.navigate(['/farms', d.fincaId, 'parcels', d.parcelaId]);
    } catch (err) {
      this.toastService.error(extractErrorMessage(err, 'No se pudo eliminar el dispositivo'));
    } finally {
      this.deleting.set(false);
    }
  }
}
