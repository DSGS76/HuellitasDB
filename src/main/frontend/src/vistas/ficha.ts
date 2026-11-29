/**
 * Ficha del animal (RF-05): estado de salud, historial de vacunación (vista
 * v_historial_vacunacion) y tratamientos, desde GET /api/animales/{id}/ficha.
 * Un adoptante con sesión puede iniciar aquí el caso de uso principal:
 * solicitar la adopción (POST /api/solicitudes, RF-07).
 */
import { api, sesion } from "../api.js";
import { ir } from "../enrutador.js";
import type { FichaAnimal, HistorialVacunacion, SolicitudAdopcion, Tratamiento } from "../tipos.js";
import { aviso, diasDesde, dialogo, edadDesdeFecha, edadTexto, enlace, estado, fecha, formulario, h, placa, retrato, vacio } from "../ui.js";

export async function vistaFicha(id: number): Promise<Node> {
  const ficha = await api<FichaAnimal>(`animales/${id}/ficha`);
  const a = ficha.animal;

  const datos: [string, Node | string][] = [
    ["Especie", ficha.especie],
    ["Raza", a.raza ?? "Sin raza definida"],
    ["Sexo", a.sexo],
    ["Edad aproximada", edadTexto(edadDesdeFecha(a.fechaNacimientoAprox))],
    ["Nacimiento aproximado", fecha(a.fechaNacimientoAprox)],
    ["Ingreso al refugio", fecha(a.fechaIngreso)],
    ["Días en el refugio", h("span", { class: "dato-mono" }, String(diasDesde(a.fechaIngreso)))],
  ];

  return h(
    "article",
    { class: "vista vista-ficha" },
    h("p", { class: "migas" }, enlace("Catálogo", "/")),
    h(
      "div",
      { class: "ficha-cabecera" },
      retrato(a.nombre, ficha.especie, a.urlFoto, true),
      h(
        "div",
        { class: "ficha-identidad" },
        placa(a.idAnimal, "grande"),
        h("h1", { tabindex: "-1" }, a.nombre),
        h("div", { class: "ficha-estados" }, estado(a.estadoAdopcion), estado(a.estadoSalud)),
        a.descripcion && h("p", { class: "ficha-descripcion" }, a.descripcion),
        accionAdopcion(a.idAnimal, a.nombre, a.estadoAdopcion),
      ),
    ),
    h(
      "div",
      { class: "ficha-columnas" },
      h(
        "section",
        { class: "panel", "aria-labelledby": "titulo-datos" },
        h("h2", { id: "titulo-datos" }, "Datos de ingreso"),
        h("dl", { class: "lista-datos" }, datos.map(([t, v]) => h("div", {}, h("dt", {}, t), h("dd", {}, v)))),
      ),
      h(
        "section",
        { class: "panel", "aria-labelledby": "titulo-vacunas" },
        h("h2", { id: "titulo-vacunas" }, "Historial de vacunación"),
        lineaVacunas(ficha.historialVacunacion),
      ),
      h(
        "section",
        { class: "panel", "aria-labelledby": "titulo-tratamientos" },
        h("h2", { id: "titulo-tratamientos" }, "Tratamientos"),
        listaTratamientos(ficha.tratamientos),
      ),
    ),
  );
}

function accionAdopcion(idAnimal: number, nombre: string, estadoAdopcion: string): Node {
  const actual = sesion();
  if (estadoAdopcion !== "Disponible") {
    return h("p", { class: "nota" }, `${nombre} no recibe solicitudes nuevas en este momento.`);
  }
  if (!actual) {
    return h(
      "p",
      { class: "nota" },
      enlace("Ingresa", `/ingresar?volver=${encodeURIComponent(`/animal/${idAnimal}`)}`),
      " o ",
      enlace("crea una cuenta de adoptante", "/registro"),
      ` para solicitar a ${nombre}.`,
    );
  }
  if (actual.rol !== "ROLE_ADOPTANTE") {
    return h("p", { class: "nota" }, "Las solicitudes de adopción se hacen con una cuenta de adoptante.");
  }
  return h(
    "button",
    { type: "button", class: "boton boton-accion boton-grande", onclick: () => abrirSolicitud(idAnimal, nombre) },
    `Solicitar adopción de ${nombre}`,
  );
}

function abrirSolicitud(idAnimal: number, nombre: string): void {
  let dlg: HTMLDialogElement;
  const form = formulario(
    [{ nombre: "motivo", etiqueta: "¿Por qué quieres adoptarlo?", tipo: "textarea", requerido: true, ayuda: "El equipo de adopciones lee este motivo antes de la entrevista." }],
    {},
    {
      textoEnviar: "Enviar solicitud",
      textoEnviando: "Enviando…",
      principal: true,
      alEnviar: async (datos) => {
        const creada = await api<SolicitudAdopcion>("solicitudes", { metodo: "POST", cuerpo: { idAnimal, motivo: datos.motivo } });
        dlg.close();
        aviso(`Solicitud enviada. ${nombre} queda reservado mientras la revisamos.`);
        ir(`/mis-solicitudes?nueva=${creada.idSolicitud}`);
      },
    },
  );
  dlg = dialogo(`Solicitar a ${nombre}`, h("div", { class: "dialogo-cuerpo" }, form));
}

/** Las vacunas sí son una secuencia en el tiempo: se muestran como línea de tiempo. */
function lineaVacunas(vacunas: HistorialVacunacion[]): Node {
  if (vacunas.length === 0) return vacio("Aún no tiene vacunas registradas", "El equipo veterinario las registra en su primera revisión.");
  const ordenadas = [...vacunas].sort((x, y) => y.fechaAplicacion.localeCompare(x.fechaAplicacion));
  return h(
    "ol",
    { class: "linea-tiempo" },
    ordenadas.map((v) =>
      h(
        "li",
        {},
        h("div", { class: "linea-fecha" }, fecha(v.fechaAplicacion)),
        h(
          "div",
          { class: "linea-contenido" },
          h("p", { class: "linea-titulo" }, v.vacuna, h("span", { class: "dosis" }, `Dosis ${v.numeroDosis}`)),
          h("p", { class: "linea-detalle" }, `Previene ${v.enfermedadPreviene.toLowerCase()}. Aplicada por ${v.veterinario}.`),
          v.fechaProximaDosis && h("p", { class: "linea-proxima" }, "Próxima dosis: ", fecha(v.fechaProximaDosis)),
        ),
      ),
    ),
  );
}

function listaTratamientos(tratamientos: Tratamiento[]): Node {
  if (tratamientos.length === 0) return vacio("Sin tratamientos registrados");
  return h(
    "ul",
    { class: "lista-tratamientos" },
    tratamientos.map((t) =>
      h(
        "li",
        {},
        h("div", { class: "tratamiento-cabecera" }, h("p", { class: "linea-titulo" }, t.diagnostico), estado(t.fechaFin ? "Finalizado" : "En tratamiento")),
        h("p", { class: "linea-detalle" }, `Medicamento: ${t.medicamento}`),
        h("p", { class: "linea-detalle" }, "Desde ", fecha(t.fechaInicio), t.fechaFin ? [" hasta ", fecha(t.fechaFin)] : " (sigue activo)"),
      ),
    ),
  );
}
