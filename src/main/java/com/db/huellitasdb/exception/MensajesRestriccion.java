package com.db.huellitasdb.exception;

import java.util.Map;
import java.util.Optional;

/**
 * Traduce cada restricción de sql/huellitasdb.sql a un mensaje que el usuario
 * entiende y que dice exactamente qué dato corregir.
 *
 * Se busca el nombre de la restricción dentro del mensaje de PostgreSQL. Así
 * funciona sin importar el idioma del servidor (en español PostgreSQL escribe
 * «chk_adoptante_mayor_edad»; en inglés, "chk_adoptante_mayor_edad").
 */
final class MensajesRestriccion {

    private MensajesRestriccion() {
    }

    /** CHECK, UNIQUE e índices únicos: el dato enviado no es válido o ya existe. */
    private static final Map<String, String> DATOS = Map.ofEntries(
            // especie
            Map.entry("uq_especie_nombre", "Ya existe una especie con ese nombre"),
            Map.entry("chk_especie_nombre_no_vacio", "El nombre de la especie no puede estar vacío"),
            // adoptante
            Map.entry("uq_adoptante_documento", "Ya hay un adoptante registrado con ese número de documento"),
            Map.entry("uq_adoptante_correo", "Ya hay un adoptante registrado con ese correo"),
            Map.entry("chk_adoptante_mayor_edad", "Debes ser mayor de 18 años: revisa la fecha de nacimiento"),
            Map.entry("chk_adoptante_telefono", "El teléfono debe tener solo números, entre 7 y 15 dígitos"),
            Map.entry("chk_adoptante_correo", "El correo no tiene un formato válido (ejemplo: nombre@dominio.com)"),
            Map.entry("chk_adoptante_tipo_vivienda", "El tipo de vivienda debe ser Casa, Apartamento, Finca u Otro"),
            // veterinario
            Map.entry("uq_veterinario_documento", "Ya hay un veterinario registrado con ese número de documento"),
            Map.entry("uq_veterinario_tarjeta", "Ya hay un veterinario registrado con esa tarjeta profesional"),
            Map.entry("uq_veterinario_correo", "Ya hay un veterinario registrado con ese correo"),
            Map.entry("chk_veterinario_telefono", "El teléfono debe tener solo números, entre 7 y 15 dígitos"),
            Map.entry("chk_veterinario_correo", "El correo no tiene un formato válido (ejemplo: nombre@dominio.com)"),
            // animal
            Map.entry("chk_animal_nombre_no_vacio", "El nombre del animal no puede estar vacío"),
            Map.entry("chk_animal_sexo", "El sexo debe ser Macho, Hembra o Desconocido"),
            Map.entry("chk_animal_estado_salud", "El estado de salud debe ser Sano, En tratamiento, En recuperación o Crítico"),
            Map.entry("chk_animal_estado_adopcion", "El estado de adopción debe ser Disponible, En proceso, Adoptado o No disponible"),
            Map.entry("chk_animal_nacimiento_ingreso", "La fecha de nacimiento no puede ser posterior a la fecha de ingreso"),
            Map.entry("chk_animal_ingreso_no_futuro", "La fecha de ingreso no puede ser una fecha futura"),
            Map.entry("chk_animal_url_foto", "El enlace de la foto debe empezar por http:// o https://"),
            Map.entry("chk_animal_critico_no_adoptado", "Un animal en estado de salud Crítico no puede ser adoptado (ni un animal adoptado quedar como Crítico). No se guardó ningún cambio"),
            // vacuna y vacuna aplicada
            Map.entry("uq_vacuna_nombre_especie", "Ya existe una vacuna con ese nombre para esa especie"),
            Map.entry("chk_vacuna_aplicada_dosis_positiva", "El número de dosis debe ser mayor que cero"),
            Map.entry("chk_vacuna_aplicada_proxima_posterior", "La próxima dosis debe ser posterior a la fecha de aplicación"),
            Map.entry("chk_vacuna_aplicada_fecha_no_futura", "La fecha de aplicación no puede ser una fecha futura"),
            Map.entry("uq_vacuna_aplicada_animal_vacuna_dosis", "Ese animal ya tiene registrada esa dosis de esa vacuna"),
            // tratamiento
            Map.entry("chk_tratamiento_fechas", "La fecha de finalización no puede ser anterior a la fecha de inicio"),
            Map.entry("chk_tratamiento_diagnostico_no_vacio", "El diagnóstico no puede estar vacío"),
            Map.entry("chk_tratamiento_medicamento_no_vacio", "El medicamento no puede estar vacío"),
            // solicitud de adopción
            Map.entry("chk_solicitud_estado", "El estado de la solicitud debe ser Pendiente, Aprobada, Rechazada o Cancelada"),
            Map.entry("chk_solicitud_respuesta_posterior", "La fecha de respuesta no puede ser anterior a la fecha de la solicitud"),
            Map.entry("chk_solicitud_fecha_no_futura", "La fecha de la solicitud no puede ser una fecha futura"),
            Map.entry("chk_solicitud_motivo_no_vacio", "El motivo de la adopción no puede estar vacío"),
            Map.entry("chk_solicitud_estado_respuesta", "Una solicitud respondida debe tener fecha de respuesta y una pendiente no"),
            Map.entry("uq_solicitud_pendiente_adoptante_animal", "Ya tienes una solicitud pendiente por este animal"),
            Map.entry("uq_una_aprobada_por_animal", "Este animal ya tiene una solicitud de adopción aprobada"),
            // cuentas de acceso
            Map.entry("uq_usuario_sistema_correo", "Ya existe una cuenta con ese correo"),
            Map.entry("chk_usuario_sistema_correo", "El correo no tiene un formato válido (ejemplo: nombre@dominio.com)"),
            Map.entry("uq_usuario_sistema_adoptante", "Ese adoptante ya tiene una cuenta de acceso"),
            Map.entry("uq_usuario_sistema_veterinario", "Ese veterinario ya tiene una cuenta de acceso"),
            Map.entry("chk_usuario_sistema_aprobada_activa", "Una cuenta sin aprobar no puede estar activa: apruébala primero en Cuentas por aprobar")
    );

    /**
     * Llaves foráneas: [mensaje al eliminar, mensaje al crear o modificar].
     * Al eliminar, el registro todavía tiene datos que dependen de él (ON DELETE RESTRICT);
     * al crear o modificar, el registro al que se hace referencia no existe.
     */
    private static final Map<String, String[]> REFERENCIAS = Map.ofEntries(
            Map.entry("fk_animal_especie", new String[]{
                    "No se puede eliminar la especie porque tiene animales registrados", "La especie indicada no existe"}),
            Map.entry("fk_vacuna_especie", new String[]{
                    "No se puede eliminar la especie porque tiene vacunas en el catálogo", "La especie indicada no existe"}),
            Map.entry("fk_vacuna_aplicada_animal", new String[]{
                    "No se puede eliminar el animal porque tiene vacunas aplicadas en su historial", "El animal indicado no existe"}),
            Map.entry("fk_vacuna_aplicada_vacuna", new String[]{
                    "No se puede eliminar la vacuna porque ya fue aplicada a algún animal", "La vacuna indicada no existe"}),
            Map.entry("fk_vacuna_aplicada_veterinario", new String[]{
                    "No se puede eliminar el veterinario porque tiene vacunas registradas a su nombre. Si ya no trabaja en el refugio, desactiva su acceso", "El veterinario indicado no existe"}),
            Map.entry("fk_tratamiento_animal", new String[]{
                    "No se puede eliminar el animal porque tiene tratamientos en su historial", "El animal indicado no existe"}),
            Map.entry("fk_tratamiento_veterinario", new String[]{
                    "No se puede eliminar el veterinario porque tiene tratamientos registrados a su nombre. Si ya no trabaja en el refugio, desactiva su acceso", "El veterinario indicado no existe"}),
            Map.entry("fk_solicitud_adoptante", new String[]{
                    "No se puede eliminar el adoptante porque tiene solicitudes de adopción. Si no debe seguir usando la aplicación, desactiva su acceso", "El adoptante indicado no existe"}),
            Map.entry("fk_solicitud_animal", new String[]{
                    "No se puede eliminar el animal porque tiene solicitudes de adopción", "El animal indicado no existe"}),
            Map.entry("fk_usuario_sistema_adoptante", new String[]{
                    "No se puede eliminar el adoptante porque tiene una cuenta de acceso a la aplicación", "El adoptante indicado no existe"}),
            Map.entry("fk_usuario_sistema_veterinario", new String[]{
                    "No se puede eliminar el veterinario porque tiene una cuenta de acceso a la aplicación", "El veterinario indicado no existe"})
    );

    static Optional<String> para(String detalleBaseDatos, boolean esEliminacion) {
        if (detalleBaseDatos == null) return Optional.empty();
        for (Map.Entry<String, String[]> e : REFERENCIAS.entrySet()) {
            if (contieneNombre(detalleBaseDatos, e.getKey())) {
                return Optional.of(e.getValue()[esEliminacion ? 0 : 1]);
            }
        }
        for (Map.Entry<String, String> e : DATOS.entrySet()) {
            if (contieneNombre(detalleBaseDatos, e.getKey())) return Optional.of(e.getValue());
        }
        return Optional.empty();
    }

    /** Evita que "uq_usuario_sistema_correo" coincida dentro de un nombre más largo. */
    private static boolean contieneNombre(String texto, String nombre) {
        int i = texto.indexOf(nombre);
        while (i >= 0) {
            int fin = i + nombre.length();
            boolean inicioOk = i == 0 || !Character.isLetterOrDigit(texto.charAt(i - 1)) && texto.charAt(i - 1) != '_';
            boolean finOk = fin == texto.length() || !Character.isLetterOrDigit(texto.charAt(fin)) && texto.charAt(fin) != '_';
            if (inicioOk && finOk) return true;
            i = texto.indexOf(nombre, i + 1);
        }
        return false;
    }
}
