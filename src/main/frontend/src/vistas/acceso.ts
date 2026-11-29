/**
 * Inicio de sesión (POST /api/auth/login) y autoregistro de adoptantes
 * (POST /api/auth/registro, RF-06). Junto al formulario de ingreso se muestra
 * un animal disponible del catálogo público.
 */
import { api, iniciarSesion, registrarAdoptante } from "../api.js";
import { ir, parametroConsulta } from "../enrutador.js";
import type { AnimalCatalogo, Rol, Sesion } from "../tipos.js";
import { aviso, diasDesde, edadTexto, enlace, formulario, h, haceAnios, placa, retrato, PATRON_TELEFONO, PATRON_CORREO, PATRON_CLAVE, CORREO_INVALIDO } from "../ui.js";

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

export async function vistaIngresar(): Promise<Node> {
  const destacado = await animalDestacado();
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
    destacado ?? "",
  );
}

/**
 * Tarjeta con un animal disponible elegido al azar: recuerda para qué existe la
 * cuenta. Usa el catálogo público; si no hay animales o la API falla, no se muestra.
 */
async function animalDestacado(): Promise<HTMLElement | null> {
  let animales: AnimalCatalogo[];
  try {
    animales = await api<AnimalCatalogo[]>("animales/disponibles");
  } catch {
    return null;
  }
  if (animales.length === 0) return null;
  const a = animales[Math.floor(Math.random() * animales.length)];
  const dias = diasDesde(a.fechaIngreso);
  const detalle = [a.especie, a.raza].filter(Boolean).join(", ");

  return h(
    "aside",
    { class: "acceso-destacado", "aria-labelledby": "titulo-destacado" },
    h(
      "a",
      { href: `#/animal/${a.idAnimal}`, class: "destacado-tarjeta" },
      retrato(a.nombre, a.especie, a.urlFoto),
      placa(a.idAnimal),
      h(
        "div",
        { class: "destacado-cuerpo" },
        h("p", { class: "destacado-espera" }, dias === 1 ? "Lleva 1 día esperando un hogar" : `Lleva ${dias} días esperando un hogar`),
        h("h2", { id: "titulo-destacado", class: "destacado-nombre" }, a.nombre),
        h("p", { class: "tarjeta-detalle" }, `${detalle}. ${a.sexo}, ${edadTexto(a.edadAnios)}.`),
        a.descripcion && h("p", { class: "destacado-descripcion" }, a.descripcion),
        h("span", { class: "destacado-enlace" }, `Conocer a ${a.nombre}`),
      ),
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
