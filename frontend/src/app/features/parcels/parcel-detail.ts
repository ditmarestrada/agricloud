import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { LucidePencil, LucideTrash2, LucidePlus, LucideCpu, LucideDroplet } from '@lucide/angular';
import { MapPolygonViewer, DeviceMarkerData } from '../../shared/ui/map-polygon-viewer';
import { ConfirmService } from '../../core/layout/confirm.service';
import { ToastService } from '../../core/layout/toast.service';
import { ESTADO_LABELS, SUBTIPO_LABELS } from '../../shared/models/dispositivo.model';
import { FarmStore } from '../farms/farm.store';
import { DeviceStore } from '../devices/device.store';
import { ParcelStore } from './parcel.store';

@Component({
  selector: 'app-parcel-detail',
  imports: [RouterLink, LucidePencil, LucideTrash2, LucidePlus, LucideCpu, LucideDroplet, MapPolygonViewer],
  templateUrl: './parcel-detail.html',
})
export class ParcelDetail implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  readonly farmStore = inject(FarmStore);
  readonly parcelStore = inject(ParcelStore);
  readonly deviceStore = inject(DeviceStore);

  readonly fincaId = signal<string>('');
  readonly parcelaId = signal<string>('');
  readonly deleting = signal(false);

  readonly estadoLabels = ESTADO_LABELS;
  readonly subtipoLabels = SUBTIPO_LABELS;

  readonly parcela = computed(() =>
    this.parcelStore.parcelas().find((p) => p.id === this.parcelaId()),
  );
  /** Finca + parcelas hermanas (excluyendo la que se está viendo) como capas de referencia */
  readonly referencePolygons = computed(() => {
    const refs = [];
    const finca = this.farmStore.fincas().find((f) => f.id === this.fincaId())?.poligono;
    if (finca) refs.push(finca);

    const hermanas = this.parcelStore
      .parcelas()
      .filter((p) => p.id !== this.parcelaId())
      .map((p) => p.poligono)
      .filter((p): p is NonNullable<typeof p> => !!p);

    return [...refs, ...hermanas];
  });

  /** Dispositivos con coordenadas, listos para pintar en el mapa */
  readonly deviceMarkers = computed<DeviceMarkerData[]>(() =>
    this.deviceStore
      .dispositivos()
      .filter((d) => !!d.coordenadas)
      .map((d) => ({
        id: d.id,
        nombre: d.nombre,
        estado: d.estado,
        tipo: d.tipo,
        coordenadas: d.coordenadas!,
      })),
  );

  onMarkerClick(deviceId: string): void {
    this.router.navigate(['/devices', deviceId], {
      queryParams: { from: 'parcel', fincaId: this.fincaId(), parcelaId: this.parcelaId() },
    });
  }

  async ngOnInit(): Promise<void> {
    const fincaId = this.route.snapshot.paramMap.get('fincaId')!;
    const parcelaId = this.route.snapshot.paramMap.get('parcelaId')!;
    this.fincaId.set(fincaId);
    this.parcelaId.set(parcelaId);

    if (this.farmStore.fincas().length === 0) {
      await this.farmStore.loadAll();
    }
    if (this.parcelStore.parcelas().length === 0) {
      await this.parcelStore.loadByFinca(fincaId);
    }
    await this.deviceStore.loadByParcela(parcelaId);
  }

  async remove(): Promise<void> {
    const confirmed = await this.confirmService.confirm({
      title: 'Eliminar parcela',
      message: 'Esta acción no se puede deshacer. Se eliminará la parcela y sus dispositivos asociados.',
      confirmLabel: 'Eliminar',
      danger: true,
    });
    if (!confirmed) return;

    this.deleting.set(true);
    try {
      await this.parcelStore.remove(this.fincaId(), this.parcelaId());
      this.toastService.success('Parcela eliminada');
      this.router.navigate(['/farms', this.fincaId()]);
    } catch {
      this.toastService.error('No se pudo eliminar la parcela');
    } finally {
      this.deleting.set(false);
    }
  }
}
