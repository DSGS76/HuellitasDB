/**
 * Enrutador por hash (#/ruta). Cada ruta declara qué roles pueden verla; si el
 * visitante no tiene sesión se le envía a "Ingresar" y luego vuelve a la ruta.
 * La API valida de nuevo cada permiso: esto solo organiza la interfaz.
 */
import { sesion } from "./api.js";
import type { Rol } from "./tipos.js";
import { alerta, cargando, enlace, h, vacio } from "./ui.js";

export interface Ruta {
  patron: RegExp;
  titulo: string;
  roles?: Rol[];
  vista: (parametros: string[]) => Promise<Node> | Node;
}

const rutas: Ruta[] = [];
let contenedor: HTMLElement;
let alNavegar: (ruta: string) => void = () => {};

export function registrar(...nuevas: Ruta[]): void {
  rutas.push(...nuevas);
}

export function rutaActual(): string {
  return location.hash.replace(/^#/, "") || "/";
}

export function ir(ruta: string): void {
  if (rutaActual() === ruta) void mostrar();
  else location.hash = ruta;
}

export function iniciar(destino: HTMLElement, cambio: (ruta: string) => void): void {
  contenedor = destino;
  alNavegar = cambio;
  window.addEventListener("hashchange", () => void mostrar());
  void mostrar();
}

let version = 0;

export async function mostrar(): Promise<void> {
  const ruta = rutaActual();
  const [camino] = ruta.split("?");
  const miVersion = ++version;
  alNavegar(camino);

  const encontrada = rutas.find((r) => r.patron.test(camino));
  if (!encontrada) {
    pintar(vacio("Esta página no existe", "Revisa la dirección o vuelve al catálogo.", enlace("Ir al catálogo", "/", "boton boton-primario")), "Página no encontrada");
    return;
  }
  const actual = sesion();
  if (encontrada.roles && !actual) {
    location.hash = `/ingresar?volver=${encodeURIComponent(ruta)}`;
    return;
  }
  if (encontrada.roles && actual && !encontrada.roles.includes(actual.rol)) {
    pintar(vacio("Tu cuenta no tiene acceso a este módulo", "Ingresa con una cuenta que tenga el rol adecuado.", enlace("Cambiar de cuenta", "/ingresar", "boton boton-primario")), "Sin acceso");
    return;
  }

  contenedor.replaceChildren(cargando());
  try {
    const parametros = camino.match(encontrada.patron)?.slice(1) ?? [];
    const nodo = await encontrada.vista(parametros);
    if (miVersion !== version) return; // el usuario ya navegó a otra parte
    pintar(nodo, encontrada.titulo);
  } catch (error) {
    if (miVersion !== version) return;
    pintar(h("div", { class: "vista-error" }, h("h1", { tabindex: "-1" }, "No se pudo cargar esta página"), alerta(error)), encontrada.titulo);
  }
}

function pintar(nodo: Node, titulo: string): void {
  contenedor.replaceChildren(nodo);
  document.title = `${titulo} | HuellitasDB`;
  const h1 = contenedor.querySelector<HTMLElement>("h1");
  h1?.focus({ preventScroll: true });
  window.scrollTo({ top: 0 });
}

export function parametroConsulta(nombre: string): string | null {
  const [, consulta] = rutaActual().split("?");
  return new URLSearchParams(consulta ?? "").get(nombre);
}
