import { computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import { LoginRequest, RegisterRequest, Rol } from '../../shared/models/auth.model';
import { AuthService } from './auth.service';
import { WebSocketService } from '../websocket/websocket.service';

interface AuthState {
  token: string | null;
  tenantId: string | null;
  rol: Rol | null;
  nombre: string | null;
  loading: boolean;
  error: string | null;
}

const initialState: AuthState = {
  token: null,
  tenantId: null,
  rol: null,
  nombre: null,
  loading: false,
  error: null,
};

export const AuthStore = signalStore(
  { providedIn: 'root' },
  withState(initialState),
  withComputed(({ token, rol }) => ({
    isAuthenticated: computed(() => token() !== null),
    isAdmin: computed(() => rol() === 'ADMIN_PLATAFORMA'),
  })),
  withMethods((store, authService = inject(AuthService), webSocketService = inject(WebSocketService), router = inject(Router)) => ({
    async login(payload: LoginRequest) {
      patchState(store, { loading: true, error: null });
      try {
        const res = await firstValueFrom(authService.login(payload));
        patchState(store, {
          token: res.token,
          tenantId: res.tenantId,
          rol: res.rol,
          nombre: res.nombre,
          loading: false,
        });
      } catch {
        patchState(store, { loading: false, error: 'Email o contraseña incorrectos' });
        throw new Error('login_failed');
      }
    },

    async register(payload: RegisterRequest) {
      patchState(store, { loading: true, error: null });
      try {
        const res = await firstValueFrom(authService.register(payload));
        patchState(store, {
          token: res.token,
          tenantId: res.tenantId,
          rol: res.rol,
          nombre: res.nombre,
          loading: false,
        });
      } catch {
        patchState(store, { loading: false, error: 'No se pudo completar el registro' });
        throw new Error('register_failed');
      }
    },

    logout() {
      webSocketService.disconnect();
      patchState(store, initialState);
      router.navigate(['/auth/login']);
    },
  })),
);
