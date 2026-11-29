/**
 * Módulo clínico del veterinario.
 * - Registrar vacuna (RF-13): POST /api/vacunas-aplicadas. La API exige que la
 *   vacuna sea de la especie del animal (RN-16) y firma con el veterinario del token.
 * - Registrar tratamiento (RF-14): POST /api/tratamientos; si queda abierto, el
 *   animal pasa a "En tratamiento" en la misma transacción.
 * - Finalizar tratamiento: PATCH /api/tratamientos/{id}/finalizar.
 * - Cambiar estado de salud (RF-15): PATCH /api/animales/{id}/estado-salud.
 * - Próximas dosis (RF-16): GET /api/reportes/proximas-dosis.
 */
import { api } from "../api.js";
import { mostrar } from "../enrutador.js";
import type { Animal, Especie, FilaReporte, Tratamiento, Vacuna } from "../tipos.js";
import { alerta, aviso, cargando, confirmar, dialogo, encabezado, enlace, estado, fecha, formulario, h, placa, tabla, vacio } from "../ui.js";

type Pestana = "pacientes" | "tratamientos" | "dosis";
let pestanaActual: Pestana = "pacientes";

const hoy = (): string => {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
};

export async function vistaClinica(): Promise<Node> {
  const [animales, especies, tratamientos] = await Promise.all([
    api<Animal[]>("animales"),
    api<Especie[]>("especies"),
    api<Tratamiento[]>("tratamientos"),
  ]);
  const especie = new Map(especies.map((e) => [e.idEspecie, e.nombreEspecie]));
  const animal = new Map(animales.map((a) => [a.idAnimal, a]));
  const activos = tratamientos.filter((t) => t.fechaFin === null);
  const contenido = h("div", { class: "pestana-contenido" });

  const etiquetas: [Pestana, string, number | null][] = [
    ["pacientes", "Pacientes", animales.length],
    ["tratamientos", "Tratamientos activos", activos.length],
    ["dosis", "Próximas dosis", null],
  ];
  const pestanas = h("div", { class: "pestanas", role: "tablist", "aria-label": "Secciones del módulo clínico" });

  const pintar = () => {
    pestanas.replaceChildren(
      ...etiquetas.map(([clave, texto, total]) =>
        h(
          "button",
          {
            type: "button",
            role: "tab",
            class: "pestana",
            "aria-selected": String(pestanaActual === clave),
            onclick: () => {
              pestanaActual = clave;
              pintar();
            },
          },
          texto,
          total !== null && h("span", { class: "chip-total dato-mono" }, String(total)),
        ),
      ),
    );
    if (pestanaActual === "pacientes") contenido.replaceChildren(pacientes(animales, especie));
    else if (pestanaActual === "tratamientos") contenido.replaceChildren(tratamientosActivos(activos, animal));
    else void proximasDosis(contenido);
  };
  pintar();

  return h("section", { class: "vista" }, encabezado("Módulo clínico", "Registra vacunas, tratamientos y cambios en el estado de salud."), pestanas, contenido);
}

function pacientes(animales: Animal[], especie: Map<number, string>): Node {
  const orden: Record<string, number> = { Crítico: 0, "En tratamiento": 1, "En recuperación": 2, Sano: 3 };
  const lista = [...animales].sort((a, b) => (orden[a.estadoSalud] ?? 9) - (orden[b.estadoSalud] ?? 9) || a.nombre.localeCompare(b.nombre));
  return tabla<Animal>(
    [
      { titulo: "Código", valor: (a) => placa(a.idAnimal) },
      { titulo: "Paciente", valor: (a) => h("span", {}, enlace(a.nombre, `/animal/${a.idAnimal}`), h("span", { class: "celda-sub" }, [especie.get(a.idEspecie), a.raza].filter(Boolean).join(", "))) },
      { titulo: "Salud", valor: (a) => estado(a.estadoSalud) },
      { titulo: "Adopción", valor: (a) => estado(a.estadoAdopcion) },
    ],
    lista,
    (a) => [
      h("button", { type: "button", class: "boton boton-primario boton-compacto", onclick: () => registrarVacuna(a, especie.get(a.idEspecie) ?? "") }, "Vacuna"),
      h("button", { type: "button", class: "boton boton-secundario boton-compacto", onclick: () => registrarTratamiento(a) }, "Tratamiento"),
      h("button", { type: "button", class: "boton boton-secundario boton-compacto", onclick: () => cambiarSalud(a) }, "Estado de salud"),
    ],
  );
}

function tratamientosActivos(activos: Tratamiento[], animal: Map<number, Animal>): Node {
  if (activos.length === 0) return vacio("No hay tratamientos activos", "Los tratamientos sin fecha de finalización aparecen aquí.");
  const zonaError = h("div", { class: "zona-error" });
  const finalizar = async (t: Tratamiento) => {
    const nombre = animal.get(t.idAnimal)?.nombre ?? `el animal ${t.idAnimal}`;
    const ok = await confirmar(
      `¿Finalizar el tratamiento de ${nombre}?`,
      `Se registra hoy como fecha de finalización. Si ${nombre} no tiene otros tratamientos activos, su estado pasa a "En recuperación".`,
      "Finalizar tratamiento",
    );
    if (!ok) return;
    try {
      await api(`tratamientos/${t.idTratamiento}/finalizar`, { metodo: "PATCH", cuerpo: { fechaFin: hoy() } });
      aviso("Tratamiento finalizado");
      void mostrar();
    } catch (error) {
      zonaError.replaceChildren(alerta(error));
    }
  };
  return h(
    "div",
    {},
    zonaError,
    tabla<Tratamiento>(
      [
        { titulo: "Paciente", valor: (t) => h("span", { class: "celda-animal" }, placa(t.idAnimal), enlace(animal.get(t.idAnimal)?.nombre ?? "—", `/animal/${t.idAnimal}`)) },
        { titulo: "Diagnóstico", valor: (t) => h("strong", {}, t.diagnostico), clase: "col-ancha" },
        { titulo: "Medicamento", valor: (t) => t.medicamento },
        { titulo: "Desde", valor: (t) => fecha(t.fechaInicio) },
      ],
      activos,
      (t) => [h("button", { type: "button", class: "boton boton-secundario boton-compacto", onclick: () => void finalizar(t) }, "Finalizar")],
    ),
  );
}

async function proximasDosis(destino: HTMLElement): Promise<void> {
  destino.replaceChildren(cargando());
  const dias = 30;
  try {
    const filas = await api<FilaReporte[]>("reportes/proximas-dosis", { params: { dias } });
    destino.replaceChildren(
      h("p", { class: "nota" }, `Vacunas cuya siguiente dosis vence en los próximos ${dias} días.`),
      filas.length === 0
        ? vacio("No hay dosis próximas a vencer")
        : tabla<FilaReporte>(
            [
              { titulo: "Paciente", valor: (f) => h("span", { class: "celda-animal" }, placa(Number(f.idAnimal)), String(f.animal ?? "")) },
              { titulo: "Especie", valor: (f) => String(f.especie ?? "") },
              { titulo: "Vacuna", valor: (f) => h("strong", {}, String(f.vacuna ?? "")) },
              { titulo: "Próxima dosis", valor: (f) => fecha(f.fechaProximaDosis as string) },
              { titulo: "Faltan", valor: (f) => h("span", { class: "dato-mono" }, `${f.diasRestantes ?? "?"} días`) },
            ],
            filas,
          ),
    );
  } catch (error) {
    destino.replaceChildren(alerta(error));
  }
}

async function registrarVacuna(a: Animal, nombreEspecie: string): Promise<void> {
  const vacunas = await api<Vacuna[]>(`vacunas/especie/${a.idEspecie}`).catch(() => [] as Vacuna[]);
  let dlg: HTMLDialogElement;
  const contenido =
    vacunas.length === 0
      ? vacio(`No hay vacunas registradas para ${nombreEspecie.toLowerCase()}`, "Pide al coordinador que agregue la vacuna al catálogo.")
      : formulario(
          [
            {
              nombre: "idVacuna",
              etiqueta: "Vacuna",
              tipo: "select",
              requerido: true,
              numerico: true,
              ancho: "completo",
              opciones: vacunas.map((v) => ({ valor: String(v.idVacuna), etiqueta: `${v.nombre} (previene ${v.enfermedadPreviene.toLowerCase()})` })),
              ayuda: `Solo se listan las vacunas para ${nombreEspecie.toLowerCase()}.`,
            },
            { nombre: "fechaAplicacion", etiqueta: "Fecha de aplicación", tipo: "date", requerido: true, max: hoy(), mensajeInvalido: "La fecha de aplicación no puede ser futura" },
            { nombre: "numeroDosis", etiqueta: "Número de dosis", tipo: "number", requerido: true, min: 1 },
            { nombre: "fechaProximaDosis", etiqueta: "Próxima dosis", tipo: "date", ayuda: "Debe ser posterior a la aplicación." },
          ],
          { fechaAplicacion: hoy(), numeroDosis: 1 },
          {
            textoEnviar: "Registrar vacuna",
            alEnviar: async (datos) => {
              await api("vacunas-aplicadas", { metodo: "POST", cuerpo: { ...datos, idAnimal: a.idAnimal } });
              dlg.close();
              aviso(`Vacuna registrada en la ficha de ${a.nombre}`);
              void mostrar();
            },
          },
        );
  dlg = dialogo(`Registrar vacuna a ${a.nombre}`, h("div", { class: "dialogo-cuerpo" }, contenido), "Queda firmada con tu nombre de veterinario.");
}

function registrarTratamiento(a: Animal): void {
  let dlg: HTMLDialogElement;
  const form = formulario(
    [
      { nombre: "diagnostico", etiqueta: "Diagnóstico", requerido: true, ancho: "completo" },
      { nombre: "medicamento", etiqueta: "Medicamento o terapia", requerido: true, ancho: "completo" },
      { nombre: "fechaInicio", etiqueta: "Inicio", tipo: "date", requerido: true },
      { nombre: "fechaFin", etiqueta: "Finalización", tipo: "date", ayuda: "Déjala vacía si el tratamiento sigue activo." },
    ],
    { fechaInicio: hoy() },
    {
      textoEnviar: "Registrar tratamiento",
      alEnviar: async (datos) => {
        await api("tratamientos", { metodo: "POST", cuerpo: { ...datos, idAnimal: a.idAnimal } });
        dlg.close();
        aviso(datos.fechaFin ? "Tratamiento registrado" : `Tratamiento registrado: ${a.nombre} pasa a "En tratamiento"`);
        void mostrar();
      },
    },
  );
  dlg = dialogo(`Registrar tratamiento a ${a.nombre}`, h("div", { class: "dialogo-cuerpo" }, form));
}

function cambiarSalud(a: Animal): void {
  let dlg: HTMLDialogElement;
  const form = formulario(
    [
      {
        nombre: "estadoSalud",
        etiqueta: "Estado de salud",
        tipo: "select",
        requerido: true,
        ancho: "completo",
        opciones: ["Sano", "En tratamiento", "En recuperación", "Crítico"].map((v) => ({ valor: v, etiqueta: v })),
      },
    ],
    { estadoSalud: a.estadoSalud },
    {
      textoEnviar: "Guardar estado",
      alEnviar: async (datos) => {
        await api(`animales/${a.idAnimal}/estado-salud`, { metodo: "PATCH", cuerpo: { estadoSalud: datos.estadoSalud } });
        dlg.close();
        aviso(`Estado de salud de ${a.nombre} actualizado`);
        void mostrar();
      },
    },
  );
  dlg = dialogo(`Estado de salud de ${a.nombre}`, h("div", { class: "dialogo-cuerpo" }, h("p", { class: "nota" }, "Estado actual: ", estado(a.estadoSalud)), form));
}
