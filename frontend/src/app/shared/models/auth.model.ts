export type Rol = 'ADMIN_PLATAFORMA' | 'AGRICULTOR';

export interface TokenResponse {
  token: string;
  tipo: string;
  expiresIn: number;
  tenantId: string;
  rol: Rol;
  nombre: string;
}

export interface UserResponse {
  id: string;
  email: string;
  nombre: string;
  apellidos: string;
  rol: Rol;
  tenantId: string;
  createdAt: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
  nombre: string;
  apellidos: string;
  nombreExplotacion: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface UpdateProfileRequest {
  nombre: string;
  apellidos: string;
}
