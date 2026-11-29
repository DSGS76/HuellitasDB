/**
 * Administración del refugio para el coordinador: CRUD completo (R2) de
 * animales, especies, veterinarios, vacunas y adoptantes con los endpoints
 * GET, POST, PUT y DELETE de cada recurso. Cada entidad se describe una sola
 * vez (campos y columnas) y la misma pantalla sirve para todas.
 */
import { api } from "../api.js";
import { ir, mostrar } from "../enrutador.js";
import type { Especie } from "../tipos.js";
import type { Campo, Columna, Opcion } from "../ui.js";
import { alerta, aviso, confirmar, dialogo, encabezado, estado, fecha, formulario, h, icono, placa, tabla, vacio, haceAnios, PATRON_TELEFONO, PATRON_URL, PATRON_CORREO, CORREO_INVALIDO } from "../ui.js";

type Fila = Record<string, unknown>;

interface Entidad {
  clave: string;
  titulo: string;
  singular: string;
  /** Artículo para los textos: "el animal", "la especie". */
  articulo: "el" | "la";
  recurso: string;
  id: string;
  nombre: (f: Fila) => string;
  campos: (especies: Opcion[]) => Campo[];
  columnas: (especies: Map<number, string>) => Columna<Fila>[];
  buscar: (f: Fila) => string;
  /** Para adoptantes y veterinarios: campo de la cuenta que apunta a la persona. */
  cuenta?: "idAdoptante" | "idVeterinario";
}

/** Estado de la cuenta de acceso de una persona (GET /api/cuentas/accesos). */
interface CuentaAcceso {
  idUsuario: number;
  correo: string;
  rol: string;
  activo: boolean;
  aprobada: boolean;
  idAdoptante: number | null;
  idVeterinario: number | null;
}

const opciones = (valores: string[]): Opcion[] => valores.map((v) => ({ valor: v, etiqueta: v }));
const texto = (v: unknown): string => (v === null || v === undefined ? "" : String(v));
const mono = (v: unknown) => h("span", { class: "dato-mono" }, texto(v));

const ENTIDADES: Entidad[] = [
  {
    clave: "animales",
    titulo: "Animales",
    singular: "animal",
    articulo: "el",
    recurso: "animales",
    id: "idAnimal",
    nombre: (f) => texto(f.nombre),
    buscar: (f) => `${texto(f.nombre)} ${texto(f.raza)}`,
    campos: (especies) => [
      { nombre: "nombre", etiqueta: "Nombre", requerido: true },
      { nombre: "idEspecie", etiqueta: "Especie", tipo: "select", requerido: true, numerico: true, opciones: especies },
      { nombre: "raza", etiqueta: "Raza" },
      { nombre: "sexo", etiqueta: "Sexo", tipo: "select", requerido: true, opciones: opciones(["Macho", "Hembra", "Desconocido"]) },
      { nombre: "fechaNacimientoAprox", etiqueta: "Nacimiento aproximado", tipo: "date", ayuda: "No puede ser posterior al ingreso.", max: haceAnios(0), mensajeInvalido: "La fecha de nacimiento no puede ser futura" },
      { nombre: "fechaIngreso", etiqueta: "Fecha de ingreso", tipo: "date", requerido: true, max: haceAnios(0), mensajeInvalido: "La fecha de ingreso no puede ser futura" },
      { nombre: "estadoSalud", etiqueta: "Estado de salud", tipo: "select", requerido: true, opciones: opciones(["Sano", "En tratamiento", "En recuperación", "Crítico"]) },
      { nombre: "estadoAdopcion", etiqueta: "Estado de adopción", tipo: "select", requerido: true, opciones: opciones(["Disponible", "En proceso", "Adoptado", "No disponible"]) },
      { nombre: "urlFoto", etiqueta: "Enlace a la foto", tipo: "url", ancho: "completo", ayuda: "Debe empezar por http:// o https://", patron: PATRON_URL, mensajeInvalido: "El enlace de la foto debe empezar por http:// o https://" },
      { nombre: "descripcion", etiqueta: "Descripción para el catálogo", tipo: "textarea" },
    ],
    columnas: (especies) => [
      { titulo: "Código", valor: (f) => placa(Number(f.idAnimal)) },
      { titulo: "Nombre", valor: (f) => h("strong", {}, texto(f.nombre)) },
      { titulo: "Especie", valor: (f) => especies.get(Number(f.idEspecie)) ?? "—" },
      { titulo: "Ingreso", valor: (f) => fecha(f.fechaIngreso as string) },
      { titulo: "Salud", valor: (f) => estado(texto(f.estadoSalud)) },
      { titulo: "Adopción", valor: (f) => estado(texto(f.estadoAdopcion)) },
    ],
  },
  {
    clave: "especies",
    titulo: "Especies",
    singular: "especie",
    articulo: "la",
    recurso: "especies",
    id: "idEspecie",
    nombre: (f) => texto(f.nombreEspecie),
    buscar: (f) => texto(f.nombreEspecie),
    campos: () => [{ nombre: "nombreEspecie", etiqueta: "Nombre de la especie", requerido: true, ancho: "completo" }],
    columnas: () => [
      { titulo: "Código", valor: (f) => mono(f.idEspecie) },
      { titulo: "Especie", valor: (f) => h("strong", {}, texto(f.nombreEspecie)), clase: "col-ancha" },
    ],
  },
  {
    clave: "veterinarios",
    titulo: "Veterinarios",
    singular: "veterinario",
    articulo: "el",
    recurso: "veterinarios",
    id: "idVeterinario",
    cuenta: "idVeterinario",
    nombre: (f) => `${texto(f.nombres)} ${texto(f.apellidos)}`,
    buscar: (f) => `${texto(f.nombres)} ${texto(f.apellidos)} ${texto(f.tarjetaProfesional)} ${texto(f.documento)}`,
    campos: () => [
      { nombre: "nombres", etiqueta: "Nombres", requerido: true },
      { nombre: "apellidos", etiqueta: "Apellidos", requerido: true },
      { nombre: "documento", etiqueta: "Documento", requerido: true, mono: true },
      { nombre: "tarjetaProfesional", etiqueta: "Tarjeta profesional", requerido: true, mono: true, ayuda: "Ejemplo: TP-10234" },
      { nombre: "telefono", etiqueta: "Teléfono", tipo: "tel", requerido: true, mono: true, patron: PATRON_TELEFONO, mensajeInvalido: "El teléfono debe tener solo números, entre 7 y 15 dígitos" },
      { nombre: "correo", etiqueta: "Correo", tipo: "email", requerido: true, patron: PATRON_CORREO, mensajeInvalido: CORREO_INVALIDO },
    ],
    columnas: () => [
      { titulo: "Nombre", valor: (f) => h("strong", {}, `${texto(f.nombres)} ${texto(f.apellidos)}`) },
      { titulo: "Tarjeta profesional", valor: (f) => mono(f.tarjetaProfesional) },
      { titulo: "Documento", valor: (f) => mono(f.documento) },
      { titulo: "Teléfono", valor: (f) => mono(f.telefono) },
      { titulo: "Correo", valor: (f) => texto(f.correo) },
    ],
  },
  {
    clave: "vacunas",
    titulo: "Vacunas",
    singular: "vacuna",
    articulo: "la",
    recurso: "vacunas",
    id: "idVacuna",
    nombre: (f) => texto(f.nombre),
    buscar: (f) => `${texto(f.nombre)} ${texto(f.enfermedadPreviene)}`,
    campos: (especies) => [
      { nombre: "nombre", etiqueta: "Nombre de la vacuna", requerido: true },
      { nombre: "idEspecie", etiqueta: "Especie a la que se aplica", tipo: "select", requerido: true, numerico: true, opciones: especies },
      { nombre: "enfermedadPreviene", etiqueta: "Enfermedad que previene", requerido: true, ancho: "completo" },
    ],
    columnas: (especies) => [
      { titulo: "Vacuna", valor: (f) => h("strong", {}, texto(f.nombre)) },
      { titulo: "Previene", valor: (f) => texto(f.enfermedadPreviene), clase: "col-ancha" },
      { titulo: "Especie", valor: (f) => especies.get(Number(f.idEspecie)) ?? "—" },
    ],
  },
  {
    clave: "adoptantes",
    titulo: "Adoptantes",
    singular: "adoptante",
    articulo: "el",
    recurso: "adoptantes",
    id: "idAdoptante",
    cuenta: "idAdoptante",
    nombre: (f) => `${texto(f.nombres)} ${texto(f.apellidos)}`,
    buscar: (f) => `${texto(f.nombres)} ${texto(f.apellidos)} ${texto(f.documento)} ${texto(f.ciudad)}`,
    campos: () => [
      { nombre: "nombres", etiqueta: "Nombres", requerido: true },
      { nombre: "apellidos", etiqueta: "Apellidos", requerido: true },
      { nombre: "documento", etiqueta: "Documento", requerido: true, mono: true },
      { nombre: "fechaNacimiento", etiqueta: "Fecha de nacimiento", tipo: "date", requerido: true, ayuda: "Debe ser mayor de 18 años.", max: haceAnios(18), mensajeInvalido: "El adoptante debe ser mayor de 18 años: revisa la fecha de nacimiento" },
      { nombre: "telefono", etiqueta: "Teléfono", tipo: "tel", requerido: true, mono: true, patron: PATRON_TELEFONO, mensajeInvalido: "El teléfono debe tener solo números, entre 7 y 15 dígitos" },
      { nombre: "correo", etiqueta: "Correo", tipo: "email", requerido: true, patron: PATRON_CORREO, mensajeInvalido: CORREO_INVALIDO },
      { nombre: "direccion", etiqueta: "Dirección", requerido: true },
      { nombre: "ciudad", etiqueta: "Ciudad", requerido: true },
      { nombre: "tipoVivienda", etiqueta: "Tipo de vivienda", tipo: "select", requerido: true, opciones: opciones(["Casa", "Apartamento", "Finca", "Otro"]) },
    ],
    columnas: () => [
      { titulo: "Nombre", valor: (f) => h("strong", {}, `${texto(f.nombres)} ${texto(f.apellidos)}`) },
      { titulo: "Documento", valor: (f) => mono(f.documento) },
      { titulo: "Ciudad", valor: (f) => texto(f.ciudad) },
      { titulo: "Vivienda", valor: (f) => texto(f.tipoVivienda) },
      { titulo: "Correo", valor: (f) => texto(f.correo) },
    ],
  },
];

export async function vistaAdministracion(clave: string): Promise<Node> {
  const entidad = ENTIDADES.find((e) => e.clave === clave);
  if (!entidad) {
    ir("/admin/animales");
    return h("div", {});
  }

  const [filas, especies, accesos] = await Promise.all([
    api<Fila[]>(entidad.recurso),
    api<Especie[]>("especies"),
    entidad.cuenta ? api<CuentaAcceso[]>("cuentas/accesos") : Promise.resolve([] as CuentaAcceso[]),
  ]);
  const opcionesEspecie = especies.map((e) => ({ valor: String(e.idEspecie), etiqueta: e.nombreEspecie }));
  const nombreEspecie = new Map(especies.map((e) => [e.idEspecie, e.nombreEspecie]));
  const campoCuenta = entidad.cuenta;
  // Cuenta de acceso de cada persona, indexada por el id del adoptante o veterinario
  const cuentaDe = new Map<number, CuentaAcceso>();
  if (campoCuenta) accesos.forEach((c) => c[campoCuenta] !== null && cuentaDe.set(Number(c[campoCuenta]), c));

  const pestanas = await pestanasAdministracion(clave);

  const zonaError = h("div", { class: "zona-error" });
  const resultados = h("div", {});
  const busqueda = h("input", { type: "search", class: "control", id: "buscar-admin", placeholder: `Buscar ${entidad.titulo.toLowerCase()}` });

  const columnas = entidad.columnas(nombreEspecie);
  if (campoCuenta) columnas.push({ titulo: "Acceso", valor: (f) => estadoAcceso(cuentaDe.get(Number(f[entidad.id]))) });

  const pintar = () => {
    const termino = busqueda.value.trim().toLowerCase();
    const visibles = filas.filter((f) => entidad.buscar(f).toLowerCase().includes(termino));
    resultados.replaceChildren(
      visibles.length === 0
        ? vacio(termino ? "Ningún resultado para esa búsqueda" : `Aún no hay ${entidad.titulo.toLowerCase()} ${genero(entidad, "registrad")}s`)
        : tabla(columnas, visibles, (f) => [
            h("button", { type: "button", class: "boton boton-secundario boton-compacto", onclick: () => abrirFormulario(entidad, opcionesEspecie, f) }, "Editar"),
            botonAcceso(entidad, f, cuentaDe.get(Number(f[entidad.id])), zonaError),
            h("button", { type: "button", class: "boton boton-peligro-suave boton-compacto", onclick: () => eliminar(entidad, f, zonaError) }, "Eliminar"),
          ]),
    );
  };
  busqueda.addEventListener("input", pintar);
  pintar();

  const registrar = h(
    "button",
    { type: "button", class: "boton boton-accion", onclick: () => abrirFormulario(entidad, opcionesEspecie, null) },
    `Registrar ${entidad.singular}`,
  );

  return h(
    "section",
    { class: "vista" },
    encabezado("Administración", `${filas.length} ${entidad.titulo.toLowerCase()} ${genero(entidad, "registrad")}s.`, registrar),
    pestanas,
    h("div", { class: "barra-herramientas" }, h("label", { for: "buscar-admin", class: "buscador" }, icono("buscar"), h("span", { class: "solo-lectores" }, "Buscar"), busqueda)),
    zonaError,
    resultados,
  );
}

function abrirFormulario(entidad: Entidad, especies: Opcion[], fila: Fila | null): void {
  let dlg: HTMLDialogElement;
  const id = fila ? Number(fila[entidad.id]) : null;
  const form = formulario(entidad.campos(especies), fila ?? {}, {
    textoEnviar: fila ? "Guardar cambios" : `Registrar ${entidad.singular}`,
    principal: !fila,
    alEnviar: async (datos) => {
      await api(id === null ? entidad.recurso : `${entidad.recurso}/${id}`, { metodo: id === null ? "POST" : "PUT", cuerpo: datos });
      dlg.close();
      aviso(fila ? "Cambios guardados" : `${capitalizar(entidad.singular)} ${genero(entidad, "registrad")}`);
      void mostrar();
    },
  });
  dlg = dialogo(fila ? `Editar ${entidad.nombre(fila)}` : `Registrar ${entidad.singular}`, h("div", { class: "dialogo-cuerpo" }, form));
}

async function eliminar(entidad: Entidad, fila: Fila, zonaError: HTMLElement): Promise<void> {
  const nombre = entidad.nombre(fila);
  const ok = await confirmar(
    `¿Eliminar ${entidad.articulo} ${entidad.singular} ${nombre}?`,
    entidad.cuenta
      ? "Si tiene cuenta de acceso, también se elimina. Si tiene historial (solicitudes, vacunas o tratamientos), la base de datos no permitirá eliminarlo: en ese caso desactiva su acceso."
      : "Si tiene historial asociado (vacunas, tratamientos, solicitudes o animales), la base de datos no permitirá eliminarlo.",
    "Eliminar",
    true,
  );
  if (!ok) return;
  zonaError.replaceChildren();
  try {
    await api(`${entidad.recurso}/${fila[entidad.id]}`, { metodo: "DELETE" });
    aviso(`${capitalizar(entidad.singular)} ${genero(entidad, "eliminad")}`);
    void mostrar();
  } catch (error) {
    zonaError.replaceChildren(alerta(error));
    zonaError.scrollIntoView({ behavior: "smooth", block: "center" });
  }
}

function capitalizar(s: string): string {
  return s.charAt(0).toUpperCase() + s.slice(1);
}

/** "registrado" o "registrada" según el género de la entidad. */
function genero(entidad: Entidad, raiz: string): string {
  return raiz + (entidad.articulo === "la" ? "a" : "o");
}

/**
 * Pestañas de Administración: una por entidad del CRUD y "Cuentas por aprobar",
 * con el número de veterinarios que esperan aprobación.
 */
export async function pestanasAdministracion(actual: string): Promise<HTMLElement> {
  const pendientes = await api<unknown[]>("cuentas/veterinarios-pendientes").catch(() => [] as unknown[]);
  const enlaces = ENTIDADES.map((e) =>
    h("a", { href: `#/admin/${e.clave}`, class: "pestana", "aria-current": e.clave === actual ? "page" : undefined }, e.titulo),
  );
  enlaces.push(
    h(
      "a",
      { href: "#/admin/cuentas", class: "pestana", "aria-current": actual === "cuentas" ? "page" : undefined },
      "Cuentas por aprobar",
      pendientes.length > 0 && h("span", { class: "chip-total chip-pendiente dato-mono" }, String(pendientes.length)),
    ),
  );
  return h("nav", { class: "pestanas", "aria-label": "Secciones de administración" }, enlaces);
}

/** Píldora con el estado de acceso de la persona a la aplicación web. */
function estadoAcceso(cuenta: CuentaAcceso | undefined): Node {
  if (!cuenta) return h("span", { class: "celda-sub" }, "Sin cuenta");
  if (!cuenta.aprobada) return h("span", { class: "estado estado-alerta" }, "Por aprobar");
  return cuenta.activo ? h("span", { class: "estado estado-ok" }, "Activo") : h("span", { class: "estado estado-neutro" }, "Desactivado");
}

/**
 * Desactivar o reactivar el acceso (PATCH /api/cuentas/{id}/acceso). Es la opción
 * para una persona con historial, que no se puede eliminar sin perderlo.
 * Las cuentas por aprobar se gestionan en su propia pestaña.
 */
function botonAcceso(entidad: Entidad, fila: Fila, cuenta: CuentaAcceso | undefined, zonaError: HTMLElement): Node {
  // Sin cuenta aprobada no hay acceso que cambiar: se devuelve un texto vacío.
  if (!cuenta || !cuenta.aprobada) return document.createTextNode("");
  const nombre = entidad.nombre(fila);
  const desactivar = cuenta.activo;
  const cambiar = async () => {
    const ok = desactivar
      ? await confirmar(
          `¿Desactivar el acceso de ${nombre}?`,
          "No podrá iniciar sesión en la aplicación. Sus datos e historial se conservan y puedes reactivar el acceso cuando quieras.",
          "Desactivar acceso",
          true,
        )
      : await confirmar(`¿Reactivar el acceso de ${nombre}?`, `Podrá volver a iniciar sesión con ${cuenta.correo}.`, "Reactivar acceso");
    if (!ok) return;
    zonaError.replaceChildren();
    try {
      await api(`cuentas/${cuenta.idUsuario}/acceso`, { metodo: "PATCH", cuerpo: { activo: !desactivar } });
      aviso(desactivar ? `Acceso de ${nombre} desactivado` : `Acceso de ${nombre} reactivado`);
      void mostrar();
    } catch (error) {
      zonaError.replaceChildren(alerta(error));
    }
  };
  return h(
    "button",
    { type: "button", class: "boton boton-secundario boton-compacto", onclick: () => void cambiar() },
    desactivar ? "Desactivar acceso" : "Reactivar acceso",
  );
}
