export class ErrorApi extends Error {
    constructor(estado, mensaje) {
        super(mensaje);
        this.estado = estado;
        this.name = "ErrorApi";
    }
}
const CLAVE_SESION = "huellitas.sesion";
// La página se sirve en /huellitasdb/ y la API en /huellitasdb/api/
const BASE_API = new URL("api/", document.baseURI);
let guardada = leerSesion();
const oyentes = new Set();
function leerSesion() {
    try {
        const texto = localStorage.getItem(CLAVE_SESION);
        return texto ? JSON.parse(texto) : null;
    }
    catch {
        return null;
    }
}
function escribirSesion(valor) {
    guardada = valor;
    try {
        if (valor)
            localStorage.setItem(CLAVE_SESION, JSON.stringify(valor));
        else
            localStorage.removeItem(CLAVE_SESION);
    }
    catch {
        // Sin almacenamiento (modo privado): la sesión dura mientras la pestaña esté abierta.
    }
    oyentes.forEach((fn) => fn());
}
export function sesion() {
    return guardada?.usuario ?? null;
}
export function tieneRol(...roles) {
    const actual = sesion();
    return actual !== null && roles.includes(actual.rol);
}
export function alCambiarSesion(fn) {
    oyentes.add(fn);
}
export function cerrarSesion() {
    escribirSesion(null);
}
export async function api(ruta, opciones = {}) {
    const url = new URL(ruta.replace(/^\//, ""), BASE_API);
    for (const [clave, valor] of Object.entries(opciones.params ?? {})) {
        if (valor !== null && valor !== undefined && valor !== "")
            url.searchParams.set(clave, String(valor));
    }
    const headers = { Accept: "application/json" };
    if (opciones.cuerpo !== undefined)
        headers["Content-Type"] = "application/json";
    if (guardada)
        headers.Authorization = `Bearer ${guardada.token}`;
    let respuesta;
    try {
        respuesta = await fetch(url, {
            method: opciones.metodo ?? "GET",
            headers,
            body: opciones.cuerpo === undefined ? undefined : JSON.stringify(opciones.cuerpo),
        });
    }
    catch {
        throw new ErrorApi(0, "No hay conexión con la API. Revisa que el servidor de HuellitasDB esté encendido.");
    }
    const texto = respuesta.status === 204 ? "" : await respuesta.text();
    let datos = undefined;
    if (texto) {
        try {
            datos = JSON.parse(texto);
        }
        catch {
            datos = undefined;
        }
    }
    if (!respuesta.ok) {
        const mensaje = datos?.mensaje ?? `La API respondió con el código ${respuesta.status}`;
        // Token vencido o de una cuenta desactivada: se cierra la sesión local.
        if (respuesta.status === 401 && guardada)
            escribirSesion(null);
        throw new ErrorApi(respuesta.status, mensaje);
    }
    return datos;
}
export async function iniciarSesion(correo, password) {
    const r = await api("auth/login", { metodo: "POST", cuerpo: { correo, password } });
    escribirSesion({ token: r.token, usuario: r.usuario });
    return r.usuario;
}
export async function registrarAdoptante(datos) {
    const r = await api("auth/registro", { metodo: "POST", cuerpo: datos });
    escribirSesion({ token: r.token, usuario: r.usuario });
    return r.usuario;
}
export function mensajeDe(error) {
    if (error instanceof ErrorApi)
        return error.message;
    if (error instanceof Error)
        return error.message;
    return "Ocurrió un error inesperado";
}
