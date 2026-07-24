# CLAUDE.md — AgriCloud Frontend (Angular)

> Este archivo complementa al `CLAUDE.md` raíz del monorepo. Se aplica a todo
> el trabajo dentro de `frontend/`. Ante cualquier conflicto, este archivo
> tiene prioridad para decisiones específicas de Angular/frontend.

## Descripción

Interfaz web de AgriCloud orientada a **agricultores no técnicos**, con
énfasis en la visualización geoespacial del estado de sus explotaciones en
tiempo real (gemelo digital ligero). Consume los 6 microservicios cloud a
través del API Gateway.

**Autor: Ditmar — TFM MUITSS — UPV — 2026**

---

## Stack Tecnológico

| Capa | Tecnología | Notas |
|---|---|---|
| Framework | Angular 21 (LTS) | Standalone-only, sin NgModules |
| Lenguaje | TypeScript 5.8+ | Modo estricto activado |
| Estilos | Tailwind CSS v4 | Config de tokens adaptada de Metronic v9.5 |
| Componentes UI | Angular Material (M3) selectivo + componentes propios | Material solo donde aporte (date pickers, selects complejos); el resto, componentes propios con clases Tailwind |
| Estado local | `signal()` / `computed()` nativos | Estado de un solo componente |
| Estado de feature | `@ngrx/signals` (SignalStore) | Estado compartido entre componentes de una feature |
| Mapas | Leaflet.js + OpenStreetMap | Theming vía `leaflet.css` adaptado de Metronic |
| Gráficas | Chart.js | Histórico de sensores, tendencias |
| Tiempo real | **STOMP sobre SockJS** (`@stomp/stompjs` + `sockjs-client`) | El backend usa `@EnableWebSocketMessageBroker` + `withSockJS()`, NO es WebSocket nativo. Ver sección "Tiempo Real" |
| Iconos | **Lucide** (`@lucide/angular`) | SVG puro, tree-shakeable, licencia ISC (libre incluso para uso comercial futuro, sin restricciones tipo Envato). Cubre bien el dominio agro: `droplet`, `thermometer`, `cloud-rain`, `gauge`, `sprout`, `wifi-off`, `bell`, `triangle-alert`, `zap`. **OJO: el paquete viejo `lucide-angular` está deprecado**, usar `@lucide/angular`. No usar Font Awesome ni Google Material Icons — no combinan con la paleta custom |
| HTTP | `HttpClient` con interceptors funcionales | `provideHttpClient(withInterceptors([...]))` |
| Build | `@angular/build` (esbuild/Vite) | Default de Angular 17+, no tocar |
| Testing | **Vitest** (default del CLI en Angular 21, no Jasmine/Karma) | `ng test` ya corre sobre Vitest sin configuración adicional |

**Prohibido:** NgModules, `RouterModule.forRoot/forChild`, clases `KTDom`/`KTMenu`/`KTToggle`
de KTUI/Metronic (son manipulación imperativa del DOM — reescribir su
comportamiento como servicios Angular con signals, ver sección "Layout y
Design System").

---

## Principios de Arquitectura

1. **100% standalone.** Ningún componente, directiva o pipe usa `standalone: false`. Bootstrapping vía `bootstrapApplication()`.
2. **Naming sin sufijo `.component`/`Component`** — es el default oficial del CLI desde Angular 20 (style guide oficial), no una simplificación. `farm-list.ts` con clase `FarmList`, no `farm-list.component.ts`/`FarmListComponent`. Mismo criterio para servicios/guards/interceptors: nombre descriptivo del archivo, sufijo de tipo solo cuando el generador del CLI lo produce así (`.guard.ts`, `.interceptor.ts`, `.store.ts` sí lo llevan, son los propios sufijos del CLI).
3. **Lazy loading por feature**, nunca eager. Cada feature expone un `*.routes.ts` cargado con `loadChildren`; pantallas sueltas grandes usan `loadComponent`.
4. **Signals en todas partes**, nada de estado en propiedades de clase simples ni RxJS `BehaviorSubject` para estado (RxJS se reserva para streams verdaderamente asíncronos: WebSocket, debounce de búsqueda).
5. **Un SignalStore por feature con estado compartido** (`FarmStore`, `ParcelStore`, `DeviceStore`, `AlertStore`). Estado que vive en un único componente NO lleva store, usa `signal()` local.
6. **DTOs espejo del backend.** Los modelos en `shared/models/` replican exactamente los DTOs de `application/dto` del backend correspondiente — no inventar campos ni forma de la respuesta.
7. **Multi-tenant transparente al desarrollador de features.** El `tenant_id` nunca se pasa manualmente en las llamadas HTTP; lo inyecta el interceptor JWT. Ningún componente de feature debe leer o manipular `tenant_id` directamente.
8. **Mobile-first, pero sin capar el ancho en desktop.** Todo layout se diseña primero para 375px y se expande con `sm:`/`md:`/`lg:`. Ojo con contenedores tipo `max-w-lg` fijos en formularios con mapa (finca/parcela/dispositivo): un tope de ancho fijo sin variantes responsive dejaba el mapa aplastado en pantallas grandes. Patrón correcto: contenedor `w-full` (sin tope), campos cortos agrupados en `grid grid-cols-1 sm:grid-cols-2 gap-4`, mapa y textarea a ancho completo.

---

## Estructura de Carpetas

```
frontend/src/app/
├── core/
│   ├── auth/
│   │   ├── auth.service.ts        # llamadas HTTP a /api/auth
│   │   ├── auth.store.ts          # SignalStore: token, tenantId, rol, nombre
│   │   ├── auth.guard.ts          # CanActivateFn funcional
│   │   ├── role.guard.ts          # CanMatchFn por rol
│   │   └── jwt.interceptor.ts     # HttpInterceptorFn
│   ├── api/
│   │   └── error.interceptor.ts   # manejo global de errores HTTP (401 → logout + redirect)
│   ├── websocket/
│   │   └── websocket.service.ts   # conexión única, expone signals por canal
│   └── layout/
│       ├── app-shell.ts           # sidebar + header + wrapper (ver Metronic)
│       ├── sidebar.ts / .html
│       ├── header.ts / .html
│       └── sidebar-state.service.ts
├── shared/
│   ├── ui/                        # botones, cards, badges, semáforo de estado
│   │   ├── sensor-line-chart.ts        # Chart.js — línea de media, con línea de mín/máx opcional (`showMinMax`)
│   │   └── map-polygon-viewer.ts       # visor Leaflet de un polígono + polígonos de referencia + marcadores de dispositivo/parcela
│   ├── pipes/                     # ej. estado-dispositivo.pipe.ts
│   └── models/                    # DTOs espejo del backend
│       ├── auth.model.ts
│       ├── finca.model.ts
│       ├── parcela.model.ts
│       ├── dispositivo.model.ts
│       ├── alerta.model.ts
│       └── spring-page.model.ts
├── features/
│   ├── auth/
│   │   ├── auth.routes.ts
│   │   ├── login.ts / .html
│   │   └── register.ts / .html
│   ├── farms/                     # Fincas
│   │   ├── farms.routes.ts
│   │   ├── farm.store.ts
│   │   ├── farm-list.ts
│   │   ├── farm-detail.ts
│   │   └── farm-form.ts
│   ├── parcels/                   # Parcelas (anidado bajo finca)
│   │   ├── parcels.routes.ts
│   │   ├── parcel.store.ts
│   │   └── parcel-form.ts
│   ├── devices/                   # Dispositivos
│   │   ├── devices.routes.ts
│   │   ├── device.store.ts
│   │   ├── device-list.ts
│   │   ├── device-form.ts
│   │   └── threshold-config.ts
│   ├── monitoring/                # Mapa en vivo + Dashboard de parcela
│   │   ├── monitoring.routes.ts         # '' → selector finca · ':fincaId' → mapa vivo · ':fincaId/parcels/:parcelaId' → dashboard de parcela
│   │   ├── monitoring.store.ts
│   │   ├── monitoring-select.ts         # selector de finca antes de entrar al mapa
│   │   ├── monitoring-live.ts / .html   # mapa Leaflet en vivo (pieza central), click en parcela → navega al dashboard
│   │   ├── monitoring-map.ts            # el mapa Leaflet en sí, polígonos de parcela clicables + iconos de dispositivo
│   │   ├── device-panel.ts / .html      # panel lateral deslizante al hacer click en un dispositivo (NO modal)
│   │   └── parcel-dashboard.ts / .html  # dashboard de parcela en ruta dedicada, 2 tabs: resumen diario / agregados horarios
│   ├── alerts/
│   │   ├── alerts.routes.ts
│   │   ├── alert.store.ts          # SignalStore: paginación server-side + filtros + merge de alertas en vivo (WebSocket)
│   │   └── alert-list.ts / .html   # tabla paginada, filtros finca/parcela/severidad/estado, resolver/ignorar, detalle en modal
│   └── ai-models/                 # gestión OTA de modelos TFLite (rol admin)
│       ├── ai-models.routes.ts
│       ├── ai-model.store.ts
│       └── ai-model-list.ts
├── app.config.ts
├── app.routes.ts
├── app.ts / app.html / app.css    # componente raíz, clase `App`
└── main.ts
```

---

## Layout y Design System (base Metronic v9.5 Tailwind)

Fuente: `metronic-tailwind-html-starter-kit` (licencia Regular, uso no
comercial en el TFM). Se reutiliza **solo la capa CSS**, nunca el JS
imperativo (`KTLayout`, `KTMenu`, `KTToggle`, `KTDom`).

### Archivos a copiar tal cual a `src/styles/`
- `config.ktui.css` → tokens semánticos (`--primary`, `--card`, `--muted`,
  `--destructive`, `--border`, modo oscuro con `.dark`)
- `demos/demo1.css` → estructura de sidebar/header (`--sidebar-width: 280px`,
  `--sidebar-width-collapse: 80px`, `--header-height: 70px`)
- `components/leaflet.css` → theming de popups del mapa con los mismos tokens
- `components/container.css`, `components/menu.css`

### Comportamiento reescrito en Angular (no copiar el JS de Metronic)
```ts
// core/layout/sidebar-state.service.ts
@Injectable({ providedIn: 'root' })
export class SidebarStateService {
  collapsed = signal(false);
  toggle() { this.collapsed.update(v => !v); }
}
```
Aplicar con `[class.kt-sidebar-collapse]="sidebarState.collapsed()"` en el
shell, nunca con manipulación directa de `document.querySelector`.

### Paleta
Sustituir `--primary` (azul Metronic por defecto) por una paleta propia
inspirada en agricultura — verde tierra como primario, ocre como acento,
azul agua para estados de riego/humedad. Mantener la misma estructura de
tokens (`--primary`, `--primary-foreground`, etc.), solo cambiar los
valores de color. Nunca dejar la paleta azul/púrpura por defecto: no debe
verse como un admin panel genérico.

---

## DTOs Exactos por Servicio (extraídos del código real — copiar tal cual a `shared/models/`)

### Auth
```ts
export interface TokenResponse {
  token: string; tipo: string; expiresIn: number;
  tenantId: string; rol: 'ADMIN_PLATAFORMA' | 'AGRICULTOR'; nombre: string;
}
export interface UserResponse {
  id: string; email: string; nombre: string; apellidos: string;
  rol: 'ADMIN_PLATAFORMA' | 'AGRICULTOR'; tenantId: string; createdAt: string;
}
export interface RegisterRequest {
  email: string; password: string; nombre: string; apellidos: string; nombreExplotacion: string;
}
export interface LoginRequest { email: string; password: string; }
export interface UpdateProfileRequest { nombre: string; apellidos: string; }
```

### Farm (Finca / Parcela) — nota: `poligono` es opcional (se puede añadir vía PUT después)
```ts
export interface GeoJsonPolygon { type: 'Polygon'; coordinates: number[][][]; }

export interface FincaResponse {
  id: string; tenantId: string; nombre: string; descripcion?: string;
  ubicacion?: string; poligono?: GeoJsonPolygon; createdAt: string; updatedAt: string;
}
export interface FincaRequest {
  nombre: string; descripcion?: string; ubicacion?: string; poligono?: GeoJsonPolygon;
}
export interface ParcelaResponse {
  id: string; tenantId: string; fincaId: string; nombre: string;
  tipoCultivo?: string; poligono?: GeoJsonPolygon; createdAt: string; updatedAt: string;
}
export interface ParcelaRequest { nombre: string; tipoCultivo?: string; poligono?: GeoJsonPolygon; }
```

### Device (Dispositivo)
```ts
export type TipoDispositivo = 'SENSOR' | 'ACTUADOR';
export type SubtipoDispositivo = 'HUMEDAD_SUELO' | 'TEMPERATURA' | 'HUMEDAD_AIRE' | 'LLUVIA' | 'VALVULA' | 'BOMBA';
export type EstadoDispositivo = 'REGISTRADO' | 'CONFIGURADO' | 'ACTIVO' | 'INACTIVO' | 'FALLO';

export interface GeoJsonPoint { type: 'Point'; coordinates: [number, number]; } // [lng, lat]

export interface DispositivoResponse {
  id: string; tenantId: string; parcelaId: string; fincaId: string; nombre: string;
  tipo: TipoDispositivo; subtipo: SubtipoDispositivo; estado: EstadoDispositivo;
  coordenadas?: GeoJsonPoint; umbralMinimo?: number; umbralMaximo?: number;
  descripcion?: string; createdAt: string; updatedAt: string;
}
export interface DispositivoRequest {
  parcelaId: string; fincaId: string; nombre: string; tipo: TipoDispositivo;
  subtipo: SubtipoDispositivo; descripcion?: string; coordenadas?: GeoJsonPoint;
  umbralMinimo?: number; umbralMaximo?: number;
}
export interface DispositivoUpdateRequest {
  nombre: string; descripcion?: string; coordenadas?: GeoJsonPoint; umbralMinimo?: number; umbralMaximo?: number;
}
export interface EstadoRequest { estado: EstadoDispositivo; }
export interface UmbralRequest { umbralMinimo?: number; umbralMaximo?: number; }
```

### Alert
```ts
export type Severidad = 'INFO' | 'WARNING' | 'CRITICAL';
export type EstadoAlerta = 'ACTIVA' | 'RESUELTA' | 'IGNORADA';
/** Simplificado por reducción de alcance — antes 5 valores, ahora uno solo */
export type AlertType = 'IRRIGATION_ALERT';

export interface AlertResponse {
  id: string; fincaId: string; parcelaId: string; deviceId: string;
  tipoSensor: string; tipoAlerta: AlertType; severidad: Severidad; mensaje: string;
  valorMedido?: number; unidad?: string; confianza?: number; accionTomada?: string;
  duracionMinutos?: number; decision?: string; estado: EstadoAlerta;
  occurredAt: string; resolvedAt?: string;
}
// Paginación unificada — ver SpringPage<T> en la sección "Rutas de la API"

// Mensaje STOMP que llega por /topic/alerts/{tenantId} — SÍ trae deviceId,
// permite filtrar en tiempo real con precisión exacta por dispositivo
export interface AlertNotification {
  id: string; fincaId: string; parcelaId: string; deviceId: string;
  tipoSensor: string; tipoAlerta: AlertType; severidad: Severidad;
  mensaje: string; occurredAt: string;
}
```

**Umbrales:** viven únicamente en `device-service` (`umbralMinimo`/`umbralMaximo`
del `Dispositivo`, ver DTOs más abajo). Una sola pantalla de umbrales, en
`devices` (`PATCH /api/devices/{id}/umbrales`). No hay pantalla ni store de
"umbrales" en la feature `alerts`.

### Telemetry (solo lectura)
```ts
export interface AlertDto {
  id: string; tenantId: string; fincaId: string; parcelaId: string; deviceId: string;
  tipoSensor: string; valor?: number; unidad?: string; confianza?: number;
  accionTomada?: string; occurredAt: string; receivedAt: string;
}
export interface HourlyDataPoint {
  periodStart: string; valorMedio?: number; valorMinimo?: number; valorMaximo?: number;
  numLecturas?: number; unidad: string;
}
export interface HourlyAggregateHistoryDto {
  parcelaId: string; tipoSensor: string; unidad: string; agregados: HourlyDataPoint[];
}
export interface LatestHourlyDto {
  parcelaId: string; tipoSensor: string; unidad: string;
  valorMedio?: number; valorMinimo?: number; valorMaximo?: number; periodStart: string; receivedAt: string;
}
export interface DailySummaryDto {
  id: string; tenantId: string; fincaId: string; parcelaId: string; dayStart: string;
  humedadMedia?: number; temperaturaMedia?: number; lecturasRecibidas?: number;
  alertasCriticas?: number; riegosNormales?: number; riegosUrgentes?: number; receivedAt: string;
}
export interface ParcelaSummaryDto { // endpoint clave para el dashboard: /parcela/{id}/summary
  parcelaId: string; sensores: LatestHourlyDto[]; resumenHoy?: DailySummaryDto;
}
// Nota: Page<T> de Spring Data aquí usa "number" para la página actual, NO "page"
```

### AI Model
```ts
export type ModelEstado = 'SUBIDO' | 'ACTIVO' | 'DEPRECADO';
export interface AiModelResponse {
  id: string; tenantId: string; version: string; nombre: string; descripcion?: string;
  fileSize?: number; checksum?: string; estado: ModelEstado; createdAt: string; activatedAt?: string;
}
export interface ActivateModelResponse {
  id: string; version: string; estado: ModelEstado; activatedAt: string; otaNotified: boolean;
}
```

---

## Modelo de Dominio (jerarquía)

```
Agricultor (Tenant) — implícito vía JWT, nunca se gestiona en frontend
  └── Finca (1..N)
       └── Parcela (1..N, ruta anidada bajo finca)
            └── Dispositivo (1..N)
```

---

## Rutas de la API (vía API Gateway, puerto 8080) — verificado contra código real

Todas las rutas requieren `Authorization: Bearer <token>` excepto
`/api/auth/register`, `/api/auth/login` y `/actuator/health`.

| Servicio | Endpoints exactos | Puerto directo (dev) |
|---|---|---|
| **Auth** | `POST /api/auth/register` · `POST /api/auth/login` · `GET /api/auth/me` · `PUT /api/auth/me` | 8081 |
| **Farm** | `POST\|GET /api/farms` · `GET\|PUT\|DELETE /api/farms/{fincaId}` · `POST\|GET /api/farms/{fincaId}/parcelas` · `GET\|PUT\|DELETE /api/farms/{fincaId}/parcelas/{parcelaId}` | 8082 |
| **Device** | `POST\|GET /api/devices` (con query params `parcelaId`, `fincaId`, `tipo`, `estado`) · `GET\|PUT\|DELETE /api/devices/{deviceId}` · `PATCH /api/devices/{deviceId}/estado` · `PATCH /api/devices/{deviceId}/umbrales` · `GET /api/devices/parcela/{parcelaId}` | 8083 |
| **Telemetry** (solo lectura, query-side) | `GET /api/telemetry/edge-alerts` (filtros `deviceId`, `parcelaId`, `tipoSensor`, `desde`, `hasta` obligatorios, `page`, `size`) · `GET /api/telemetry/edge-alerts/device/{deviceId}/latest` · `GET /api/telemetry/parcela/{parcelaId}/hourly` · `GET /api/telemetry/parcela/{parcelaId}/summary` · `GET /api/telemetry/parcela/{parcelaId}/daily` · `GET /api/telemetry/parcela/{parcelaId}/daily/latest` | 8084 |
| **Alert** | `GET /api/alerts` (filtros `deviceId`, `parcelaId`, `fincaId`, `severidad`, `estado`, `desde`, `hasta`, `page`, `size`) · `GET /api/alerts/{id}` · `PUT /api/alerts/{id}/resolve` · `PUT /api/alerts/{id}/ignore` · WebSocket STOMP `/ws` | 8085 |
| **AI Model** | `POST /api/models/upload` (multipart) · `GET /api/models` · `GET /api/models/{id}` · `GET /api/models/active` · `POST /api/models/{id}/activate` · `GET /api/models/{id}/download` · `DELETE /api/models/{id}` | 8086 |

**Importante — `parcelas` va anidado bajo `finca`:** no existe
`/api/parcelas` suelto. Todo el CRUD de parcelas cuelga de
`/api/farms/{fincaId}/parcelas/...`. El `ParcelStore` siempre necesita el
`fincaId` en contexto, no solo el `parcelaId`.

**Paginación:** todos los endpoints paginados devuelven `Page<T>` de Spring Data:
```ts
export interface SpringPage<T> {
  content: T[]; totalElements: number; totalPages: number;
  number: number; size: number; // "number" = página actual, NO "page"
}
```
Usar `SpringPage<T>` en `shared/models/` para paginación en toda la app.

En desarrollo local, `environment.ts` apunta directo al Gateway
(`http://localhost:8080/api`); nunca a los puertos de servicio individuales
desde el frontend.

---

## Autenticación y Contrato con el Gateway

1. `POST /api/auth/login` devuelve `TokenResponse`: `{ token, tipo, expiresIn, tenantId, rol, nombre }`. Guardar `token` en memoria (`AuthStore`, signal), nunca en `localStorage` sin cifrar dado que es sensible — usar `sessionStorage` como mínimo o mantenerlo solo en memoria y forzar re-login al recargar.
2. El `jwt.interceptor.ts` añade **solo** `Authorization: Bearer <token>` a cada petición saliente. **Nunca** añadir manualmente `X-Tenant-ID` — el Gateway lo inyecta él mismo tras validar el JWT, extrayendo los claims `tenantId` y `rol` (más el `subject` del token como `userId`). Si el frontend intentara mandarlo, sería ignorado/sobrescrito por el Gateway igualmente.
3. Rutas públicas (sin token): `/api/auth/register`, `/api/auth/login`. Todo lo demás exige `Authorization` o el Gateway responde `401` con `{ code: "UNAUTHORIZED", message: "..." }`.
4. Roles disponibles (`Role` enum backend): `ADMIN_PLATAFORMA`, `AGRICULTOR`. El `role.guard.ts` debe comparar contra estos valores exactos (mayúsculas).
5. **`environment.ts` con dos variables** (Gateway y `alert-service` son hosts distintos, ver "Tiempo Real"):
```ts
// environment.ts (dev — ng serve)
export const environment = {
  apiUrl: 'http://localhost:8080/api',
  alertWsUrl: 'http://localhost:8085',
};
// environment.prod.ts (build en producción)
export const environment = {
  apiUrl: '/api',
  alertWsUrl: '/ws',
};
```
6. **CORS:** en dev (`ng serve`, puerto 4200) las peticiones son cross-origin contra `localhost:8080`/`localhost:8085`. El backend ya lo permite — no usar `proxy.conf.json`, las URLs de arriba funcionan directo.

---

## Funcionalidades por Feature (alcance exacto de la propuesta técnica)

### `auth`
- Login con JWT (incluye `tenant_id` y rol en el token)
- Registro de agricultor con alta directa
- Guard de rutas por rol: `admin_plataforma` | `agricultor`
- `AuthStore.logout()` limpia el estado, desconecta el WebSocket y navega a `/auth/login` — la navegación vive centralizada ahí (inyecta `Router`), no en el componente que dispara el botón, para que tanto el botón de logout del header como el interceptor de 401 se comporten igual

### `farms` (Fincas)
- CRUD completo con polígono geoespacial dibujable sobre mapa (Leaflet + plugin de dibujo)
- Listado con colorización según estado agregado de sus dispositivos
- `farm-detail.ts`: mapa de la finca con las parcelas pintadas como polígonos **clicables** (vía `MapPolygonViewer.parcelaMarkers`/`(parcelaClick)`), cada una con un badge circular mostrando su cantidad total de dispositivos (calculado agrupando `DeviceStore.dispositivos()` por `parcelaId`, cargados con `DeviceStore.loadAll({ fincaId })`); el click navega a `/farms/:fincaId/parcels/:parcelaId` (Gestión de Parcelas, **no** monitoring)

### `parcels` (Parcelas)
- CRUD anidado bajo finca, polígono geoespacial propio
- Asignación de tipo de cultivo

### `devices` (Dispositivos)
- CRUD con ciclo de vida visual: Registrado → Configurado → Activo → Inactivo | Fallo
- Configuración de umbrales de alerta por dispositivo (`umbralMinimo`/`umbralMaximo`) — vive **solo** en `device-service` (`PATCH /api/devices/{id}/umbrales`). Por reducción de alcance, `alert-service` ya no valida ni consume umbrales de ningún tipo — es puramente informativo en esta versión del TFM.
- Al crear un `SENSOR` con umbral, el propio `PATCH /umbrales` auto-transiciona `REGISTRADO → CONFIGURADO` en el backend — el frontend no gestiona ese cambio de estado manualmente en ese caso, solo para `ACTUADOR` (que no tiene umbral) sigue siendo `PATCH /estado` explícito
- Posicionamiento GPS sobre mapa
- Semáforo de estado: verde (normal) / amarillo (próximo a umbral) / rojo (alerta activa)
- **Navegación "volver" según origen:** `device-detail` puede abrirse desde `device-list` o desde `parcel-detail` (Gestión de Parcelas) o desde el marcador de un dispositivo en el mapa de `parcel-detail`. El origen se propaga como query params (`?from=parcel&fincaId=..&parcelaId=..`) en vez de estado en memoria, y se reenvía también al entrar a edición, para que "← Volver"/"Cancelar" en ambas pantallas apunten al sitio correcto y no siempre a un destino fijo. `device-form.ts` en modo edición SIEMPRE vuelve a `device-detail`, nunca a la finca (el modo creación sí vuelve a la parcela, ya que ahí nace la ruta anidada).
- **Gotcha de Angular a tener en cuenta al leer route params:** Angular reutiliza la misma instancia de componente al navegar entre dos rutas con la misma config (ej. `/devices/A` → `/devices/B`), así que `ngOnInit()` no se vuelve a ejecutar. Leer `deviceId`/query params una sola vez ahí (vía `route.snapshot`) deja signals obsoletas al cambiar de dispositivo sin recarga completa. Solución aplicada en `device-detail.ts`: derivar todo con `toSignal(route.paramMap)` / `toSignal(route.queryParamMap)` y `computed()`, nunca snapshot + signal escribible seteada una vez.
- **Gotcha de `PUT` vs `PATCH` con umbrales:** `DeviceService.update()` (edición de nombre/descripción/coordenadas) es un `PUT` — reemplazo completo del recurso. Como ese formulario no edita `umbralMinimo`/`umbralMaximo` (eso vive en `device-detail`, vía `PATCH /umbrales`), el payload **debe** reenviar los valores de umbral actuales del dispositivo cargado, aunque el formulario no los edite — si se omiten, el backend los interpreta como `null` y los sobrescribe, borrando el umbral configurado. `device-form.ts` carga `umbralMinimo`/`umbralMaximo` del dispositivo en `ngOnInit` y los reenvía tal cual en el `submit()`.

### `monitoring` (Mapa + Dashboard — pieza central de la app)
- Mapa OpenStreetMap con polígonos de fincas/parcelas
- Iconos de dispositivo en posición GPS exacta, coloreados por estado
- Click en dispositivo → panel lateral deslizante (`device-panel.ts`, NO modal) con últimas lecturas + mini gráfica
- Click en parcela → navega a una **ruta dedicada** `/monitoring/:fincaId/parcels/:parcelaId` (`parcel-dashboard.ts`), NO panel ni modal — decisión tomada explícitamente en vez del patrón de `device-panel`
- `parcel-dashboard.ts` tiene **2 tabs**:
  - **Resumen diario**: cards con `daily/latest` (humedad/temperatura media, lecturas, alertas críticas, riegos), 2 gráficas de línea (humedad y temperatura media, últimos 30 días) y tabla paginada **server-side** sobre `daily`
  - **Agregados horarios**: cards por sensor con `summary` (`sensores: LatestHourlyDto[]`), selector de sensor + gráfica de últimas 48h vía `hourly?tipoSensor=...` (con líneas de mínimo/máximo además de la media, `showMinMax` en `SensorLineChart`), y tabla paginada **en cliente** (el endpoint `hourly` no pagina en el backend, a diferencia de `daily`)
  - **Importante:** `DailySummaryDto` NO es por tipo de sensor — es un único registro combinado por parcela/día (solo `humedadMedia`/`temperaturaMedia`, sin min/max, sin pH ni lluvia). Esa granularidad por sensor con min/max solo existe en el lado horario. No inventar una forma distinta al implementar sobre esto.
- Gráficas históricas (Chart.js vía `SensorLineChart`): temperatura, humedad, pH, lluvia — reutilizado igual en `device-panel` (una sola línea) y en `parcel-dashboard` horario (3 líneas con `showMinMax`)
- Indicador de conexión en vivo (`WebSocketService.connected()`) visible en `monitoring-live` y en `alert-list`
- Actualización en tiempo real vía WebSocket, sin recargar
- Todos los valores numéricos de sensores se redondean a 2 decimales con `DecimalPipe` (`| number: '1.0-2'`) tanto en cards como en tablas y en los datasets de Chart.js — **necesario** porque el backend puede enviar valores basura tipo `Double.MIN_VALUE` (≈ `4.9e-324`, un bug de inicialización de acumulador en el agregador de `edge-service`, no arreglado aún) que el redondeo colapsa a `0`

### `alerts`
- Tabla paginada **server-side** vía `GET /api/alerts`, con filtros: Finca, Parcela (deshabilitado hasta elegir finca — no existe endpoint de "todas las parcelas de todas las fincas"), Severidad, Estado — todos en "Todas"/"Todos" por defecto
- Resolver/ignorar alerta activa (`PUT /api/alerts/{id}/resolve|ignore`) — botones solo visibles si `estado === 'ACTIVA'`, con estilo de botón real (fondo+borde), nunca como link
- Detalle en modal al hacer click en la fila (no hace falta pantalla ni ruta aparte — `AlertResponse` ya trae todos los campos)
- Notificación en tiempo real vía STOMP: al llegar una alerta por `WebSocketService.lastAlert`, se pide el detalle completo por `GET /api/alerts/{id}` (el mensaje del topic es parcial, no se inventan campos) y se antepone a la tabla solo si estás en la página 1 y coincide con los filtros activos; la fila se resalta unos segundos
- Sin pantalla propia de umbrales — se configuran en `devices` (ver esa feature)

### `ai-models` (gestión de modelos TFLite — probablemente solo rol `ADMIN_PLATAFORMA`)
- Listado de versiones subidas (`GET /api/models`) con estado (`SUBIDO` | `ACTIVO` | `DEPRECADO`)
- Subida de nuevo modelo `.tflite` (`POST /api/models/upload`, multipart: `file` + `data` JSON con `version`/`nombre`/`descripcion`)
- Activar versión → dispara notificación OTA al edge (`POST /api/models/{id}/activate`)
- Descarga del binario para verificación manual (`GET /api/models/{id}/download`)
- Esta pantalla no aparece en la propuesta técnica original como pantalla de agricultor — confirmar con Ditmar si entra en el alcance del TFM o queda fuera; si entra, debe protegerse con `role.guard.ts` para `ADMIN_PLATAFORMA`.

---

## Tiempo Real (STOMP sobre SockJS)

**El WebSocket STOMP del Alert Service es un host distinto al resto de la API**
(`environment.alertWsUrl`, no `environment.apiUrl`). Endpoint SockJS en
`/ws`, broker en `/topic`. Cada alerta se publica en `/topic/alerts/{tenantId}`.

**Gotcha real (ya resuelto, dejar documentado):** `sockjs-client` referencia
`global` de Node.js, que no existe en el navegador — Angular 21 con
`@angular/build` (esbuild) ya no lo polyfillea automáticamente como sí hacía
Webpack en versiones viejas de Angular. Sin esto, la app entera deja de
cargar (no solo `monitoring`) porque `AuthStore` importa `WebSocketService`
para desconectar en el logout, y `AuthStore` lo usa hasta `login`. Solución:
`src/polyfills.ts` con `(window as any).global = window;`, registrado en
`angular.json` → `architect.build.options.polyfills`. Si en el futuro se
añade otra librería que dé `ReferenceError: process is not defined` o
similar, es el mismo tipo de problema — añadir el polyfill puntual ahí, no
instalar `node-polyfill-webpack-plugin` completo (innecesario para esbuild).

```bash
npm install @stomp/stompjs sockjs-client
npm install -D @types/sockjs-client
```

```ts
// core/websocket/websocket.service.ts
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

@Injectable({ providedIn: 'root' })
export class WebSocketService {
  private client?: Client;
  connected = signal(false);

  connect(tenantId: string, token: string) {
    this.client = new Client({
      webSocketFactory: () => new SockJS(`${environment.alertWsUrl}/ws`),
      connectHeaders: { Authorization: `Bearer ${token}` },
      onConnect: () => {
        this.connected.set(true);
        this.client!.subscribe(`/topic/alerts/${tenantId}`, (msg) => {
          const notification: AlertNotification = JSON.parse(msg.body);
          // patchState en AlertStore
        });
      },
      onDisconnect: () => this.connected.set(false),
    });
    this.client.activate();
  }
}
```

**Nota práctica:** el backend hoy no valida el JWT en el handshake de
conexión — puedes enviar `connectHeaders` con el token (por si se activa
validación más adelante) pero la conexión funciona igual sin él.

---

## Convenciones de Código

1. **Nombres de componentes/servicios en inglés**, copy de interfaz (labels, mensajes) en **español** — el usuario final es un agricultor español.
2. **Un SignalStore por archivo**, patrón:
```ts
export const DeviceStore = signalStore(
  { providedIn: 'root' },
  withState<DeviceState>({ devices: [], loading: false, selectedId: null }),
  withComputed(({ devices, selectedId }) => ({
    selectedDevice: computed(() => devices().find(d => d.id === selectedId())),
  })),
  withMethods((store, deviceService = inject(DeviceService)) => ({
    async loadByParcela(parcelaId: string) {
      patchState(store, { loading: true });
      const devices = await deviceService.getByParcela(parcelaId);
      patchState(store, { devices, loading: false });
    },
  })),
);
```
3. **Componentes de presentación puros donde sea posible** — reciben datos vía `input()`, emiten vía `output()`, sin inyectar stores directamente si son reutilizables entre features.
4. **`inject()` en vez de constructor injection** para todo lo nuevo.
5. **Interceptors funcionales**, no basados en clases (`HttpInterceptorFn`).
6. **Sin `any`.** Tipar siempre con los modelos de `shared/models/`.
7. **Formularios**: Reactive Forms con validadores. Evaluar Signal Forms si ya está estable en la versión de Angular usada; si no, Reactive Forms clásico es aceptable.
8. **Accesibilidad mínima**: todo icono interactivo con `aria-label`, contraste AA en la paleta custom.
9. **Iconos con Lucide**: cada icono es su propio componente standalone con selector de atributo sobre `<svg>` (no un wrapper genérico `<lucide-icon [img]>` — esa era la API vieja de `lucide-angular`). Importar la clase del icono e incluirla en `imports: []`, usar como `<svg lucideActivity class="w-5 h-5"></svg>`:
```ts
import { LucideActivity, LucideBell } from '@lucide/angular';
@Component({ imports: [LucideActivity, LucideBell], ... })
```
Para listas dinámicas (ej. items de menú con icono distinto cada uno), usar `@switch` en el template sobre un campo identificador — no se puede pasar el nombre del icono como dato y resolverlo dinámicamente, cada icono es una etiqueta HTML distinta. Ver `core/layout/sidebar.ts`/`sidebar.html` como referencia ya construida.
10. **Redondeo de valores numéricos de sensores**: siempre con `DecimalPipe` (`import { DecimalPipe } from '@angular/common'`, `{{ valor | number: '1.0-2' }}`), nunca lógica manual de redondeo. Se combina bien con `??`: `{{ (valor | number: '1.0-2') ?? '—' }}` — el pipe devuelve `null` si el valor es `null`/`undefined`, así que el fallback sigue funcionando. Aplica a cualquier `valorMedido`/`valorMedio`/`valorMinimo`/`valorMaximo`/`humedadMedia`/`temperaturaMedia` mostrado en cards, tablas o pasado a `SensorLineChart`.

---

## Trabajo Futuro (fuera de alcance del TFM, no implementar salvo que se indique)
- Internacionalización multi-idioma (por ahora solo español)
- PWA / soporte offline en el propio frontend
- Tests e2e (Playwright/Cypress) — cobertura mínima con Vitest (default del CLI en Angular 21) es suficiente para el TFM
