/**
 * Tipos de los datos que devuelve la API REST de HuellitasDB.
 * Reflejan los records y modelos de Java (com.db.huellitasdb.model y .dto);
 * las fechas llegan como texto ISO (AAAA-MM-DD).
 */

export type Rol = "ROLE_ADOPTANTE" | "ROLE_VETERINARIO" | "ROLE_COORDINADOR" | "ROLE_REPORTES";

export interface Sesion {
  correo: string;
  rol: Rol;
  idAdoptante: number | null;
  idVeterinario: number | null;
}

export interface LoginResponse {
  token: string;
  tipo: string;
  expiraEnSegundos: number;
  usuario: Sesion;
}

export interface Especie {
  idEspecie: number;
  nombreEspecie: string;
}

export interface Animal {
  idAnimal: number;
  nombre: string;
  idEspecie: number;
  raza: string | null;
  sexo: string;
  fechaNacimientoAprox: string | null;
  fechaIngreso: string;
  estadoSalud: string;
  estadoAdopcion: string;
  descripcion: string | null;
  urlFoto: string | null;
}

export interface AnimalCatalogo {
  idAnimal: number;
  nombre: string;
  especie: string;
  raza: string | null;
  sexo: string;
  edadAnios: number | null;
  fechaIngreso: string;
  estadoSalud: string;
  descripcion: string | null;
  urlFoto: string | null;
}

export interface HistorialVacunacion {
  vacuna: string;
  enfermedadPreviene: string;
  numeroDosis: number;
  fechaAplicacion: string;
  fechaProximaDosis: string | null;
  veterinario: string;
}

export interface Tratamiento {
  idTratamiento: number;
  idAnimal: number;
  idVeterinario: number;
  diagnostico: string;
  medicamento: string;
  fechaInicio: string;
  fechaFin: string | null;
}

export interface FichaAnimal {
  animal: Animal;
  especie: string;
  historialVacunacion: HistorialVacunacion[];
  tratamientos: Tratamiento[];
}

export interface Adoptante {
  idAdoptante: number;
  documento: string;
  nombres: string;
  apellidos: string;
  fechaNacimiento: string;
  telefono: string;
  correo: string;
  direccion: string;
  ciudad: string;
  tipoVivienda: string;
}

export interface Veterinario {
  idVeterinario: number;
  documento: string;
  nombres: string;
  apellidos: string;
  tarjetaProfesional: string;
  telefono: string;
  correo: string;
}

export interface Vacuna {
  idVacuna: number;
  nombre: string;
  enfermedadPreviene: string;
  idEspecie: number;
}

export interface SolicitudAdopcion {
  idSolicitud: number;
  idAdoptante: number;
  idAnimal: number;
  fechaSolicitud: string;
  motivo: string;
  estado: string;
  fechaRespuesta: string | null;
  observacion: string | null;
}

/** Fila genérica de un reporte: la tabla se arma a partir de sus claves. */
export type FilaReporte = Record<string, unknown>;
