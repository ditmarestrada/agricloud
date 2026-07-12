import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LucideMapPin, LucideActivity } from '@lucide/angular';
import { FarmStore } from '../farms/farm.store';

@Component({
  selector: 'app-monitoring-select',
  imports: [RouterLink, LucideMapPin, LucideActivity],
  templateUrl: './monitoring-select.html',
})
export class MonitoringSelect implements OnInit {
  readonly farmStore = inject(FarmStore);

  ngOnInit(): void {
    this.farmStore.loadAll();
  }
}
