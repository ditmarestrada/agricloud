import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { DecimalPipe } from '@angular/common';
import { ReactiveFormsModule, FormBuilder } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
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
import { DeviceStore } from './device.store';

/** No se puede eliminar un dispositivo en estos estados (DeviceService.delete() del backend) */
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
  readonly deviceStore = inject(DeviceStore);

  // Angular reutiliza esta misma instancia de componente al navegar entre
  // /devices/A y /devices/B (misma ruta, solo cambia el parámetro), así que
  // ngOnInit NO se vuelve a ejecutar. Por eso deviceId y el origen se derivan
  // reactivamente de paramMap/queryParamMap en vez de leerse una sola vez.
  private readonly paramMap = toSignal(this.route.paramMap);
  private readonly queryParamMap = toSignal(this.route.queryParamMap);

  readonly deviceId = computed(() => this.paramMap()?.get('deviceId') ?? '');

  readonly deleting = signal(false);
  readonly savingUmbrales = signal(false);
  readonly changingEstado = signal(false);

  /** De dónde venimos (Dispositivos o el detalle de una parcela), para que "volver" no sea siempre fijo */
  private readonly returnFrom = computed(() => this.queryParamMap()?.get('from') ?? null);
  private readonly returnFincaId = computed(() => this.queryParamMap()?.get('fincaId') ?? null);
  private readonly returnParcelaId = computed(() => this.queryParamMap()?.get('parcelaId') ?? null);

  readonly backLink = computed(() => {
    if (this.returnFrom() === 'parcel' && this.returnFincaId() && this.returnParcelaId()) {
      return ['/farms', this.returnFincaId()!, 'parcels', this.returnParcelaId()!];
    }
    return ['/devices'];
  });

  readonly backLabel = computed(() => (this.returnFrom() === 'parcel' ? '← Parcela' : '← Dispositivos'));

  /** Se reenvía al link "Editar" para que, al volver del formulario, este detalle recuerde el origen */
  readonly editQueryParams = computed(() =>
    this.returnFrom() === 'parcel'
      ? { from: 'parcel', fincaId: this.returnFincaId(), parcelaId: this.returnParcelaId() }
      : {},
  );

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

  constructor() {
    // El umbral ya viene incluido en DispositivoResponse — se precarga el
    // form en cuanto el dispositivo esté disponible en el store, sin llamada aparte.
    effect(() => {
      const d = this.dispositivo();
      if (!d) return;
      this.umbralForm.patchValue({
        umbralMinimo: d.umbralMinimo ?? null,
        umbralMaximo: d.umbralMaximo ?? null,
      });
    });
  }

  async ngOnInit(): Promise<void> {
    if (this.deviceStore.dispositivos().length === 0) {
      await this.deviceStore.loadAll();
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
    this.savingUmbrales.set(true);
    const { umbralMinimo, umbralMaximo } = this.umbralForm.getRawValue();

    try {
      await this.deviceStore.updateUmbrales(this.deviceId(), {
        umbralMinimo: umbralMinimo ?? undefined,
        umbralMaximo: umbralMaximo ?? undefined,
      });
      this.toastService.success('Umbral guardado');
    } catch (err) {
      this.toastService.error(extractErrorMessage(err, 'No se pudo guardar el umbral'));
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
