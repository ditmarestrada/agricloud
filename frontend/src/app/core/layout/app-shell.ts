import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Header } from './header';
import { Sidebar } from './sidebar';
import { SidebarStateService } from './sidebar-state.service';
import { ToastContainer } from './toast-container';
import { ConfirmDialog } from './confirm-dialog';

@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, Sidebar, Header, ToastContainer, ConfirmDialog],
  templateUrl: './app-shell.html',
})
export class AppShell {
  readonly sidebarState = inject(SidebarStateService);
}
