/**
 * Componentes de interfaz reutilizables, construidos con el DOM (sin frameworks).
 * Todo el texto que viene de la base de datos se inserta con textContent, nunca
 * como HTML, para que un nombre o una descripción no puedan inyectar código.
 */
import { mensajeDe } from "./api.js";

type Hijo = Node | string | number | null | undefined | false | Hijo[];
type Atributos = Record<string, unknown>;

export function h<K extends keyof HTMLElementTagNameMap>(
  etiqueta: K,
  atributos: Atributos = {},
  ...hijos: Hijo[]
): HTMLElementTagNameMap[K] {
  const el = document.createElement(etiqueta);
  for (const [clave, valor] of Object.entries(atributos)) {
    if (valor === null || valor === undefined || valor === false) continue;
    if (clave.startsWith("on") && typeof valor === "function") {
      el.addEventListener(clave.slice(2).toLowerCase(), valor as EventListener);
    } else if (clave === "class") {
      el.className = String(valor);
    } else if (valor === true) {
      el.setAttribute(clave, "");
    } else {
      el.setAttribute(clave, String(valor));
    }
  }
  agregar(el, hijos);
  return el;
}

function agregar(padre: Node, hijos: Hijo[]): void {
  for (const hijo of hijos) {
    if (hijo === null || hijo === undefined || hijo === false) continue;
    if (Array.isArray(hijo)) agregar(padre, hijo);
    else padre.appendChild(hijo instanceof Node ? hijo : document.createTextNode(String(hijo)));
  }
}

/** Ícono SVG fijo (contenido constante, no viene de la API). */
export function icono(nombre: "huella" | "cerrar" | "buscar"): SVGSVGElement {
  const trazos: Record<string, string> = {
    huella:
      '<ellipse cx="7" cy="9" rx="2.2" ry="2.8"/><ellipse cx="12" cy="6.5" rx="2.2" ry="2.8"/>' +
      '<ellipse cx="17" cy="9" rx="2.2" ry="2.8"/><path d="M12 12c-3 0-5.5 3.2-5.5 5.6 0 1.6 1.3 2.4 2.8 2.4 1.1 0 1.7-.6 2.7-.6s1.6.6 2.7.6c1.5 0 2.8-.8 2.8-2.4C17.5 15.2 15 12 12 12z"/>',
    cerrar: '<path d="M6 6l12 12M18 6L6 18" stroke="currentColor" stroke-width="2" stroke-linecap="round" fill="none"/>',
    buscar:
      '<circle cx="11" cy="11" r="6.5" stroke="currentColor" stroke-width="2" fill="none"/><path d="M16 16l4 4" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>',
  };
  const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
  svg.setAttribute("viewBox", "0 0 24 24");
  svg.setAttribute("aria-hidden", "true");
  svg.setAttribute("class", `icono icono-${nombre}`);
  svg.innerHTML = trazos[nombre];
  return svg;
}

// ── Formatos ────────────────────────────────────────────────────────────────

/** Código del animal con 4 dígitos, como en la placa del collar: #0007. */
export function codigoAnimal(id: number): string {
  return `#${String(id).padStart(4, "0")}`;
}

export function fecha(iso: string | null | undefined): HTMLElement {
  return h("time", { class: "dato-mono", datetime: iso ?? undefined }, iso ?? "Sin fecha");
}

export function diasDesde(iso: string): number {
  const inicio = new Date(`${iso}T00:00:00`);
  const hoy = new Date();
  hoy.setHours(0, 0, 0, 0);
  return Math.max(0, Math.round((hoy.getTime() - inicio.getTime()) / 86_400_000));
}

export function edadTexto(anios: number | null | undefined): string {
  if (anios === null || anios === undefined) return "Edad desconocida";
  if (anios < 1) {
    const meses = Math.max(1, Math.round(anios * 12));
    return meses === 1 ? "1 mes" : `${meses} meses`;
  }
  const redondeado = Math.round(anios * 10) / 10;
  return `${String(redondeado).replace(".", ",")} ${redondeado === 1 ? "año" : "años"}`;
}

export function edadDesdeFecha(iso: string | null): number | null {
  return iso ? diasDesde(iso) / 365.25 : null;
}

// ── Piezas de identidad ─────────────────────────────────────────────────────

/** La placa de collar: el elemento distintivo de la interfaz. */
export function placa(id: number, variante: "normal" | "grande" = "normal"): HTMLElement {
  return h(
    "span",
    { class: `placa placa-${variante}`, title: `Código del animal ${id}` },
    h("span", { class: "placa-orificio", "aria-hidden": "true" }),
    h("span", { class: "placa-codigo" }, codigoAnimal(id)),
  );
}

const TONOS: Record<string, string> = {
  Disponible: "ok", Sano: "ok", Aprobada: "ok",
  "En proceso": "alerta", "En recuperación": "alerta", Pendiente: "alerta",
  "En tratamiento": "info",
  Crítico: "grave", Rechazada: "grave",
  Adoptado: "neutro", "No disponible": "neutro", Cancelada: "neutro",
};

export function estado(valor: string | null | undefined): HTMLElement {
  const texto = valor ?? "Sin estado";
  return h("span", { class: `estado estado-${TONOS[texto] ?? "neutro"}` }, texto);
}

/** Recuadro de especie + inicial cuando la foto no existe o no carga. */
export function retrato(nombre: string, especie: string, urlFoto: string | null, grande = false): HTMLElement {
  const clase = `retrato ${grande ? "retrato-grande" : ""} especie-${normalizar(especie)}`;
  const inicial = h("span", { class: "retrato-inicial", "aria-hidden": "true" }, nombre.charAt(0).toUpperCase());
  const contenedor = h("div", { class: clase }, inicial);
  if (urlFoto) {
    const img = h("img", { src: urlFoto, alt: `Foto de ${nombre}`, loading: "lazy" });
    img.addEventListener("load", () => contenedor.classList.add("con-foto"));
    img.addEventListener("error", () => img.remove());
    contenedor.appendChild(img);
  }
  return contenedor;
}

export function normalizar(texto: string): string {
  return texto.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase().replace(/\s+/g, "-");
}

// ── Estados de carga, vacío y error ─────────────────────────────────────────

export function cargando(texto = "Cargando…"): HTMLElement {
  return h("p", { class: "cargando", role: "status" }, h("span", { class: "punto", "aria-hidden": "true" }), texto);
}

export function vacio(titulo: string, detalle?: string, accion?: Node): HTMLElement {
  return h("div", { class: "vacio" }, h("p", { class: "vacio-titulo" }, titulo), detalle && h("p", {}, detalle), accion);
}

/** Muestra al usuario el mensaje exacto que devuelve la API (R6). */
export function alerta(error: unknown): HTMLElement {
  return h("div", { class: "alerta", role: "alert" }, h("p", { class: "alerta-mensaje" }, mensajeDe(error)));
}

// ── Avisos breves (toast) ───────────────────────────────────────────────────

export function aviso(texto: string, tipo: "exito" | "error" = "exito"): void {
  const region = document.getElementById("avisos");
  if (!region) return;
  const nodo = h("div", { class: `aviso aviso-${tipo}` }, texto);
  region.appendChild(nodo);
  window.setTimeout(() => {
    nodo.classList.add("saliendo");
    window.setTimeout(() => nodo.remove(), 250);
  }, 4200);
}

// ── Diálogos ────────────────────────────────────────────────────────────────

export function dialogo(titulo: string, contenido: Node, descripcion?: string): HTMLDialogElement {
  const cerrar = h("button", { type: "button", class: "boton-icono", "aria-label": "Cerrar" }, icono("cerrar"));
  const dlg = h(
    "dialog",
    { class: "dialogo", "aria-labelledby": "dialogo-titulo" },
    h(
      "header",
      { class: "dialogo-cabecera" },
      h("div", {}, h("h2", { id: "dialogo-titulo" }, titulo), descripcion && h("p", { class: "dialogo-descripcion" }, descripcion)),
      cerrar,
    ),
    contenido,
  );
  cerrar.addEventListener("click", () => dlg.close());
  dlg.addEventListener("close", () => dlg.remove());
  dlg.addEventListener("click", (e) => {
    if (e.target === dlg) dlg.close(); // clic en el fondo
  });
  document.body.appendChild(dlg);
  dlg.showModal();
  return dlg;
}

export function confirmar(titulo: string, detalle: string, textoAccion: string, peligro = false): Promise<boolean> {
  return new Promise((resolver) => {
    let resultado = false;
    const aceptar = h("button", { type: "button", class: peligro ? "boton boton-peligro" : "boton boton-primario" }, textoAccion);
    const cancelar = h("button", { type: "button", class: "boton boton-secundario" }, "Volver");
    const dlg = dialogo(titulo, h("div", { class: "dialogo-cuerpo" }, h("p", {}, detalle), h("div", { class: "acciones" }, cancelar, aceptar)));
    aceptar.addEventListener("click", () => {
      resultado = true;
      dlg.close();
    });
    cancelar.addEventListener("click", () => dlg.close());
    dlg.addEventListener("close", () => resolver(resultado));
  });
}

// ── Formularios ─────────────────────────────────────────────────────────────

export interface Opcion {
  valor: string;
  etiqueta: string;
}

export interface Campo {
  nombre: string;
  etiqueta: string;
  tipo?: "text" | "email" | "tel" | "date" | "number" | "password" | "textarea" | "select" | "url";
  opciones?: Opcion[];
  requerido?: boolean;
  numerico?: boolean;
  ayuda?: string;
  mono?: boolean;
  ancho?: "completo";
  min?: number | string;
  max?: number | string;
  longitudMinima?: number;
  patron?: string;
  /** Mensaje que se muestra debajo del campo cuando el dato no cumple la regla. */
  mensajeInvalido?: string;
  autocompletar?: string;
}

interface OpcionesFormulario {
  textoEnviar: string;
  textoEnviando?: string;
  principal?: boolean;
  alEnviar: (datos: Record<string, unknown>) => Promise<void>;
  extra?: Node;
}

let contadorCampos = 0;

export function formulario(campos: Campo[], valores: Record<string, unknown>, opciones: OpcionesFormulario): HTMLFormElement {
  const zonaError = h("div", { class: "zona-error" });
  const enviar = h("button", { type: "submit", class: opciones.principal ? "boton boton-accion" : "boton boton-primario" }, opciones.textoEnviar);

  const form = h(
    "form",
    { class: "formulario", novalidate: true },
    opciones.extra,
    h("div", { class: "rejilla-campos" }, campos.map((c) => campoFormulario(c, valores[c.nombre]))),
    zonaError,
    h("div", { class: "acciones" }, enviar),
  );

  form.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    zonaError.replaceChildren();
    if (!validarCampos(form, campos)) return;
    const datos: Record<string, unknown> = {};
    for (const c of campos) {
      const control = form.elements.namedItem(c.nombre) as HTMLInputElement | null;
      const texto = control?.value.trim() ?? "";
      datos[c.nombre] = texto === "" ? null : c.numerico || c.tipo === "number" ? Number(texto) : texto;
    }
    enviar.disabled = true;
    enviar.textContent = opciones.textoEnviando ?? "Guardando…";
    try {
      await opciones.alEnviar(datos);
    } catch (error) {
      zonaError.replaceChildren(alerta(error));
    } finally {
      enviar.disabled = false;
      enviar.textContent = opciones.textoEnviar;
    }
  });
  return form;
}

function campoFormulario(c: Campo, valor: unknown): HTMLElement {
  const id = `campo-${++contadorCampos}`;
  const texto = valor === null || valor === undefined ? "" : String(valor);
  const comunes = {
    id,
    name: c.nombre,
    required: c.requerido,
    class: c.mono ? "control dato-mono" : "control",
    "aria-describedby": c.ayuda ? `${id}-ayuda` : undefined,
    autocomplete: c.autocompletar,
  };
  let control: HTMLElement;
  if (c.tipo === "textarea") {
    control = h("textarea", { ...comunes, rows: 3 }, texto);
  } else if (c.tipo === "select") {
    control = h(
      "select",
      comunes,
      h("option", { value: "" }, c.requerido ? "Selecciona una opción" : "Sin especificar"),
      (c.opciones ?? []).map((o) => h("option", { value: o.valor, selected: o.valor === texto }, o.etiqueta)),
    );
  } else {
    control = h("input", {
      ...comunes,
      type: c.tipo ?? "text",
      value: texto,
      min: c.min,
      max: c.max,
      minlength: c.longitudMinima,
      pattern: c.patron,
      inputmode: c.patron === PATRON_TELEFONO ? "numeric" : undefined,
    });
  }
  // Al corregir el dato desaparece el mensaje de error de ese campo.
  control.addEventListener("input", () => limpiarError(control));
  control.addEventListener("change", () => limpiarError(control));
  return h(
    "div",
    { class: c.ancho === "completo" || c.tipo === "textarea" ? "campo campo-completo" : "campo" },
    h("label", { for: id }, c.etiqueta, c.requerido ? "" : h("span", { class: "opcional" }, " (opcional)")),
    control,
    c.ayuda && h("p", { class: "ayuda", id: `${id}-ayuda` }, c.ayuda),
    h("p", { class: "error-campo", id: `${id}-error`, hidden: true }),
  );
}

/** Mensaje específico para el dato inválido: qué campo falla y cómo corregirlo. */
function mensajeCampo(c: Campo, control: HTMLInputElement): string {
  if (control.validity.valueMissing) return `Completa el campo "${c.etiqueta}"`;
  if (c.mensajeInvalido) return c.mensajeInvalido;
  if (control.validity.typeMismatch && c.tipo === "email") return "Escribe un correo válido, por ejemplo nombre@dominio.com";
  if (control.validity.typeMismatch && c.tipo === "url") return "Escribe un enlace completo que empiece por http:// o https://";
  if (control.validity.tooShort) return `"${c.etiqueta}" debe tener al menos ${c.longitudMinima} caracteres`;
  if (control.validity.rangeUnderflow) return `"${c.etiqueta}" debe ser como mínimo ${c.min}`;
  if (control.validity.rangeOverflow) return `"${c.etiqueta}" debe ser como máximo ${c.max}`;
  return control.validationMessage;
}

function mostrarError(control: HTMLElement, mensaje: string): void {
  const error = document.getElementById(`${control.id}-error`);
  if (!error) return;
  error.textContent = mensaje;
  error.hidden = false;
  control.setAttribute("aria-invalid", "true");
  const descripciones = (control.getAttribute("aria-describedby") ?? "").split(" ").filter(Boolean);
  if (!descripciones.includes(error.id)) control.setAttribute("aria-describedby", [...descripciones, error.id].join(" "));
}

function limpiarError(control: HTMLElement): void {
  const error = document.getElementById(`${control.id}-error`);
  if (error) error.hidden = true;
  control.removeAttribute("aria-invalid");
}

/** Valida en el navegador antes de llamar a la API; devuelve false si algún campo falla. */
function validarCampos(form: HTMLFormElement, campos: Campo[]): boolean {
  let primero: HTMLElement | null = null;
  for (const c of campos) {
    const control = form.elements.namedItem(c.nombre) as HTMLInputElement | null;
    if (!control) continue;
    if (control.checkValidity()) {
      limpiarError(control);
    } else {
      mostrarError(control, mensajeCampo(c, control));
      primero ??= control;
    }
  }
  primero?.focus();
  return primero === null;
}

/** Fecha de hoy menos N años, en formato AAAA-MM-DD (para el max de un input date). */
export function haceAnios(anios: number): string {
  const d = new Date();
  d.setFullYear(d.getFullYear() - anios);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}

/** Mismas reglas que los CHECK de la base de datos, para avisar antes de enviar. */
export const PATRON_TELEFONO = "[0-9]{7,15}";
export const PATRON_URL = "https?://.+";
export const PATRON_CORREO = String.raw`[^@\s]+@[^@\s]+\.[^@\s]+`;
export const PATRON_CLAVE = ".{8,}";
export const CORREO_INVALIDO = "Escribe un correo válido, por ejemplo nombre@dominio.com";

// ── Tablas (se convierten en fichas apiladas en pantallas pequeñas) ─────────

export interface Columna<T> {
  titulo: string;
  valor: (fila: T) => Node | string | number | null;
  clase?: string;
}

export function tabla<T>(columnas: Columna<T>[], filas: T[], acciones?: (fila: T) => Node[]): HTMLElement {
  const encabezados = [...columnas.map((c) => h("th", { scope: "col", class: c.clase }, c.titulo))];
  if (acciones) encabezados.push(h("th", { scope: "col", class: "col-acciones" }, h("span", { class: "solo-lectores" }, "Acciones")));
  return h(
    "div",
    { class: "tabla-marco" },
    h(
      "table",
      { class: "tabla" },
      h("thead", {}, h("tr", {}, encabezados)),
      h(
        "tbody",
        {},
        filas.map((fila) =>
          h(
            "tr",
            {},
            columnas.map((c) => h("td", { "data-etiqueta": c.titulo, class: c.clase }, c.valor(fila) ?? "")),
            acciones && h("td", { class: "col-acciones" }, h("div", { class: "acciones-fila" }, acciones(fila))),
          ),
        ),
      ),
    ),
  );
}

export function boton(texto: string, alHacerClic: () => void, variante: "accion" | "primario" | "secundario" | "peligro" | "texto" = "secundario"): HTMLButtonElement {
  return h("button", { type: "button", class: `boton boton-${variante}`, onclick: alHacerClic }, texto);
}

export function enlace(texto: string, ruta: string, clase = "enlace"): HTMLAnchorElement {
  return h("a", { href: `#${ruta}`, class: clase }, texto);
}

export function encabezado(titulo: string, detalle?: string | Node, accion?: Node): HTMLElement {
  return h(
    "header",
    { class: "encabezado-vista" },
    h("div", {}, h("h1", { tabindex: "-1" }, titulo), detalle && h("p", { class: "encabezado-detalle" }, detalle)),
    accion,
  );
}
