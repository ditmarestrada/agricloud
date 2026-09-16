import { Component, HostListener, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { LucideMap, LucideCpu, LucideActivity, LucideBell } from '@lucide/angular';
import { SidebarStateService } from './sidebar-state.service';

interface MenuItem {
  label: string;
  route: string;
}

@Component({
  selector: 'app-sidebar',
  imports: [RouterLink, RouterLinkActive, LucideMap, LucideCpu, LucideActivity, LucideBell],
  templateUrl: './sidebar.html',
})
export class Sidebar {
  readonly sidebarState = inject(SidebarStateService);

  readonly menuItems: MenuItem[] = [
    { label: 'Fincas', route: '/farms' },
    { label: 'Dispositivos', route: '/devices' },
    { label: 'Monitorización', route: '/monitoring' },
    { label: 'Alertas', route: '/alerts' },
  ];

  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.sidebarState.closeMobile();
  }

  @HostListener('window:resize')
  onResize(): void {
    // A partir del breakpoint lg el sidebar es fijo, el estado móvil deja de aplicar
    if (window.innerWidth >= 1024) {
      this.sidebarState.closeMobile();
    }
  }
}