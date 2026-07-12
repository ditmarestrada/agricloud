import { Component, inject } from '@angular/core';
import { AuthStore } from '../auth/auth.store';
import { SidebarStateService } from './sidebar-state.service';

@Component({
  selector: 'app-header',
  imports: [],
  templateUrl: './header.html',
})
export class Header {
  readonly sidebarState = inject(SidebarStateService);
  readonly authStore = inject(AuthStore);
}
