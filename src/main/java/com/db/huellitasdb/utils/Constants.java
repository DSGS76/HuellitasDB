package com.db.huellitasdb.utils;

/**
 * Constantes centralizadas de la API REST.
 *
 * Aquí se definen las rutas base y las subrutas de cada recurso para que los
 * controladores no repitan cadenas de texto. Al cambiar una URL solo se modifica
 * este archivo y todos los endpoints quedan actualizados.
 *
 * Las rutas se construyen concatenando constantes, por lo que siguen siendo
 * expresiones constantes válidas dentro de las anotaciones de Spring.
 */
public final class Constants {

    private Constants() {
    }

    /** Prefijo común de todos los endpoints. */
    public static final class Global {
        public static final String API_BASE_PATH = "/api";

        private Global() {
        }
    }

    /** Endpoints de autenticación (login, registro de adoptantes y sesión actual). */
    public static final class Auth {
        public static final String BASE = Global.API_BASE_PATH + "/auth";
        public static final String LOGIN = "/login";
        public static final String REGISTRO = "/registro";
        public static final String REGISTRO_VETERINARIO = "/registro-veterinario";
        public static final String YO = "/yo";

        private Auth() {
        }
    }

    /** Cuentas de acceso: aprobación de veterinarios y desactivación de accesos (coordinador). */
    public static final class Cuenta {
        public static final String BASE = Global.API_BASE_PATH + "/cuentas";
        public static final String BY_ID = "/{id}";
        public static final String VETERINARIOS_PENDIENTES = "/veterinarios-pendientes";
        public static final String APROBAR = "/{id}/aprobar";
        public static final String ACCESOS = "/accesos";
        public static final String ACCESO = "/{id}/acceso";

        private Cuenta() {
        }
    }

    /**
     * Roles de la aplicación tal como se guardan en usuario_sistema.rol.
     * Spring Security los compara con hasRole("ADOPTANTE"), que agrega el prefijo ROLE_.
     */
    public static final class Roles {
        public static final String ADOPTANTE = "ADOPTANTE";
        public static final String VETERINARIO = "VETERINARIO";
        public static final String COORDINADOR = "COORDINADOR";
        public static final String REPORTES = "REPORTES";
        public static final String PREFIJO = "ROLE_";

        private Roles() {
        }
    }

    /** Endpoints del recurso especie. */
    public static final class Especie {
        public static final String BASE = Global.API_BASE_PATH + "/especies";
        public static final String BY_ID = "/{id}";

        private Especie() {
        }
    }

    /** Endpoints del recurso animal, incluido el catálogo público y la ficha. */
    public static final class Animal {
        public static final String BASE = Global.API_BASE_PATH + "/animales";
        public static final String BY_ID = "/{id}";
        public static final String DISPONIBLES = "/disponibles";
        public static final String FICHA = "/{id}/ficha";
        public static final String ESTADO_SALUD = "/{id}/estado-salud";

        private Animal() {
        }
    }

    /** Endpoints del recurso adoptante. */
    public static final class Adoptante {
        public static final String BASE = Global.API_BASE_PATH + "/adoptantes";
        public static final String BY_ID = "/{id}";
        public static final String POR_ESPECIE_SOLICITADA = "/por-especie-solicitada";

        private Adoptante() {
        }
    }

    /** Endpoints del recurso veterinario. */
    public static final class Veterinario {
        public static final String BASE = Global.API_BASE_PATH + "/veterinarios";
        public static final String BY_ID = "/{id}";

        private Veterinario() {
        }
    }

    /** Endpoints del catálogo de vacunas. */
    public static final class Vacuna {
        public static final String BASE = Global.API_BASE_PATH + "/vacunas";
        public static final String BY_ID = "/{id}";
        public static final String POR_ESPECIE = "/especie/{idEspecie}";

        private Vacuna() {
        }
    }

    /** Endpoints del historial de vacunas aplicadas. */
    public static final class VacunaAplicada {
        public static final String BASE = Global.API_BASE_PATH + "/vacunas-aplicadas";
        public static final String BY_ID = "/{id}";
        public static final String POR_ANIMAL = "/animal/{idAnimal}";

        private VacunaAplicada() {
        }
    }

    /** Endpoints del historial de tratamientos. */
    public static final class Tratamiento {
        public static final String BASE = Global.API_BASE_PATH + "/tratamientos";
        public static final String BY_ID = "/{id}";
        public static final String POR_ANIMAL = "/animal/{idAnimal}";
        public static final String FINALIZAR = "/{id}/finalizar";

        private Tratamiento() {
        }
    }

    /** Endpoints del proceso de adopción. */
    public static final class SolicitudAdopcion {
        public static final String BASE = Global.API_BASE_PATH + "/solicitudes";
        public static final String BY_ID = "/{id}";
        public static final String POR_ADOPTANTE = "/adoptante/{idAdoptante}";
        public static final String RESPUESTA = "/{id}/respuesta";
        public static final String CANCELAR = "/{id}/cancelar";

        private SolicitudAdopcion() {
        }
    }

    /** Endpoints del panel de reportes. */
    public static final class Reporte {
        public static final String BASE = Global.API_BASE_PATH + "/reportes";
        public static final String ESPECIES = "/especies";
        public static final String PROXIMAS_DOSIS = "/proximas-dosis";
        public static final String ADOPCIONES_MENSUALES = "/adopciones-mensuales";
        public static final String TIEMPO_PROMEDIO_ADOPCION = "/tiempo-promedio-adopcion";
        public static final String ANIMALES_SIN_VACUNAS = "/animales-sin-vacunas";
        public static final String VACUNAS_SIN_APLICAR = "/vacunas-sin-aplicar";
        public static final String TRATAMIENTOS_ACTIVOS = "/tratamientos-activos";
        public static final String VACUNAS_POR_VETERINARIO = "/vacunas-por-veterinario";
        public static final String PORCENTAJE_ESTADOS = "/porcentaje-solicitudes-por-estado";
        public static final String ADOPTANTES_MULTIPLES_SOLICITUDES = "/adoptantes-multiples-solicitudes";
        public static final String ANIMALES_MAS_180_DIAS = "/animales-mas-de-180-dias";

        private Reporte() {
        }
    }
}
