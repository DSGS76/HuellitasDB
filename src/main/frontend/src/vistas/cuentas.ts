/**
 * Cuentas por aprobar (solo coordinador): veterinarios que se registraron desde
 * la web y no pueden iniciar sesión hasta ser aprobados.
 * - Aprobar: PATCH /api/cuentas/{id}/aprobar (activo = TRUE).
 * - Rechazar: DELETE /api/cuentas/{id} (borra la cuenta y el veterinario).
 */
import { api } from "../api.js";
import { mostrar } from "../enrutador.js";
import { alerta, aviso, confirmar, encabezado, h, tabla, vacio } from "../ui.js";
import { pestanasAdministracion } from "./administracion.js";

interface VeterinarioPendiente {
  idUsuario: number;
  correo: string;
  idVeterinario: number;
  documento: string;
  nombres: string;
  apellidos: string;
  tarjetaProfesional: string;
  telefono: string;
}

export async function vistaCuentas(): Promise<Node> {
  const [pendientes, pestanas] = await Promise.all([
    api<VeterinarioPendiente[]>("cuentas/veterinarios-pendientes"),
    pestanasAdministracion("cuentas"),
  ]);
  const zonaError = h("div", { class: "zona-error" });

  const decidir = async (v: VeterinarioPendiente, aprobar: boolean) => {
    const nombre = `${v.nombres} ${v.apellidos}`;
    const ok = aprobar
      ? await confirmar(`¿Aprobar la cuenta de ${nombre}?`, `Podrá ingresar con ${v.correo} y registrar vacunas, tratamientos y el estado de salud de los animales.`, "Aprobar cuenta")
      : await confirmar(`¿Rechazar la solicitud de ${nombre}?`, "Se eliminan la solicitud y los datos del veterinario. Si fue un error, deberá registrarse de nuevo.", "Rechazar solicitud", true);
    if (!ok) return;
    zonaError.replaceChildren();
    try {
      if (aprobar) await api(`cuentas/${v.idUsuario}/aprobar`, { metodo: "PATCH" });
      else await api(`cuentas/${v.idUsuario}`, { metodo: "DELETE" });
      aviso(aprobar ? `Cuenta aprobada: ${nombre} ya puede ingresar` : "Solicitud rechazada");
      void mostrar();
    } catch (error) {
      zonaError.replaceChildren(alerta(error));
    }
  };

  const mono = (texto: string) => h("span", { class: "dato-mono" }, texto);
  const cuerpo =
    pendientes.length === 0
      ? vacio("No hay cuentas por aprobar", "Cuando un veterinario solicite su cuenta desde la página de registro, aparecerá aquí.")
      : tabla<VeterinarioPendiente>(
          [
            { titulo: "Veterinario", valor: (v) => h("span", {}, h("strong", {}, `${v.nombres} ${v.apellidos}`), h("span", { class: "celda-sub" }, v.correo)) },
            { titulo: "Tarjeta profesional", valor: (v) => mono(v.tarjetaProfesional) },
            { titulo: "Documento", valor: (v) => mono(v.documento) },
            { titulo: "Teléfono", valor: (v) => mono(v.telefono) },
          ],
          pendientes,
          (v) => [
            h("button", { type: "button", class: "boton boton-primario boton-compacto", onclick: () => void decidir(v, true) }, "Aprobar"),
            h("button", { type: "button", class: "boton boton-peligro-suave boton-compacto", onclick: () => void decidir(v, false) }, "Rechazar"),
          ],
        );

  return h(
    "section",
    { class: "vista" },
    encabezado(
      "Administración",
      pendientes.length === 0
        ? "No hay veterinarios esperando aprobación."
        : pendientes.length === 1
          ? "Un veterinario espera la aprobación de su cuenta."
          : `${pendientes.length} veterinarios esperan la aprobación de su cuenta.`,
    ),
    pestanas,
    h("p", { class: "nota" }, "Verifica la tarjeta profesional antes de aprobar: una cuenta aprobada puede registrar vacunas y tratamientos."),
    zonaError,
    cuerpo,
  );
}
