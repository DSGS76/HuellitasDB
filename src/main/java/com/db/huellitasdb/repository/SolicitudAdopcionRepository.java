package com.db.huellitasdb.repository;

import com.db.huellitasdb.model.SolicitudAdopcion;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Acceso JDBC a solicitud_adopcion.
 * Los métodos ForUpdate bloquean la fila durante una transacción para impedir
 * que dos usuarios cambien simultáneamente la misma solicitud. Los cambios de
 * estado siempre registran fecha_respuesta mediante CURRENT_DATE de PostgreSQL.
 */
@Repository
public class SolicitudAdopcionRepository {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbc;

    public SolicitudAdopcionRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbc = namedJdbc;
    }

    private final RowMapper<SolicitudAdopcion> mapper = (rs, rowNum) -> new SolicitudAdopcion(
            rs.getInt("id_solicitud"), rs.getInt("id_adoptante"), rs.getInt("id_animal"),
            rs.getObject("fecha_solicitud", LocalDate.class), rs.getString("motivo"), rs.getString("estado"),
            rs.getObject("fecha_respuesta", LocalDate.class), rs.getString("observacion"));

    // ── Lecturas: FOR UPDATE exige una transacción activa en el servicio ──
    public List<SolicitudAdopcion> findAll() {
        return jdbcTemplate.query("SELECT * FROM solicitud_adopcion ORDER BY id_solicitud", mapper);
    }

    public SolicitudAdopcion findById(int id) {
        List<SolicitudAdopcion> resultado = jdbcTemplate.query(
                "SELECT * FROM solicitud_adopcion WHERE id_solicitud = ?", mapper, id);
        return resultado.isEmpty() ? null : resultado.getFirst();
    }

    public SolicitudAdopcion findByIdForUpdate(int id) {
        List<SolicitudAdopcion> resultado = jdbcTemplate.query(
                "SELECT * FROM solicitud_adopcion WHERE id_solicitud = ? FOR UPDATE", mapper, id);
        return resultado.isEmpty() ? null : resultado.getFirst();
    }

    public List<SolicitudAdopcion> findByAdoptante(int idAdoptante) {
        return jdbcTemplate.query("SELECT * FROM solicitud_adopcion WHERE id_adoptante = ? ORDER BY fecha_solicitud DESC",
                mapper, idAdoptante);
    }

    public boolean existsPendiente(int idAdoptante, int idAnimal) {
        Integer total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM solicitud_adopcion
                WHERE id_adoptante = ? AND id_animal = ? AND estado = 'Pendiente'
                """, Integer.class, idAdoptante, idAnimal);
        return total != null && total > 0;
    }

    public int countOtrasPendientes(int idAnimal, int idSolicitud) {
        Integer total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM solicitud_adopcion
                WHERE id_animal = ? AND id_solicitud <> ? AND estado = 'Pendiente'
                """, Integer.class, idAnimal, idSolicitud);
        return total == null ? 0 : total;
    }

    // ── Escrituras: el estado inicial lo asigna AdopcionService, no el cliente ──
    public int save(SolicitudAdopcion s) {
        String sql = """
                INSERT INTO solicitud_adopcion (id_adoptante, id_animal, fecha_solicitud, motivo, estado,
                                                fecha_respuesta, observacion)
                VALUES (:idAdoptante, :idAnimal, :fechaSolicitud, :motivo, :estado, :fechaRespuesta, :observacion)
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("idAdoptante", s.getIdAdoptante()).addValue("idAnimal", s.getIdAnimal())
                .addValue("fechaSolicitud", s.getFechaSolicitud()).addValue("motivo", s.getMotivo())
                .addValue("estado", s.getEstado()).addValue("fechaRespuesta", s.getFechaRespuesta())
                .addValue("observacion", s.getObservacion());
        KeyHolder keyHolder = new GeneratedKeyHolder();
        namedJdbc.update(sql, params, keyHolder, new String[]{"id_solicitud"});
        return keyHolder.getKey().intValue();
    }

    public int updateMotivo(int id, String motivo) {
        return namedJdbc.update("UPDATE solicitud_adopcion SET motivo = :motivo WHERE id_solicitud = :id",
                new MapSqlParameterSource("motivo", motivo).addValue("id", id));
    }

    public int responder(int id, String estado, String observacion) {
        String sql = """
                UPDATE solicitud_adopcion SET estado = :estado, fecha_respuesta = CURRENT_DATE,
                    observacion = :observacion WHERE id_solicitud = :id
                """;
        return namedJdbc.update(sql, new MapSqlParameterSource("estado", estado)
                .addValue("observacion", observacion).addValue("id", id));
    }

    /** Al aprobar una solicitud, cierra automáticamente otras pendientes del mismo animal. */
    public int rechazarPendientesDelAnimal(int idAnimal, int idSolicitudAprobada, String observacion) {
        String sql = """
                UPDATE solicitud_adopcion SET estado = 'Rechazada', fecha_respuesta = CURRENT_DATE,
                    observacion = :observacion
                WHERE id_animal = :idAnimal AND id_solicitud <> :idSolicitud AND estado = 'Pendiente'
                """;
        return namedJdbc.update(sql, new MapSqlParameterSource("observacion", observacion)
                .addValue("idAnimal", idAnimal).addValue("idSolicitud", idSolicitudAprobada));
    }

    public int delete(int id) {
        return namedJdbc.update("DELETE FROM solicitud_adopcion WHERE id_solicitud = :id",
                new MapSqlParameterSource("id", id));
    }
}
