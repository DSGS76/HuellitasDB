/**
 * Panel de reportes (RF-16 a RF-19 y preguntas de negocio P1 a P10).
 * Cada reporte es un GET de /api/reportes; la tabla se arma a partir de las
 * columnas que devuelve la API. El veterinario solo ve los reportes clínicos,
 * igual que en las reglas de SecurityConfig.
 */
import { api, sesion } from "../api.js";
import type { FilaReporte } from "../tipos.js";
import { alerta, cargando, encabezado, estado, h, placa, tabla, vacio } from "../ui.js";

interface Reporte {
  ruta: string;
  titulo: string;
  pregunta: string;
  clinico: boolean;
  soloCoordinador?: boolean;
  parametro?: { nombre: string; etiqueta: string; tipo: "number" | "text"; inicial: string };
}

const REPORTES: Reporte[] = [
  { ruta: "reportes/especies", titulo: "Animales por especie", pregunta: "Total, disponibles, adoptados y promedio de días en el refugio por especie (vista v_reporte_especie).", clinico: false },
  { ruta: "reportes/adopciones-mensuales", titulo: "Adopciones por mes", pregunta: "Adopciones aprobadas en cada mes, por especie.", clinico: false, parametro: { nombre: "anio", etiqueta: "Año", tipo: "number", inicial: "" } },
  { ruta: "reportes/tiempo-promedio-adopcion", titulo: "Tiempo hasta la adopción", pregunta: "Días promedio entre el ingreso al refugio y la adopción, por especie.", clinico: false },
  { ruta: "reportes/porcentaje-solicitudes-por-estado", titulo: "Solicitudes por estado", pregunta: "Qué porcentaje de las solicitudes terminó en cada estado.", clinico: false },
  { ruta: "reportes/adoptantes-multiples-solicitudes", titulo: "Adoptantes con varias solicitudes", pregunta: "Quiénes han presentado más de una solicitud y cuántas les aprobaron.", clinico: false },
  { ruta: "reportes/animales-mas-de-180-dias", titulo: "Más de 180 días en el refugio", pregunta: "Animales que llevan más de seis meses sin ser adoptados.", clinico: false },
  { ruta: "adoptantes/por-especie-solicitada", titulo: "Adoptantes por especie solicitada", pregunta: "Quiénes han solicitado animales de una especie (subconsulta con IN).", clinico: false, soloCoordinador: true, parametro: { nombre: "especie", etiqueta: "Especie", tipo: "text", inicial: "Perro" } },
  { ruta: "reportes/proximas-dosis", titulo: "Próximas dosis", pregunta: "Animales con una dosis que vence en los próximos días.", clinico: true, parametro: { nombre: "dias", etiqueta: "Días", tipo: "number", inicial: "15" } },
  { ruta: "reportes/tratamientos-activos", titulo: "Tratamientos activos", pregunta: "Animales en tratamiento, con su diagnóstico y veterinario.", clinico: true },
  { ruta: "reportes/vacunas-por-veterinario", titulo: "Vacunas por veterinario", pregunta: "Vacunas aplicadas por cada veterinario en el último semestre.", clinico: true },
  { ruta: "reportes/animales-sin-vacunas", titulo: "Disponibles sin vacunas", pregunta: "Animales disponibles que no han recibido ninguna vacuna (subconsulta NOT EXISTS).", clinico: true },
  { ruta: "reportes/vacunas-sin-aplicar", titulo: "Vacunas nunca aplicadas", pregunta: "Vacunas del catálogo que no se han usado (subconsulta NOT IN).", clinico: true },
];

/** Nombres legibles para las columnas que devuelve la API. */
const COLUMNAS: Record<string, string> = {
  especie: "Especie", totalAnimales: "Total", disponibles: "Disponibles", adoptados: "Adoptados",
  promedioDiasEnRefugio: "Días promedio en el refugio", anio: "Año", mes: "Mes", totalAdopciones: "Adopciones",
  promedioDias: "Días promedio", estado: "Estado", total: "Total", porcentaje: "Porcentaje",
  idAdoptante: "Código", documento: "Documento", adoptante: "Adoptante", totalSolicitudes: "Solicitudes",
  aprobadas: "Aprobadas", idAnimal: "Código", animal: "Animal", nombre: "Nombre", fechaIngreso: "Ingreso",
  diasEnRefugio: "Días en el refugio", estadoAdopcion: "Adopción", estadoSalud: "Salud", vacuna: "Vacuna",
  fechaProximaDosis: "Próxima dosis", diasRestantes: "Faltan (días)", diagnostico: "Diagnóstico",
  medicamento: "Medicamento", veterinario: "Veterinario", fechaInicio: "Inicio", idVeterinario: "Código",
  totalVacunas: "Vacunas aplicadas", idVacuna: "Código", enfermedadPreviene: "Previene", nombres: "Nombres",
  apellidos: "Apellidos", ciudad: "Ciudad", raza: "Raza", sexo: "Sexo", edadAnios: "Edad (años)",
};
const OCULTAS = new Set(["descripcion", "urlFoto", "telefono", "correo", "direccion", "fechaNacimiento", "tipoVivienda"]);
const MESES = ["enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"];

let seleccionado = 0;

export async function vistaReportes(): Promise<Node> {
  const rol = sesion()?.rol;
  const disponibles = REPORTES.filter((r) => (rol === "ROLE_VETERINARIO" ? r.clinico : !r.soloCoordinador || rol === "ROLE_COORDINADOR"));
  if (seleccionado >= disponibles.length) seleccionado = 0;

  const lista = h("nav", { class: "reportes-lista", "aria-label": "Reportes disponibles" });
  const detalle = h("div", { class: "reporte-detalle panel" });

  const pintarLista = () =>
    lista.replaceChildren(
      ...disponibles.map((r, i) =>
        h(
          "button",
          {
            type: "button",
            class: "reporte-opcion",
            "aria-current": i === seleccionado ? "true" : undefined,
            onclick: () => {
              seleccionado = i;
              pintarLista();
              void abrir(disponibles[i], detalle);
            },
          },
          r.titulo,
        ),
      ),
    );
  pintarLista();
  void abrir(disponibles[seleccionado], detalle);

  return h(
    "section",
    { class: "vista" },
    encabezado("Reportes", rol === "ROLE_VETERINARIO" ? "Reportes clínicos del refugio." : "Preguntas de negocio que responde la base de datos."),
    h("div", { class: "reportes" }, lista, detalle),
  );
}

async function abrir(r: Reporte, destino: HTMLElement): Promise<void> {
  const resultado = h("div", { class: "reporte-resultado" });
  let valor = r.parametro?.inicial ?? "";

  const cargar = async () => {
    resultado.replaceChildren(cargando());
    try {
      const filas = await api<FilaReporte[]>(r.ruta, { params: r.parametro ? { [r.parametro.nombre]: valor } : {} });
      resultado.replaceChildren(filas.length === 0 ? vacio("Este reporte no tiene resultados con los datos actuales") : tablaReporte(filas));
    } catch (error) {
      resultado.replaceChildren(alerta(error));
    }
  };

  let control: Node | null = null;
  if (r.parametro) {
    const p = r.parametro;
    const input = h("input", { id: "parametro-reporte", class: "control control-corto", type: p.tipo, value: valor, min: p.tipo === "number" ? 0 : undefined });
    const form = h(
      "form",
      { class: "reporte-parametro" },
      h("label", { for: "parametro-reporte" }, p.etiqueta),
      input,
      h("button", { type: "submit", class: "boton boton-secundario boton-compacto" }, "Consultar"),
    );
    form.addEventListener("submit", (e) => {
      e.preventDefault();
      valor = input.value.trim();
      void cargar();
    });
    control = form;
  }

  destino.replaceChildren(
    h("h2", {}, r.titulo),
    h("p", { class: "reporte-pregunta" }, r.pregunta),
    h("p", { class: "reporte-ruta dato-mono" }, `GET /api/${r.ruta}`),
    control ?? "",
    resultado,
  );
  await cargar();
}

function tablaReporte(filas: FilaReporte[]): Node {
  const claves = Object.keys(filas[0]).filter((c) => !OCULTAS.has(c));
  return tabla<FilaReporte>(
    claves.map((clave) => ({
      titulo: COLUMNAS[clave] ?? clave,
      valor: (f) => celda(clave, f[clave]),
    })),
    filas,
  );
}

function celda(clave: string, valor: unknown): Node | string {
  if (valor === null || valor === undefined) return "—";
  if (clave === "idAnimal") return placa(Number(valor));
  if (clave === "estado" || clave === "estadoAdopcion" || clave === "estadoSalud") return estado(String(valor));
  if (clave === "mes" && typeof valor === "number") return MESES[valor - 1] ?? String(valor);
  if (clave === "porcentaje") return h("span", { class: "dato-mono" }, `${String(valor).replace(".", ",")} %`);
  if (clave.startsWith("id") || clave === "documento" || clave.startsWith("fecha") || typeof valor === "number") {
    return h("span", { class: "dato-mono" }, String(valor).replace(/^(\d+)\.(\d+)$/, "$1,$2"));
  }
  return String(valor);
}
