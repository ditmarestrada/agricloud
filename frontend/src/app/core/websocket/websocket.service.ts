import { Injectable, signal } from '@angular/core';
import { Client, IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { environment } from '../../../environments/environment';
import { AlertNotification } from '../../shared/models/alerta.model';

@Injectable({ providedIn: 'root' })
export class WebSocketService {
  private client?: Client;
  private currentTenantId?: string;

  /** Estado de conexión, para el indicador visual en el header/shell */
  readonly connected = signal(false);

  /** Última alerta recibida por el topic — los stores/componentes reaccionan a esto */
  readonly lastAlert = signal<AlertNotification | null>(null);

  /**
   * Conecta al topic de alertas del tenant. Idempotente: si ya hay una
   * conexión activa para el mismo tenant, no hace nada.
   */
  connect(tenantId: string): void {
    if (this.client?.active && this.currentTenantId === tenantId) return;

    this.disconnect();
    this.currentTenantId = tenantId;

    this.client = new Client({
      webSocketFactory: () => new SockJS(`${environment.alertWsUrl}/ws`),
      reconnectDelay: 5000, // reintenta solo si se cae la conexión, no es indefinido a lo loco
      onConnect: () => {
        this.connected.set(true);
        this.client!.subscribe(`/topic/alerts/${tenantId}`, (message: IMessage) => {
          try {
            const notification: AlertNotification = JSON.parse(message.body);
            this.lastAlert.set(notification);
          } catch {
            // mensaje con forma inesperada — se ignora, no debe romper la UI
          }
        });
      },
      onDisconnect: () => this.connected.set(false),
      onWebSocketError: () => this.connected.set(false),
    });

    this.client.activate();
  }

  disconnect(): void {
    this.client?.deactivate();
    this.client = undefined;
    this.currentTenantId = undefined;
    this.connected.set(false);
  }
}
