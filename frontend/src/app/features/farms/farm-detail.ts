import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { LucidePencil, LucideTrash2, LucidePlus, LucideSprout } from '@lucide/angular';
import { MapPolygonViewer, ParcelaSummaryMarker } from '../../shared/ui/map-polygon-viewer';
import { ConfirmService } from '../../core/layout/confirm.service';
import { ToastService } from '../../core/layout/toast.service';
import { FarmStore } from './farm.store';
import { ParcelStore } from '../parcels/parcel.store';
import { DeviceStore } from '../devices/device.store';

@Component({
  selector: 'app-farm-detail',
  imports: [RouterLink, LucidePencil, LucideTrash2, LucidePlus, LucideSprout, MapPolygonViewer],
  templateUrl: './farm-detail.html',
})
export class FarmDetail implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  readonly farmStore = inject(FarmStore);
  readonly parcelStore = inject(ParcelStore);
  readonly deviceStore = inject(DeviceStore);

  readonly fincaId = signal<string>('');
  readonly deleting = signal(false);

  readonly finca = computed(() =>
    this.farmStore.fincas().find((f) => f.id === this.fincaId()),
  );

  /** Cantidad de dispositivos por parcela, calculada a partir de los dispositivos de toda la finca */
  private readonly deviceCountByParcela = computed(() => {
    const counts = new Map<string, number>();
    for (const d of this.deviceStore.dispositivos()) {
      counts.set(d.parcelaId, (counts.get(d.parcelaId) ?? 0) + 1);
    }
    return counts;
  });

  readonly parcelaMarkers = computed<ParcelaSummaryMarker[]>(() =>
    this.parcelStore
      .parcelas()
      .filter((p) => !!p.poligono)
      .map((p) => ({
        id: p.id,
        poligono: p.poligono!,
        deviceCount: this.deviceCountByParcela().get(p.id) ?? 0,
      })),
  );

  async ngOnInit(): Promise<void> {
    const id = this.route.snapshot.paramMap.get('fincaId')!;
    this.fincaId.set(id);

    if (this.farmStore.fincas().length === 0) {
      await this.farmStore.loadAll();
    }
    await Promise.all([
      this.parcelStore.loadByFinca(id),
      this.deviceStore.loadAll({ fincaId: id }),
    ]);
  }

  onParcelaClick(parcelaId: string): void {
    this.router.navigate(['/farms', this.fincaId(), 'parcels', parcelaId]);
  }

  async remove(): Promise<void> {
    const confirmed = await this.confirmService.confirm({
      title: 'Eliminar finca',
      message: 'Esta acción no se puede deshacer. Se eliminará la finca y toda su información asociada.',
      confirmLabel: 'Eliminar',
      danger: true,
    });
    if (!confirmed) return;

    this.deleting.set(true);
    try {
      await this.farmStore.remove(this.fincaId());
      this.toastService.success('Finca eliminada');
      this.router.navigate(['/farms']);
    } catch {
      this.toastService.error('No se pudo eliminar la finca');
    } finally {
      this.deleting.set(false);
    }
  }
}
