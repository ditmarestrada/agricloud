import { Component, effect, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Header } from './header';
import { Sidebar } from './sidebar';
import { SidebarStateService } from './sidebar-state.service';
import { ToastContainer } from './toast-container';
import { ConfirmDialog } from './confirm-dialog';
import { AuthStore } from '../auth/auth.store';
import { WebSocketService } from '../websocket/websocket.service';

@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, Sidebar, Header, ToastContainer, ConfirmDialog],
  templateUrl: './app-shell.html',
})
export class AppShell {
  readonly sidebarState = inject(SidebarStateService);
  private readonly authStore = inject(AuthStore);
  private readonly webSocketService = inject(WebSocketService);

  constructor() {
    effect(() => {
      const tenantId = this.authStore.tenantId();
      if (tenantId) {
        this.webSocketService.connect(tenantId);
      }
    });
  }
}
