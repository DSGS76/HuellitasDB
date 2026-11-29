/**
 * Punto de entrada de la interfaz web de HuellitasDB.
 * Arma la barra superior según el rol de la sesión y registra las rutas
 * de cada módulo: catálogo público, adoptante, clínico, administración y reportes.
 */
import { alCambiarSesion, cerrarSesion, sesion } from "./api.js";
import { iniciar, ir, registrar } from "./enrutador.js";
import type { Rol } from "./tipos.js";
import { h, icono } from "./ui.js";
import { vistaCatalogo } from "./vistas/catalogo.js";
import { vistaFicha } from "./vistas/ficha.js";
import { vistaIngresar, vistaRegistro, vistaRegistroVeterinario } from "./vistas/acceso.js";
import { vistaCuentas } from "./vistas/cuentas.js";
import { vistaMiPerfil, vistaMisSolicitudes } from "./vistas/adoptante.js";
import { vistaSolicitudes } from "./vistas/solicitudes.js";
import { vistaAdministracion } from "./vistas/administracion.js";
import { vistaClinica } from "./vistas/clinica.js";
import { vistaReportes } from "./vistas/reportes.js";

export const NOMBRE_ROL: Record<Rol, string> = {
  ROLE_ADOPTANTE: "Adoptante",
  ROLE_VETERINARIO: "Veterinario",
  ROLE_COORDINADOR: "Coordinación",
  ROLE_REPORTES: "Reportes",
};

interface Modulo {
  texto: string;
  ruta: string;
  prefijo: string;
}

function modulosDe(rol: Rol | null): Modulo[] {
  const catalogo = { texto: "Catálogo", ruta: "/", prefijo: "/" };
  switch (rol) {
    case "ROLE_ADOPTANTE":
      return [
        catalogo,
        { texto: "Mis solicitudes", ruta: "/mis-solicitudes", prefijo: "/mis-solicitudes" },
        { texto: "Mi perfil", ruta: "/mi-perfil", prefijo: "/mi-perfil" },
      ];
    case "ROLE_VETERINARIO":
      return [
        catalogo,
        { texto: "Módulo clínico", ruta: "/clinica", prefijo: "/clinica" },
        { texto: "Reportes", ruta: "/reportes", prefijo: "/reportes" },
      ];
    case "ROLE_COORDINADOR":
      return [
        catalogo,
        { texto: "Solicitudes", ruta: "/solicitudes", prefijo: "/solicitudes" },
        { texto: "Administración", ruta: "/admin/animales", prefijo: "/admin" },
        { texto: "Reportes", ruta: "/reportes", prefijo: "/reportes" },
      ];
    case "ROLE_REPORTES":
      return [catalogo, { texto: "Reportes", ruta: "/reportes", prefijo: "/reportes" }];
    default:
      return [catalogo];
  }
}

const barra = document.getElementById("barra") as HTMLElement;
const principal = document.getElementById("principal") as HTMLElement;
let rutaVisible = "/";

function pintarBarra(): void {
  const actual = sesion();
  const enlaces = modulosDe(actual?.rol ?? null).map((m) => {
    const activo =
      m.prefijo === "/" ? rutaVisible === "/" || rutaVisible.startsWith("/animal/") : rutaVisible.startsWith(m.prefijo);
    return h("a", { href: `#${m.ruta}`, class: "modulo", "aria-current": activo ? "page" : undefined }, m.texto);
  });

  const cuenta = actual
    ? h(
        "div",
        { class: "cuenta" },
        h("span", { class: "cuenta-datos" }, h("span", { class: "cuenta-rol" }, NOMBRE_ROL[actual.rol]), h("span", { class: "cuenta-correo" }, actual.correo)),
        h(
          "button",
          {
            type: "button",
            class: "boton boton-barra",
            onclick: () => {
              cerrarSesion();
              ir("/");
            },
          },
          "Salir",
        ),
      )
    : h(
        "div",
        { class: "cuenta" },
        h("a", { href: "#/ingresar", class: "boton boton-barra" }, "Ingresar"),
        h("a", { href: "#/registro", class: "boton boton-accion boton-compacto" }, "Crear cuenta"),
      );

  barra.replaceChildren(
    h(
      "div",
      { class: "barra-interior" },
      h("a", { href: "#/", class: "marca", "aria-label": "HuellitasDB, ir al catálogo" }, icono("huella"), h("span", {}, "Huellitas", h("b", {}, "DB"))),
      h("nav", { class: "modulos", "aria-label": "Módulos" }, enlaces),
      cuenta,
    ),
  );
}

registrar(
  { patron: /^\/$/, titulo: "Catálogo", vista: vistaCatalogo },
  { patron: /^\/animal\/(\d+)$/, titulo: "Ficha del animal", vista: ([id]) => vistaFicha(Number(id)) },
  { patron: /^\/ingresar$/, titulo: "Ingresar", vista: vistaIngresar },
  { patron: /^\/registro$/, titulo: "Crear cuenta", vista: vistaRegistro },
  { patron: /^\/registro-veterinario$/, titulo: "Cuenta de veterinario", vista: vistaRegistroVeterinario },
  { patron: /^\/mis-solicitudes$/, titulo: "Mis solicitudes", roles: ["ROLE_ADOPTANTE"], vista: vistaMisSolicitudes },
  { patron: /^\/mi-perfil$/, titulo: "Mi perfil", roles: ["ROLE_ADOPTANTE"], vista: vistaMiPerfil },
  { patron: /^\/solicitudes$/, titulo: "Solicitudes de adopción", roles: ["ROLE_COORDINADOR"], vista: vistaSolicitudes },
  { patron: /^\/admin\/([a-z]+)$/, titulo: "Administración", roles: ["ROLE_COORDINADOR"], vista: ([entidad]) => (entidad === "cuentas" ? vistaCuentas() : vistaAdministracion(entidad)) },
  { patron: /^\/clinica$/, titulo: "Módulo clínico", roles: ["ROLE_VETERINARIO"], vista: vistaClinica },
  { patron: /^\/reportes$/, titulo: "Reportes", roles: ["ROLE_COORDINADOR", "ROLE_VETERINARIO", "ROLE_REPORTES"], vista: vistaReportes },
);

alCambiarSesion(pintarBarra);

iniciar(principal, (ruta) => {
  rutaVisible = ruta;
  pintarBarra();
});
