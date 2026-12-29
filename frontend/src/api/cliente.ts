const BASE = '/api/v1';
const CLAVE = 'redu.token';

let token = localStorage.getItem(CLAVE);
let alCaducar = () => {};

export const hayToken = () => token !== null;

export function guardarToken(nuevo: string | null) {
  token = nuevo;
  if (nuevo) localStorage.setItem(CLAVE, nuevo);
  else localStorage.removeItem(CLAVE);
}

export function alCaducarSesion(accion: () => void) {
  alCaducar = accion;
}

export class ErrorApi extends Error {
  constructor(
    readonly estado: number,
    mensaje: string,
    /** Mensaje por campo, cuando falla la validación de un formulario. */
    readonly campos: Record<string, string> = {},
  ) {
    super(mensaje);
  }
}

export function mensajeDe(error: unknown) {
  return error instanceof ErrorApi ? error.message : 'Algo salió mal. Inténtalo de nuevo.';
}

export async function pedir(ruta: string, init: RequestInit = {}): Promise<Response> {
  const cabeceras = new Headers(init.headers);
  if (token) cabeceras.set('Authorization', `Bearer ${token}`);
  let respuesta: Response;
  try {
    respuesta = await fetch(BASE + ruta, { ...init, headers: cabeceras });
  } catch (causa) {
    if (init.signal?.aborted) throw causa;
    throw new ErrorApi(0, 'No pudimos conectar con RedU. Revisa tu conexión.');
  }
  if (respuesta.ok) return respuesta;
  if (respuesta.status === 401 && token && !ruta.startsWith('/auth/')) alCaducar();
  const problema = await respuesta.json().catch(() => ({}));
  const generico = respuesta.status === 403 ? 'No tienes permiso para hacer esto.' : 'Algo salió mal. Inténtalo de nuevo.';
  throw new ErrorApi(respuesta.status, problema.detail ?? generico, problema.errores);
}

async function json<T>(metodo: string, ruta: string, cuerpo?: unknown, signal?: AbortSignal): Promise<T> {
  const init: RequestInit = { method: metodo, signal };
  if (cuerpo instanceof FormData) init.body = cuerpo;
  else if (cuerpo !== undefined) {
    init.body = JSON.stringify(cuerpo);
    init.headers = { 'Content-Type': 'application/json' };
  }
  const respuesta = await pedir(ruta, init);
  return respuesta.status === 204 ? (undefined as T) : respuesta.json();
}

export const api = {
  get: <T>(ruta: string, signal?: AbortSignal) => json<T>('GET', ruta, undefined, signal),
  post: <T = void>(ruta: string, cuerpo?: unknown) => json<T>('POST', ruta, cuerpo),
  put: <T = void>(ruta: string, cuerpo?: unknown) => json<T>('PUT', ruta, cuerpo),
  patch: <T = void>(ruta: string, cuerpo?: unknown) => json<T>('PATCH', ruta, cuerpo),
  borrar: <T = void>(ruta: string) => json<T>('DELETE', ruta),
};

/** Arma "?a=1&b=2" sin los valores vacíos. */
export function consulta(valores: Record<string, string | number | boolean | null | undefined>) {
  const params = new URLSearchParams();
  for (const [clave, valor] of Object.entries(valores)) {
    if (valor !== undefined && valor !== null && valor !== '') params.set(clave, String(valor));
  }
  return params.size ? `?${params}` : '';
}

export function formulario(datos: unknown, imagen: File | null) {
  const cuerpo = new FormData();
  cuerpo.append('datos', new Blob([JSON.stringify(datos)], { type: 'application/json' }));
  if (imagen) cuerpo.append('imagen', imagen);
  return cuerpo;
}

export function soloImagen(imagen: File) {
  const cuerpo = new FormData();
  cuerpo.append('imagen', imagen);
  return cuerpo;
}
