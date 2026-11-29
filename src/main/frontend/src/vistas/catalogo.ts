/**
 * Catálogo público (RF-04): animales con estado "Disponible", con filtros por
 * especie, sexo y rango de edad. Consume GET /api/animales/disponibles, que lee
 * la vista v_animales_disponibles, y GET /api/especies para el filtro.
 */
import { api } from "../api.js";
import type { AnimalCatalogo, Especie } from "../tipos.js";
import { alerta, cargando, diasDesde, edadTexto, estado, h, placa, retrato, vacio } from "../ui.js";

interface Filtros {
  idEspecie: string;
  sexo: string;
  edadMin: string;
  edadMax: string;
}

const filtros: Filtros = { idEspecie: "", sexo: "", edadMin: "", edadMax: "" };

export async function vistaCatalogo(): Promise<Node> {
  const especies = await api<Especie[]>("especies");
  const resultados = h("div", { class: "catalogo-resultados", "aria-live": "polite" });
  const titular = h("div", { class: "catalogo-titular" });

  const cargar = async () => {
    resultados.replaceChildren(cargando("Buscando animales…"));
    try {
      const animales = await api<AnimalCatalogo[]>("animales/disponibles", {
        params: { idEspecie: filtros.idEspecie, sexo: filtros.sexo, edadMin: filtros.edadMin, edadMax: filtros.edadMax },
      });
      pintarTitular(titular, animales, hayFiltros());
      resultados.replaceChildren(
        animales.length === 0
          ? vacio("Ningún animal coincide con estos filtros", "Prueba con otra especie o amplía el rango de edad.")
          : h("ul", { class: "rejilla-animales" }, animales.map(tarjeta)),
      );
    } catch (error) {
      resultados.replaceChildren(alerta(error));
    }
  };

  const formulario = barraFiltros(especies, cargar);
  await cargar();
  return h("section", { class: "vista vista-catalogo" }, titular, formulario, resultados);
}

function hayFiltros(): boolean {
  return Object.values(filtros).some((v) => v !== "");
}

/** El titular usa los datos reales: cuántos esperan y quién lleva más tiempo. */
function pintarTitular(destino: HTMLElement, animales: AnimalCatalogo[], filtrado: boolean): void {
  const total = animales.length;
  const masAntiguo = [...animales].sort((a, b) => a.fechaIngreso.localeCompare(b.fechaIngreso))[0];
  const frase =
    total === 0 ? "Ningún animal disponible" : total === 1 ? "Un animal espera un hogar" : `${total} animales esperan un hogar`;
  const titulo = h("h1", { tabindex: "-1" }, filtrado && total > 0 ? `${frase} con estos filtros` : frase);
  // Sin animales no hay a quién nombrar: solo se muestra el título (la caja vacía explica qué hacer).
  if (!masAntiguo) {
    destino.replaceChildren(titulo);
    return;
  }
  destino.replaceChildren(
    titulo,
    h(
      "p",
      { class: "catalogo-espera" },
      h("a", { href: `#/animal/${masAntiguo.idAnimal}` }, masAntiguo.nombre),
      ` lleva ${diasDesde(masAntiguo.fechaIngreso)} días en el refugio. Cada ficha muestra su salud y sus vacunas antes de que vengas a conocerlo.`,
    ),
  );
}

function barraFiltros(especies: Especie[], alCambiar: () => Promise<void>): HTMLFormElement {
  const especie = h(
    "select",
    { id: "filtro-especie", name: "idEspecie", class: "control" },
    h("option", { value: "" }, "Todas"),
    especies.map((e) => h("option", { value: String(e.idEspecie), selected: filtros.idEspecie === String(e.idEspecie) }, e.nombreEspecie)),
  );

  const opcionesSexo = [
    { valor: "", texto: "Todos" },
    { valor: "Hembra", texto: "Hembra" },
    { valor: "Macho", texto: "Macho" },
  ];
  const sexo = h(
    "div",
    { class: "segmentado", role: "radiogroup", "aria-labelledby": "filtro-sexo" },
    opcionesSexo.map((o) =>
      h(
        "label",
        { class: "segmento" },
        h("input", { type: "radio", name: "sexo", value: o.valor, checked: filtros.sexo === o.valor }),
        h("span", {}, o.texto),
      ),
    ),
  );

  const edadMin = h("input", { id: "filtro-edad-min", name: "edadMin", type: "number", min: 0, max: 30, class: "control control-corto", value: filtros.edadMin, placeholder: "0" });
  const edadMax = h("input", { id: "filtro-edad-max", name: "edadMax", type: "number", min: 0, max: 30, class: "control control-corto", value: filtros.edadMax, placeholder: "30" });
  const limpiar = h("button", { type: "reset", class: "boton boton-texto" }, "Quitar filtros");

  const form = h(
    "form",
    { class: "filtros", "aria-label": "Filtrar animales" },
    h("div", { class: "filtro" }, h("label", { for: "filtro-especie" }, "Especie"), especie),
    h("div", { class: "filtro" }, h("span", { class: "etiqueta-filtro", id: "filtro-sexo" }, "Sexo"), sexo),
    h(
      "div",
      { class: "filtro" },
      h("span", { class: "etiqueta-filtro" }, "Edad en años"),
      h("div", { class: "rango" }, h("label", { for: "filtro-edad-min", class: "solo-lectores" }, "Edad mínima"), edadMin, h("span", { "aria-hidden": "true" }, "a"), h("label", { for: "filtro-edad-max", class: "solo-lectores" }, "Edad máxima"), edadMax),
    ),
    limpiar,
  );

  let espera: number | undefined;
  const aplicar = () => {
    const datos = new FormData(form);
    filtros.idEspecie = String(datos.get("idEspecie") ?? "");
    filtros.sexo = String(datos.get("sexo") ?? "");
    filtros.edadMin = String(datos.get("edadMin") ?? "");
    filtros.edadMax = String(datos.get("edadMax") ?? "");
    window.clearTimeout(espera);
    espera = window.setTimeout(() => void alCambiar(), 250);
  };
  form.addEventListener("input", aplicar);
  form.addEventListener("change", aplicar);
  form.addEventListener("submit", (e) => e.preventDefault());
  form.addEventListener("reset", () => window.setTimeout(aplicar, 0));
  return form;
}

function tarjeta(a: AnimalCatalogo): HTMLElement {
  const detalle = [a.especie, a.raza].filter(Boolean).join(", ");
  return h(
    "li",
    { class: "tarjeta-animal" },
    h(
      "a",
      { href: `#/animal/${a.idAnimal}`, class: "tarjeta-enlace", "aria-label": `${a.nombre}, ${detalle}. Ver ficha` },
      retrato(a.nombre, a.especie, a.urlFoto),
      placa(a.idAnimal),
      h(
        "div",
        { class: "tarjeta-cuerpo" },
        h("h2", { class: "tarjeta-nombre" }, a.nombre),
        h("p", { class: "tarjeta-detalle" }, detalle),
        h("p", { class: "tarjeta-datos" }, h("span", {}, a.sexo), h("span", {}, edadTexto(a.edadAnios))),
        a.descripcion && h("p", { class: "tarjeta-descripcion" }, a.descripcion),
        h("div", { class: "tarjeta-pie" }, estado(a.estadoSalud)),
      ),
    ),
  );
}
