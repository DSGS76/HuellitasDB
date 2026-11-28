package com.db.huellitasdb.repository;

import com.db.huellitasdb.model.Especie;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class EspecieRepository {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbc;

    public EspecieRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbc = namedJdbc;
    }

    private final RowMapper<Especie> mapper = (rs, rowNum) -> new Especie(
            rs.getInt("id_especie"), rs.getString("nombre_especie"));

    public List<Especie> findAll() {
        return jdbcTemplate.query("SELECT * FROM especie ORDER BY id_especie", mapper);
    }

    public Especie findById(int id) {
        List<Especie> resultado = jdbcTemplate.query(
                "SELECT * FROM especie WHERE id_especie = ?", mapper, id);
        return resultado.isEmpty() ? null : resultado.getFirst();
    }

    public int save(Especie especie) {
        String sql = "INSERT INTO especie (nombre_especie) VALUES (:nombre)";
        MapSqlParameterSource params = new MapSqlParameterSource("nombre", especie.getNombreEspecie());
        KeyHolder keyHolder = new GeneratedKeyHolder();
        namedJdbc.update(sql, params, keyHolder, new String[]{"id_especie"});
        return keyHolder.getKey().intValue();
    }

    public int update(int id, Especie especie) {
        String sql = "UPDATE especie SET nombre_especie = :nombre WHERE id_especie = :id";
        return namedJdbc.update(sql, new MapSqlParameterSource()
                .addValue("nombre", especie.getNombreEspecie()).addValue("id", id));
    }

    public int delete(int id) {
        return namedJdbc.update("DELETE FROM especie WHERE id_especie = :id",
                new MapSqlParameterSource("id", id));
    }
}
