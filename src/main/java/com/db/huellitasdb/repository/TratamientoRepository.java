package com.db.huellitasdb.repository;

import com.db.huellitasdb.model.Tratamiento;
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
 * CRUD de tratamientos y operaciones para consultar o cerrar tratamientos activos.
 * countActivosByAnimal permite decidir si el estado de salud debe pasar a
 * En recuperación cuando se finaliza el último tratamiento abierto.
 */
@Repository
public class TratamientoRepository {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbc;

    public TratamientoRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbc = namedJdbc;
    }

    private final RowMapper<Tratamiento> mapper = (rs, rowNum) -> new Tratamiento(
            rs.getInt("id_tratamiento"), rs.getInt("id_animal"), rs.getInt("id_veterinario"),
            rs.getString("diagnostico"), rs.getString("medicamento"),
            rs.getObject("fecha_inicio", LocalDate.class), rs.getObject("fecha_fin", LocalDate.class));

    // ── Lecturas del historial clínico ──
    public List<Tratamiento> findAll() {
        return jdbcTemplate.query("SELECT * FROM tratamiento ORDER BY id_tratamiento", mapper);
    }

    public Tratamiento findById(int id) {
        List<Tratamiento> resultado = jdbcTemplate.query(
                "SELECT * FROM tratamiento WHERE id_tratamiento = ?", mapper, id);
        return resultado.isEmpty() ? null : resultado.getFirst();
    }

    public List<Tratamiento> findByAnimal(int idAnimal) {
        return jdbcTemplate.query("SELECT * FROM tratamiento WHERE id_animal = ? ORDER BY fecha_inicio DESC",
                mapper, idAnimal);
    }

    // ── Escrituras y cierre de tratamientos ──
    public int save(Tratamiento t) {
        String sql = """
                INSERT INTO tratamiento (id_animal, id_veterinario, diagnostico, medicamento, fecha_inicio, fecha_fin)
                VALUES (:idAnimal, :idVeterinario, :diagnostico, :medicamento, :fechaInicio, :fechaFin)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        namedJdbc.update(sql, params(t), keyHolder, new String[]{"id_tratamiento"});
        return keyHolder.getKey().intValue();
    }

    public int update(int id, Tratamiento t) {
        String sql = """
                UPDATE tratamiento SET id_animal = :idAnimal, id_veterinario = :idVeterinario,
                    diagnostico = :diagnostico, medicamento = :medicamento,
                    fecha_inicio = :fechaInicio, fecha_fin = :fechaFin
                WHERE id_tratamiento = :id
                """;
        return namedJdbc.update(sql, params(t).addValue("id", id));
    }

    public int finalizar(int id, LocalDate fechaFin) {
        return namedJdbc.update("UPDATE tratamiento SET fecha_fin = :fechaFin WHERE id_tratamiento = :id",
                new MapSqlParameterSource("fechaFin", fechaFin).addValue("id", id));
    }

    public int countActivosByAnimal(int idAnimal) {
        Integer total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tratamiento WHERE id_animal = ? AND fecha_fin IS NULL",
                Integer.class, idAnimal);
        return total == null ? 0 : total;
    }

    public int delete(int id) {
        return namedJdbc.update("DELETE FROM tratamiento WHERE id_tratamiento = :id",
                new MapSqlParameterSource("id", id));
    }

    private MapSqlParameterSource params(Tratamiento t) {
        return new MapSqlParameterSource().addValue("idAnimal", t.getIdAnimal())
                .addValue("idVeterinario", t.getIdVeterinario()).addValue("diagnostico", t.getDiagnostico())
                .addValue("medicamento", t.getMedicamento()).addValue("fechaInicio", t.getFechaInicio())
                .addValue("fechaFin", t.getFechaFin());
    }
}
