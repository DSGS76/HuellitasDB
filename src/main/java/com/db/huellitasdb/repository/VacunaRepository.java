package com.db.huellitasdb.repository;

import com.db.huellitasdb.model.Vacuna;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * CRUD del catálogo de vacunas y filtro por especie.
 * La base de datos protege la unicidad de nombre + especie y las llaves foráneas;
 * cualquier violación se transforma en una respuesta de error por el advice global.
 */
@Repository
public class VacunaRepository {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbc;

    public VacunaRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbc = namedJdbc;
    }

    private final RowMapper<Vacuna> mapper = (rs, rowNum) -> new Vacuna(
            rs.getInt("id_vacuna"), rs.getString("nombre"),
            rs.getString("enfermedad_previene"), rs.getInt("id_especie"));

    // ── Lecturas del catálogo completo, por id o por especie ──
    public List<Vacuna> findAll() {
        return jdbcTemplate.query("SELECT * FROM vacuna ORDER BY id_vacuna", mapper);
    }

    public Vacuna findById(int id) {
        List<Vacuna> resultado = jdbcTemplate.query("SELECT * FROM vacuna WHERE id_vacuna = ?", mapper, id);
        return resultado.isEmpty() ? null : resultado.getFirst();
    }

    public List<Vacuna> findByEspecie(int idEspecie) {
        return jdbcTemplate.query("SELECT * FROM vacuna WHERE id_especie = ? ORDER BY nombre", mapper, idEspecie);
    }

    // ── Escrituras con recuperación de la llave SERIAL ──
    public int save(Vacuna v) {
        String sql = "INSERT INTO vacuna (nombre, enfermedad_previene, id_especie) " +
                "VALUES (:nombre, :enfermedad, :idEspecie)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        namedJdbc.update(sql, params(v), keyHolder, new String[]{"id_vacuna"});
        return keyHolder.getKey().intValue();
    }

    public int update(int id, Vacuna v) {
        String sql = "UPDATE vacuna SET nombre = :nombre, enfermedad_previene = :enfermedad, " +
                "id_especie = :idEspecie WHERE id_vacuna = :id";
        return namedJdbc.update(sql, params(v).addValue("id", id));
    }

    public int delete(int id) {
        return namedJdbc.update("DELETE FROM vacuna WHERE id_vacuna = :id",
                new MapSqlParameterSource("id", id));
    }

    private MapSqlParameterSource params(Vacuna v) {
        return new MapSqlParameterSource().addValue("nombre", v.getNombre())
                .addValue("enfermedad", v.getEnfermedadPreviene()).addValue("idEspecie", v.getIdEspecie());
    }
}
