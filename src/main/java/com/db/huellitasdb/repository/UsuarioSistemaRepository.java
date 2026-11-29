package com.db.huellitasdb.repository;

import com.db.huellitasdb.model.UsuarioSistema;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a las cuentas de la aplicación (tabla usuario_sistema) con JdbcTemplate.
 * El correo se compara sin distinguir mayúsculas para que "Laura@..." y
 * "laura@..." correspondan a la misma cuenta al iniciar sesión.
 */
@Repository
public class UsuarioSistemaRepository {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbc;

    public UsuarioSistemaRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbc = namedJdbc;
    }

    private final RowMapper<UsuarioSistema> mapper = (rs, rowNum) -> new UsuarioSistema(
            rs.getInt("id_usuario"), rs.getString("correo"), rs.getString("password_hash"),
            rs.getString("rol"), rs.getBoolean("activo"),
            rs.getObject("id_adoptante", Integer.class), rs.getObject("id_veterinario", Integer.class));

    public UsuarioSistema findByCorreo(String correo) {
        List<UsuarioSistema> resultado = jdbcTemplate.query(
                "SELECT * FROM usuario_sistema WHERE lower(correo) = lower(?)", mapper, correo);
        return resultado.isEmpty() ? null : resultado.getFirst();
    }

    public boolean existsByCorreo(String correo) {
        Integer total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM usuario_sistema WHERE lower(correo) = lower(?)", Integer.class, correo);
        return total != null && total > 0;
    }

    /** Inserta la cuenta y devuelve el id generado por la secuencia SERIAL. */
    public int save(UsuarioSistema u) {
        String sql = """
                INSERT INTO usuario_sistema (correo, password_hash, rol, id_adoptante, id_veterinario)
                VALUES (:correo, :passwordHash, :rol, :idAdoptante, :idVeterinario)
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("correo", u.getCorreo()).addValue("passwordHash", u.getPasswordHash())
                .addValue("rol", u.getRol()).addValue("idAdoptante", u.getIdAdoptante())
                .addValue("idVeterinario", u.getIdVeterinario());
        KeyHolder keyHolder = new GeneratedKeyHolder();
        namedJdbc.update(sql, params, keyHolder, new String[]{"id_usuario"});
        return keyHolder.getKey().intValue();
    }
}
