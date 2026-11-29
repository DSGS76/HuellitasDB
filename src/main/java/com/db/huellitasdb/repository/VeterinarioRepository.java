package com.db.huellitasdb.repository;

import com.db.huellitasdb.model.Veterinario;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Persistencia de veterinarios mediante JDBC, sin JPA ni ORM.
 * update y delete devuelven el número de filas afectadas: cero indica que
 * el identificador no existe y permite al controlador responder 404.
 */
@Repository
public class VeterinarioRepository {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbc;

    public VeterinarioRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbc = namedJdbc;
    }

    private final RowMapper<Veterinario> mapper = (rs, rowNum) -> new Veterinario(
            rs.getInt("id_veterinario"), rs.getString("documento"), rs.getString("nombres"),
            rs.getString("apellidos"), rs.getString("tarjeta_profesional"),
            rs.getString("telefono"), rs.getString("correo"));

    // ── Lecturas ──
    public List<Veterinario> findAll() {
        return jdbcTemplate.query("SELECT * FROM veterinario ORDER BY id_veterinario", mapper);
    }

    public Veterinario findById(int id) {
        List<Veterinario> resultado = jdbcTemplate.query(
                "SELECT * FROM veterinario WHERE id_veterinario = ?", mapper, id);
        return resultado.isEmpty() ? null : resultado.getFirst();
    }

    // ── Escrituras con parámetros nombrados ──
    public int save(Veterinario v) {
        String sql = """
                INSERT INTO veterinario (documento, nombres, apellidos, tarjeta_profesional, telefono, correo)
                VALUES (:documento, :nombres, :apellidos, :tarjeta, :telefono, :correo)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        namedJdbc.update(sql, params(v), keyHolder, new String[]{"id_veterinario"});
        return keyHolder.getKey().intValue();
    }

    public int update(int id, Veterinario v) {
        String sql = """
                UPDATE veterinario SET documento = :documento, nombres = :nombres, apellidos = :apellidos,
                    tarjeta_profesional = :tarjeta, telefono = :telefono, correo = :correo
                WHERE id_veterinario = :id
                """;
        return namedJdbc.update(sql, params(v).addValue("id", id));
    }

    public int delete(int id) {
        return namedJdbc.update("DELETE FROM veterinario WHERE id_veterinario = :id",
                new MapSqlParameterSource("id", id));
    }

    private MapSqlParameterSource params(Veterinario v) {
        return new MapSqlParameterSource().addValue("documento", v.getDocumento())
                .addValue("nombres", v.getNombres()).addValue("apellidos", v.getApellidos())
                .addValue("tarjeta", v.getTarjetaProfesional()).addValue("telefono", v.getTelefono())
                .addValue("correo", v.getCorreo());
    }
}
