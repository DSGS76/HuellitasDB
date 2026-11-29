/**
 * Gestión de solicitudes para el coordinador (RF-10).
 * Aprobar o rechazar usa PATCH /api/solicitudes/{id}/respuesta. Al aprobar, el
 * backend marca el animal como Adoptado y rechaza las demás solicitudes
 * pendientes en una sola transacción (RN-13, RN-14); si algo falla no queda
 * nada a medias y la interfaz muestra el mensaje que devuelve la API.
 */
import { api } from "../api.js";
import { mostrar } from "../enrutador.js";
import type { Adoptante, Animal, SolicitudAdopcion } from "../tipos.js";
import { aviso, dialogo, encabezado, enlace, estado, fecha, formulario, h, placa, tabla, vacio } from "../ui.js";

const ESTADOS = ["Pendiente", "Aprobada", "Rechazada", "Cancelada", "Todas"] as const;
let filtroEstado: (typeof ESTADOS)[number] = "Pendiente";

export async function vistaSolicitudes(): Promise<Node> {
  const [solicitudes, animales, adoptantes] = await Promise.all([
    api<SolicitudAdopcion[]>("solicitudes"),
    api<Animal[]>("animales"),
    api<Adoptante[]>("adoptantes"),
  ]);
  const animal = new Map(animales.map((a) => [a.idAnimal, a]));
  const adoptante = new Map(adoptantes.map((a) => [a.idAdoptante, a]));
  const contenido = h("div", {});

  const pintar = () => {
    const visibles = solicitudes
      .filter((s) => filtroEstado === "Todas" || s.estado === filtroEstado)
      .sort((a, b) => b.fechaSolicitud.localeCompare(a.fechaSolicitud) || b.idSolicitud - a.idSolicitud);

    const chips = h(
      "div",
      { class: "chips", role: "group", "aria-label": "Filtrar por estado" },
      ESTADOS.map((e) => {
        const total = e === "Todas" ? solicitudes.length : solicitudes.filter((s) => s.estado === e).length;
        return h(
          "button",
          {
            type: "button",
            class: "chip",
            "aria-pressed": String(filtroEstado === e),
            onclick: () => {
              filtroEstado = e;
              pintar();
            },
          },
          e,
          h("span", { class: "chip-total dato-mono" }, String(total)),
        );
      }),
    );

    const cuerpo =
      visibles.length === 0
        ? vacio(filtroEstado === "Pendiente" ? "No hay solicitudes por revisar" : `No hay solicitudes en estado ${filtroEstado.toLowerCase()}`)
        : tabla<SolicitudAdopcion>(
            [
              { titulo: "N.º", valor: (s) => h("span", { class: "dato-mono" }, String(s.idSolicitud)) },
              {
                titulo: "Animal",
                valor: (s) => h("span", { class: "celda-animal" }, placa(s.idAnimal), enlace(animal.get(s.idAnimal)?.nombre ?? "—", `/animal/${s.idAnimal}`)),
              },
              {
                titulo: "Adoptante",
                valor: (s) => {
                  const p = adoptante.get(s.idAdoptante);
                  return p ? h("span", {}, `${p.nombres} ${p.apellidos}`, h("span", { class: "celda-sub" }, `${p.ciudad}, ${p.tipoVivienda.toLowerCase()}`)) : "—";
                },
              },
              { titulo: "Enviada", valor: (s) => fecha(s.fechaSolicitud) },
              { titulo: "Motivo", valor: (s) => h("span", { class: "celda-texto" }, s.motivo), clase: "col-ancha" },
              { titulo: "Estado", valor: (s) => estado(s.estado) },
            ],
            visibles,
            (s) =>
              s.estado === "Pendiente"
                ? [h("button", { type: "button", class: "boton boton-primario boton-compacto", onclick: () => responder(s, animal.get(s.idAnimal), adoptante.get(s.idAdoptante)) }, "Revisar")]
                : [s.observacion ? h("span", { class: "celda-sub" }, s.observacion) : h("span", {})],
          );

    contenido.replaceChildren(chips, cuerpo);
  };

  pintar();
  const pendientes = solicitudes.filter((s) => s.estado === "Pendiente").length;
  return h(
    "section",
    { class: "vista" },
    encabezado(
      "Solicitudes de adopción",
      pendientes === 0 ? "No hay solicitudes esperando respuesta." : pendientes === 1 ? "Hay una solicitud esperando respuesta." : `Hay ${pendientes} solicitudes esperando respuesta.`,
    ),
    contenido,
  );
}

function responder(s: SolicitudAdopcion, animal: Animal | undefined, persona: Adoptante | undefined): void {
  let decision: "Aprobada" | "Rechazada" = "Aprobada";
  let dlg: HTMLDialogElement;
  const nombreAnimal = animal?.nombre ?? `el animal ${s.idAnimal}`;

  const opciones = h(
    "fieldset",
    { class: "decision" },
    h("legend", {}, "Decisión"),
    (["Aprobada", "Rechazada"] as const).map((valor) =>
      h(
        "label",
        { class: `decision-opcion decision-${valor === "Aprobada" ? "aprobar" : "rechazar"}` },
        h("input", {
          type: "radio",
          name: "decision",
          value: valor,
          checked: valor === "Aprobada",
          onchange: () => {
            decision = valor;
          },
        }),
        h("span", { class: "decision-titulo" }, valor === "Aprobada" ? "Aprobar adopción" : "Rechazar solicitud"),
        h(
          "span",
          { class: "decision-detalle" },
          valor === "Aprobada"
            ? `${nombreAnimal} pasa a Adoptado y se rechazan las demás solicitudes pendientes por él.`
            : `${nombreAnimal} vuelve a quedar disponible si no tiene otras solicitudes pendientes.`,
        ),
      ),
    ),
  );

  const form = formulario(
    [{ nombre: "observacion", etiqueta: "Observación para el adoptante", tipo: "textarea", requerido: true, ayuda: "Queda registrada junto con la fecha de respuesta." }],
    {},
    {
      textoEnviar: "Guardar respuesta",
      textoEnviando: "Guardando…",
      extra: opciones,
      alEnviar: async (datos) => {
        await api(`solicitudes/${s.idSolicitud}/respuesta`, { metodo: "PATCH", cuerpo: { estado: decision, observacion: datos.observacion } });
        dlg.close();
        aviso(decision === "Aprobada" ? `Adopción aprobada: ${nombreAnimal} ya tiene hogar` : "Solicitud rechazada");
        void mostrar();
      },
    },
  );

  const resumen = h(
    "div",
    { class: "resumen-solicitud" },
    h("p", {}, h("strong", {}, persona ? `${persona.nombres} ${persona.apellidos}` : `Adoptante ${s.idAdoptante}`), persona ? `, ${persona.ciudad}. Vive en ${persona.tipoVivienda.toLowerCase()}.` : ""),
    h("blockquote", {}, s.motivo),
  );
  dlg = dialogo(`Solicitud N.º ${s.idSolicitud} por ${nombreAnimal}`, h("div", { class: "dialogo-cuerpo" }, resumen, form));
}
