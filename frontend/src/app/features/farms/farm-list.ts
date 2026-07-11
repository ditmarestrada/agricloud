import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LucidePlus, LucideMapPin } from '@lucide/angular';
import { FarmStore } from './farm.store';

@Component({
  selector: 'app-farm-list',
  imports: [RouterLink, LucidePlus, LucideMapPin],
  templateUrl: './farm-list.html',
})
export class FarmList implements OnInit {
  readonly farmStore = inject(FarmStore);

  ngOnInit(): void {
    this.farmStore.loadAll();
  }
}
