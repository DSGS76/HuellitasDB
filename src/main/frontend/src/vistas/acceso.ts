/**
 * Inicio de sesión (POST /api/auth/login) y autoregistro de adoptantes
 * (POST /api/auth/registro, RF-06). Las cuentas de prueba del script SQL se
 * listan para entrar con un clic durante la demostración.
 */
import { iniciarSesion, registrarAdoptante } from "../api.js";
import { ir, parametroConsulta } from "../enrutador.js";
import type { Rol, Sesion } from "../tipos.js";
import { alerta, aviso, enlace, formulario, h, haceAnios, PATRON_TELEFONO, PATRON_CORREO, PATRON_CLAVE, CORREO_INVALIDO } from "../ui.js";

const CLAVE_PRUEBA = "Huellitas2026*";

const CUENTAS_PRUEBA: { correo: string; nombre: string; rol: string }[] = [
  { correo: "laura.martinez@gmail.com", nombre: "Laura Martínez", rol: "Adoptante" },
  { correo: "andres.perez@gmail.com", nombre: "Andrés Pérez", rol: "Adoptante" },
  { correo: "mf.ruiz@huellitas.co", nombre: "María Fernanda Ruiz", rol: "Veterinaria" },
  { correo: "coordinador@huellitas.co", nombre: "Coordinación de adopciones", rol: "Coordinador" },
  { correo: "reportes@huellitas.co", nombre: "Panel de reportes", rol: "Solo lectura" },
];

const INICIO_POR_ROL: Record<Rol, string> = {
  ROLE_ADOPTANTE: "/",
  ROLE_VETERINARIO: "/clinica",
  ROLE_COORDINADOR: "/solicitudes",
  ROLE_REPORTES: "/reportes",
};

function continuar(usuario: Sesion): void {
  const volver = parametroConsulta("volver");
  ir(volver && volver.startsWith("/") ? volver : INICIO_POR_ROL[usuario.rol]);
}

export function vistaIngresar(): Node {
  const form = formulario(
    [
      { nombre: "correo", etiqueta: "Correo", tipo: "email", requerido: true, autocompletar: "username", ancho: "completo" },
      { nombre: "password", etiqueta: "Contraseña", tipo: "password", requerido: true, autocompletar: "current-password", ancho: "completo" },
    ],
    {},
    {
      textoEnviar: "Ingresar",
      textoEnviando: "Ingresando…",
      alEnviar: async (datos) => {
        const usuario = await iniciarSesion(String(datos.correo), String(datos.password));
        aviso(`Sesión iniciada como ${usuario.correo}`);
        continuar(usuario);
      },
    },
  );

  const errorPrueba = h("div", { class: "zona-error" });
  const cuentas = h(
    "ul",
    { class: "cuentas-prueba" },
    CUENTAS_PRUEBA.map((c) =>
      h(
        "li",
        {},
        h(
          "button",
          {
            type: "button",
            class: "cuenta-prueba",
            onclick: async (e: Event) => {
              const boton = e.currentTarget as HTMLButtonElement;
              boton.disabled = true;
              errorPrueba.replaceChildren();
              try {
                const usuario = await iniciarSesion(c.correo, CLAVE_PRUEBA);
                aviso(`Sesión iniciada como ${c.nombre}`);
                continuar(usuario);
              } catch (error) {
                errorPrueba.replaceChildren(alerta(error));
                boton.disabled = false;
              }
            },
          },
          h("span", { class: "cuenta-prueba-nombre" }, c.nombre),
          h("span", { class: "cuenta-prueba-rol" }, c.rol),
          h("span", { class: "cuenta-prueba-correo dato-mono" }, c.correo),
        ),
      ),
    ),
  );

  return h(
    "section",
    { class: "vista vista-acceso" },
    h(
      "div",
      { class: "acceso-formulario panel" },
      h("h1", { tabindex: "-1" }, "Ingresar"),
      h("p", { class: "encabezado-detalle" }, "Usa el correo y la contraseña de tu cuenta."),
      form,
      h("p", { class: "nota" }, "¿Quieres adoptar y aún no tienes cuenta? ", enlace("Crea una cuenta", "/registro")),
    ),
    h(
      "aside",
      { class: "acceso-pruebas", "aria-labelledby": "titulo-pruebas" },
      h("h2", { id: "titulo-pruebas" }, "Cuentas de prueba"),
      h("p", {}, "Entra con un clic para revisar cada módulo. Todas usan la contraseña ", h("code", { class: "dato-mono" }, CLAVE_PRUEBA), "."),
      cuentas,
      errorPrueba,
    ),
  );
}

export function vistaRegistro(): Node {
  const form = formulario(
    [
      { nombre: "nombres", etiqueta: "Nombres", requerido: true, autocompletar: "given-name" },
      { nombre: "apellidos", etiqueta: "Apellidos", requerido: true, autocompletar: "family-name" },
      { nombre: "documento", etiqueta: "Número de documento", requerido: true, mono: true },
      { nombre: "fechaNacimiento", etiqueta: "Fecha de nacimiento", tipo: "date", requerido: true, ayuda: "Debes ser mayor de 18 años para adoptar.", max: haceAnios(18), mensajeInvalido: "Debes ser mayor de 18 años: revisa la fecha de nacimiento" },
      { nombre: "telefono", etiqueta: "Teléfono", tipo: "tel", requerido: true, mono: true, ayuda: "Solo números, de 7 a 15 dígitos.", autocompletar: "tel", patron: PATRON_TELEFONO, mensajeInvalido: "El teléfono debe tener solo números, entre 7 y 15 dígitos" },
      { nombre: "correo", etiqueta: "Correo", tipo: "email", requerido: true, autocompletar: "email", patron: PATRON_CORREO, mensajeInvalido: CORREO_INVALIDO },
      { nombre: "direccion", etiqueta: "Dirección", requerido: true, ayuda: "Donde viviría el animal.", autocompletar: "street-address" },
      { nombre: "ciudad", etiqueta: "Ciudad", requerido: true, autocompletar: "address-level2" },
      {
        nombre: "tipoVivienda",
        etiqueta: "Tipo de vivienda",
        tipo: "select",
        requerido: true,
        opciones: ["Casa", "Apartamento", "Finca", "Otro"].map((v) => ({ valor: v, etiqueta: v })),
      },
      { nombre: "password", etiqueta: "Contraseña", tipo: "password", requerido: true, ayuda: "Mínimo 8 caracteres.", patron: PATRON_CLAVE, mensajeInvalido: "La contraseña debe tener al menos 8 caracteres", autocompletar: "new-password" },
    ],
    {},
    {
      textoEnviar: "Crear cuenta",
      textoEnviando: "Creando cuenta…",
      principal: true,
      alEnviar: async (datos) => {
        const usuario = await registrarAdoptante(datos);
        aviso("Cuenta creada. Ya puedes solicitar la adopción de un animal.");
        continuar(usuario);
      },
    },
  );

  return h(
    "section",
    { class: "vista vista-registro" },
    h(
      "div",
      { class: "panel registro-panel" },
      h("h1", { tabindex: "-1" }, "Crear cuenta de adoptante"),
      h("p", { class: "encabezado-detalle" }, "Con tu cuenta puedes solicitar la adopción de un animal y seguir el estado de tus solicitudes."),
      form,
      h("p", { class: "nota" }, "¿Ya tienes cuenta? ", enlace("Ingresa", "/ingresar")),
    ),
  );
}
