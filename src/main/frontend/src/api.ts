/**
 * Cliente de la API REST.
 *
 * - Agrega el token JWT (Authorization: Bearer ...) a cada petición.
 * - Convierte las respuestas de error en ErrorApi con el "mensaje" que envía el
 *   backend (formato ApiError), para mostrarlo tal cual al usuario (R6).
 * - Guarda la sesión en localStorage para no perderla al recargar la página.
 */
import type { LoginResponse, Rol, Sesion } from "./tipos.js";

export class ErrorApi extends Error {
  constructor(public readonly estado: number, mensaje: string) {
    super(mensaje);
    this.name = "ErrorApi";
  }
}

interface SesionGuardada {
  token: string;
  usuario: Sesion;
}

const CLAVE_SESION = "huellitas.sesion";
// La página se sirve en /huellitasdb/ y la API en /huellitasdb/api/
const BASE_API = new URL("api/", document.baseURI);

let guardada: SesionGuardada | null = leerSesion();
const oyentes = new Set<() => void>();

function leerSesion(): SesionGuardada | null {
  try {
    const texto = localStorage.getItem(CLAVE_SESION);
    return texto ? (JSON.parse(texto) as SesionGuardada) : null;
  } catch {
    return null;
  }
}

function escribirSesion(valor: SesionGuardada | null): void {
  guardada = valor;
  try {
    if (valor) localStorage.setItem(CLAVE_SESION, JSON.stringify(valor));
    else localStorage.removeItem(CLAVE_SESION);
  } catch {
    // Sin almacenamiento (modo privado): la sesión dura mientras la pestaña esté abierta.
  }
  oyentes.forEach((fn) => fn());
}

export function sesion(): Sesion | null {
  return guardada?.usuario ?? null;
}

export function tieneRol(...roles: Rol[]): boolean {
  const actual = sesion();
  return actual !== null && roles.includes(actual.rol);
}

export function alCambiarSesion(fn: () => void): void {
  oyentes.add(fn);
}

export function cerrarSesion(): void {
  escribirSesion(null);
}

type Parametros = Record<string, string | number | null | undefined>;

interface Opciones {
  metodo?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
  cuerpo?: unknown;
  params?: Parametros;
}

export async function api<T>(ruta: string, opciones: Opciones = {}): Promise<T> {
  const url = new URL(ruta.replace(/^\//, ""), BASE_API);
  for (const [clave, valor] of Object.entries(opciones.params ?? {})) {
    if (valor !== null && valor !== undefined && valor !== "") url.searchParams.set(clave, String(valor));
  }

  const headers: Record<string, string> = { Accept: "application/json" };
  if (opciones.cuerpo !== undefined) headers["Content-Type"] = "application/json";
  if (guardada) headers.Authorization = `Bearer ${guardada.token}`;

  let respuesta: Response;
  try {
    respuesta = await fetch(url, {
      method: opciones.metodo ?? "GET",
      headers,
      body: opciones.cuerpo === undefined ? undefined : JSON.stringify(opciones.cuerpo),
    });
  } catch {
    throw new ErrorApi(0, "No hay conexión con la API. Revisa que el servidor de HuellitasDB esté encendido.");
  }

  const texto = respuesta.status === 204 ? "" : await respuesta.text();
  let datos: unknown = undefined;
  if (texto) {
    try {
      datos = JSON.parse(texto);
    } catch {
      datos = undefined;
    }
  }

  if (!respuesta.ok) {
    const mensaje =
      (datos as { mensaje?: string } | undefined)?.mensaje ?? `La API respondió con el código ${respuesta.status}`;
    // Token vencido o de una cuenta desactivada: se cierra la sesión local.
    if (respuesta.status === 401 && guardada) escribirSesion(null);
    throw new ErrorApi(respuesta.status, mensaje);
  }
  return datos as T;
}

export async function iniciarSesion(correo: string, password: string): Promise<Sesion> {
  const r = await api<LoginResponse>("auth/login", { metodo: "POST", cuerpo: { correo, password } });
  escribirSesion({ token: r.token, usuario: r.usuario });
  return r.usuario;
}

export async function registrarAdoptante(datos: Record<string, unknown>): Promise<Sesion> {
  const r = await api<LoginResponse>("auth/registro", { metodo: "POST", cuerpo: datos });
  escribirSesion({ token: r.token, usuario: r.usuario });
  return r.usuario;
}

export function mensajeDe(error: unknown): string {
  if (error instanceof ErrorApi) return error.message;
  if (error instanceof Error) return error.message;
  return "Ocurrió un error inesperado";
}
