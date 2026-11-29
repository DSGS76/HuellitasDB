package com.db.huellitasdb.repository;

import com.db.huellitasdb.dto.AdopcionMensual;
import com.db.huellitasdb.dto.ProximaDosis;
import com.db.huellitasdb.dto.ReporteEspecie;
import com.db.huellitasdb.dto.TiempoPromedioAdopcion;
import com.db.huellitasdb.dto.TratamientoActivo;
import com.db.huellitasdb.dto.VacunaSinAplicar;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Consultas de solo lectura para el panel administrativo.
 * Aquí se concentran los JOIN, GROUP BY, agregaciones y subconsultas de los
 * reportes, separados de los repositorios CRUD para facilitar su mantenimiento.
 */
@Repository
public class ReporteRepository {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbc;

    public ReporteRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbc = namedJdbc;
    }

    /** R4: reporte calculado por la vista v_reporte_especie. */
    public List<ReporteEspecie> getReporteEspecies() {
        return jdbcTemplate.query("SELECT * FROM v_reporte_especie", (rs, rowNum) -> new ReporteEspecie(
                rs.getString("especie"), rs.getLong("total_animales"), rs.getLong("disponibles"),
                rs.getLong("adoptados"), rs.getBigDecimal("prom_dias_en_refugio")));
    }

    // RF-16: el intervalo se calcula en la BD con un parámetro entero seguro.
    public List<ProximaDosis> getProximasDosis(int dias) {
        String sql = """
                SELECT a.id_animal, a.nombre AS animal, e.nombre_especie AS especie,
                       v.nombre AS vacuna, va.fecha_proxima_dosis,
                       va.fecha_proxima_dosis - CURRENT_DATE AS dias_restantes
                FROM vacuna_aplicada va
                JOIN animal a ON a.id_animal = va.id_animal
                JOIN especie e ON e.id_especie = a.id_especie
                JOIN vacuna v ON v.id_vacuna = va.id_vacuna
                WHERE va.fecha_proxima_dosis BETWEEN CURRENT_DATE
                      AND CURRENT_DATE + (:dias * INTERVAL '1 day')
                ORDER BY va.fecha_proxima_dosis, a.nombre
                """;
        return namedJdbc.query(sql, new MapSqlParameterSource("dias", dias), (rs, rowNum) -> new ProximaDosis(
                rs.getInt("id_animal"), rs.getString("animal"), rs.getString("especie"),
                rs.getString("vacuna"), rs.getObject("fecha_proxima_dosis", LocalDate.class),
                rs.getInt("dias_restantes")));
    }

    // RF-17: el filtro de año es opcional; solo se agrega SQL fijo y valores parametrizados.
    public List<AdopcionMensual> getAdopcionesMensuales(Integer anio) {
        StringBuilder sql = new StringBuilder("""
                SELECT EXTRACT(YEAR FROM s.fecha_respuesta)::int AS anio,
                       EXTRACT(MONTH FROM s.fecha_respuesta)::int AS mes,
                       e.nombre_especie AS especie, COUNT(*) AS total_adopciones
                FROM solicitud_adopcion s
                JOIN animal a ON a.id_animal = s.id_animal
                JOIN especie e ON e.id_especie = a.id_especie
                WHERE s.estado = 'Aprobada'
                """);
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (anio != null) {
            sql.append(" AND EXTRACT(YEAR FROM s.fecha_respuesta) = :anio");
            params.addValue("anio", anio);
        }
        sql.append(" GROUP BY anio, mes, e.id_especie, e.nombre_especie ORDER BY anio, mes, especie");
        return namedJdbc.query(sql.toString(), params, (rs, rowNum) -> new AdopcionMensual(
                rs.getInt("anio"), rs.getInt("mes"), rs.getString("especie"), rs.getLong("total_adopciones")));
    }

    public List<TiempoPromedioAdopcion> getTiempoPromedioAdopcion() {
        String sql = """
                SELECT e.nombre_especie AS especie, COUNT(s.id_solicitud) AS total_adopciones,
                       ROUND(AVG(s.fecha_respuesta - a.fecha_ingreso), 1) AS promedio_dias
                FROM especie e
                JOIN animal a ON a.id_especie = e.id_especie
                JOIN solicitud_adopcion s ON s.id_animal = a.id_animal AND s.estado = 'Aprobada'
                GROUP BY e.id_especie, e.nombre_especie ORDER BY e.nombre_especie
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new TiempoPromedioAdopcion(
                rs.getString("especie"), rs.getLong("total_adopciones"), rs.getBigDecimal("promedio_dias")));
    }

    /** R3: subconsulta NOT IN para identificar vacunas aún no utilizadas. */
    public List<VacunaSinAplicar> getVacunasSinAplicar() {
        String sql = """
                SELECT v.id_vacuna, v.nombre, v.enfermedad_previene, e.nombre_especie AS especie
                FROM vacuna v JOIN especie e ON e.id_especie = v.id_especie
                WHERE v.id_vacuna NOT IN (
                    SELECT va.id_vacuna FROM vacuna_aplicada va WHERE va.id_vacuna IS NOT NULL
                ) ORDER BY e.nombre_especie, v.nombre
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new VacunaSinAplicar(
                rs.getInt("id_vacuna"), rs.getString("nombre"),
                rs.getString("enfermedad_previene"), rs.getString("especie")));
    }

    public List<TratamientoActivo> getTratamientosActivos() {
        String sql = """
                SELECT a.id_animal, a.nombre AS animal, t.diagnostico, t.medicamento,
                       vt.nombres || ' ' || vt.apellidos AS veterinario, t.fecha_inicio
                FROM tratamiento t
                JOIN animal a ON a.id_animal = t.id_animal
                JOIN veterinario vt ON vt.id_veterinario = t.id_veterinario
                WHERE t.fecha_fin IS NULL ORDER BY t.fecha_inicio, a.nombre
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new TratamientoActivo(
                rs.getInt("id_animal"), rs.getString("animal"), rs.getString("diagnostico"),
                rs.getString("medicamento"), rs.getString("veterinario"),
                rs.getObject("fecha_inicio", LocalDate.class)));
    }
}
