import { HttpErrorResponse } from '@angular/common/http';

/**
 * Extrae el mensaje de error real del backend (formato de GlobalExceptionHandler:
 * { status, error: "mensaje" } o { status, errores: { campo: "mensaje" } } para
 * errores de validación). Cae al mensaje genérico si la forma no coincide
 * (errores de red, 500 sin cuerpo JSON, etc.).
 */
export function extractErrorMessage(error: unknown, fallback: string): string {
  if (!(error instanceof HttpErrorResponse)) return fallback;

  const body = error.error;
  if (typeof body?.error === 'string') return body.error;

  if (body?.errores && typeof body.errores === 'object') {
    const primerError = Object.values(body.errores)[0];
    if (typeof primerError === 'string') return primerError;
  }

  return fallback;
}
