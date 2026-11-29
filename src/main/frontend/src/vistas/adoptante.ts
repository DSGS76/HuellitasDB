/**
 * Módulo del adoptante.
 * - Mis solicitudes (RF-08 y RF-09): GET /api/solicitudes/adoptante/{id},
 *   editar el motivo (PUT) y cancelar (PATCH /cancelar) mientras estén Pendiente.
 * - Mi perfil: GET y PUT /api/adoptantes/{id}. La API solo deja usar el id propio.
 */
import { api, sesion } from "../api.js";
import { mostrar, parametroConsulta } from "../enrutador.js";
import type { Adoptante, FichaAnimal, SolicitudAdopcion } from "../tipos.js";
import { alerta, aviso, confirmar, dialogo, encabezado, enlace, estado, fecha, formulario, h, placa, vacio, PATRON_TELEFONO, PATRON_CORREO, CORREO_INVALIDO } from "../ui.js";

export async function vistaMisSolicitudes(): Promise<Node> {
  const idAdoptante = sesion()?.idAdoptante;
  if (!idAdoptante) throw new Error("La sesión no tiene un adoptante asociado");

  const solicitudes = await api<SolicitudAdopcion[]>(`solicitudes/adoptante/${idAdoptante}`);
  const nombres = await nombresDeAnimales(solicitudes.map((s) => s.idAnimal));
  const nueva = Number(parametroConsulta("nueva"));
  const ordenadas = [...solicitudes].sort((a, b) => b.fechaSolicitud.localeCompare(a.fechaSolicitud) || b.idSolicitud - a.idSolicitud);

  return h(
    "section",
    { class: "vista" },
    encabezado("Mis solicitudes", "Sigue aquí el estado de cada solicitud de adopción."),
    ordenadas.length === 0
      ? vacio("Todavía no has solicitado ningún animal", "Busca en el catálogo y abre su ficha para enviar tu solicitud.", enlace("Ver el catálogo", "/", "boton boton-accion"))
      : h("ul", { class: "lista-solicitudes" }, ordenadas.map((s) => tarjetaSolicitud(s, nombres.get(s.idAnimal) ?? `Animal ${s.idAnimal}`, s.idSolicitud === nueva))),
  );
}

async function nombresDeAnimales(ids: number[]): Promise<Map<number, string>> {
  const unicos = [...new Set(ids)];
  const fichas = await Promise.all(unicos.map((id) => api<FichaAnimal>(`animales/${id}/ficha`).catch(() => null)));
  const mapa = new Map<number, string>();
  fichas.forEach((f, i) => mapa.set(unicos[i], f?.animal.nombre ?? `Animal ${unicos[i]}`));
  return mapa;
}

function tarjetaSolicitud(s: SolicitudAdopcion, animal: string, destacada: boolean): HTMLElement {
  const zonaError = h("div", { class: "zona-error" });
  const pendiente = s.estado === "Pendiente";

  const cancelar = async () => {
    const ok = await confirmar(
      `¿Cancelar la solicitud por ${animal}?`,
      "Si la cancelas, el animal vuelve a quedar disponible para otras personas. Esta acción no se puede deshacer.",
      "Cancelar solicitud",
      true,
    );
    if (!ok) return;
    try {
      await api(`solicitudes/${s.idSolicitud}/cancelar`, { metodo: "PATCH", cuerpo: { observacion: "Cancelada por el adoptante desde la web" } });
      aviso("Solicitud cancelada");
      void mostrar();
    } catch (error) {
      zonaError.replaceChildren(alerta(error));
    }
  };

  const editar = () => {
    let dlg: HTMLDialogElement;
    const form = formulario(
      [{ nombre: "motivo", etiqueta: "Motivo de la adopción", tipo: "textarea", requerido: true }],
      { motivo: s.motivo },
      {
        textoEnviar: "Guardar motivo",
        alEnviar: async (datos) => {
          await api(`solicitudes/${s.idSolicitud}`, { metodo: "PUT", cuerpo: { motivo: datos.motivo } });
          dlg.close();
          aviso("Motivo actualizado");
          void mostrar();
        },
      },
    );
    dlg = dialogo(`Editar solicitud por ${animal}`, h("div", { class: "dialogo-cuerpo" }, form));
  };

  return h(
    "li",
    { class: `panel solicitud ${destacada ? "solicitud-nueva" : ""}` },
    h(
      "div",
      { class: "solicitud-cabecera" },
      placa(s.idAnimal),
      h("h2", {}, enlace(animal, `/animal/${s.idAnimal}`)),
      estado(s.estado),
    ),
    h(
      "dl",
      { class: "lista-datos lista-datos-compacta" },
      h("div", {}, h("dt", {}, "Solicitud"), h("dd", { class: "dato-mono" }, `N.º ${s.idSolicitud}`)),
      h("div", {}, h("dt", {}, "Enviada"), h("dd", {}, fecha(s.fechaSolicitud))),
      s.fechaRespuesta && h("div", {}, h("dt", {}, "Respuesta"), h("dd", {}, fecha(s.fechaRespuesta))),
    ),
    h("p", { class: "solicitud-motivo" }, s.motivo),
    s.observacion && h("p", { class: "solicitud-observacion" }, h("strong", {}, "Observación del refugio: "), s.observacion),
    pendiente &&
      h(
        "div",
        { class: "acciones" },
        h("button", { type: "button", class: "boton boton-secundario", onclick: editar }, "Editar motivo"),
        h("button", { type: "button", class: "boton boton-peligro-suave", onclick: cancelar }, "Cancelar solicitud"),
      ),
    zonaError,
  );
}

export async function vistaMiPerfil(): Promise<Node> {
  const idAdoptante = sesion()?.idAdoptante;
  if (!idAdoptante) throw new Error("La sesión no tiene un adoptante asociado");
  const yo = await api<Adoptante>(`adoptantes/${idAdoptante}`);

  const form = formulario(
    [
      { nombre: "nombres", etiqueta: "Nombres", requerido: true },
      { nombre: "apellidos", etiqueta: "Apellidos", requerido: true },
      { nombre: "telefono", etiqueta: "Teléfono", tipo: "tel", requerido: true, mono: true, patron: PATRON_TELEFONO, mensajeInvalido: "El teléfono debe tener solo números, entre 7 y 15 dígitos" },
      { nombre: "correo", etiqueta: "Correo de contacto", tipo: "email", requerido: true, patron: PATRON_CORREO, mensajeInvalido: CORREO_INVALIDO, ayuda: "Para iniciar sesión se sigue usando el correo con el que te registraste." },
      { nombre: "direccion", etiqueta: "Dirección", requerido: true },
      { nombre: "ciudad", etiqueta: "Ciudad", requerido: true },
      {
        nombre: "tipoVivienda",
        etiqueta: "Tipo de vivienda",
        tipo: "select",
        requerido: true,
        opciones: ["Casa", "Apartamento", "Finca", "Otro"].map((v) => ({ valor: v, etiqueta: v })),
      },
    ],
    yo as unknown as Record<string, unknown>,
    {
      textoEnviar: "Guardar cambios",
      alEnviar: async (datos) => {
        await api(`adoptantes/${idAdoptante}`, { metodo: "PUT", cuerpo: { ...yo, ...datos } });
        aviso("Cambios guardados");
      },
    },
  );

  return h(
    "section",
    { class: "vista" },
    encabezado("Mi perfil", h("span", {}, "Documento ", h("span", { class: "dato-mono" }, yo.documento), ". Nacimiento ", fecha(yo.fechaNacimiento), ".")),
    h("div", { class: "panel" }, form),
  );
}
