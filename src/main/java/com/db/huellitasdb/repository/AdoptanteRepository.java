package com.db.huellitasdb.repository;

import com.db.huellitasdb.model.Adoptante;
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
 * CRUD de adoptante y consultas relacionadas con solicitudes.
 * El RowMapper centraliza la conversión de columnas SQL a atributos Java.
 * save recupera con KeyHolder el id generado por la secuencia SERIAL.
 */
@Repository
public class AdoptanteRepository {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbc;

    public AdoptanteRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbc = namedJdbc;
    }

    private final RowMapper<Adoptante> mapper = (rs, rowNum) -> new Adoptante(
            rs.getInt("id_adoptante"), rs.getString("documento"), rs.getString("nombres"),
            rs.getString("apellidos"), rs.getObject("fecha_nacimiento", LocalDate.class),
            rs.getString("telefono"), rs.getString("correo"), rs.getString("direccion"),
            rs.getString("ciudad"), rs.getString("tipo_vivienda"));

    // ── Lecturas: se usa query() para evitar excepciones cuando no hay resultados ──
    public List<Adoptante> findAll() {
        return jdbcTemplate.query("SELECT * FROM adoptante ORDER BY id_adoptante", mapper);
    }

    public Adoptante findById(int id) {
        List<Adoptante> resultado = jdbcTemplate.query(
                "SELECT * FROM adoptante WHERE id_adoptante = ?", mapper, id);
        return resultado.isEmpty() ? null : resultado.getFirst();
    }

    // ── Escrituras: params() evita repetir el mapeo en INSERT y UPDATE ──
    public int save(Adoptante a) {
        String sql = """
                INSERT INTO adoptante (documento, nombres, apellidos, fecha_nacimiento, telefono,
                                       correo, direccion, ciudad, tipo_vivienda)
                VALUES (:documento, :nombres, :apellidos, :fechaNacimiento, :telefono,
                        :correo, :direccion, :ciudad, :tipoVivienda)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        namedJdbc.update(sql, params(a), keyHolder, new String[]{"id_adoptante"});
        return keyHolder.getKey().intValue();
    }

    public int update(int id, Adoptante a) {
        String sql = """
                UPDATE adoptante SET documento = :documento, nombres = :nombres, apellidos = :apellidos,
                    fecha_nacimiento = :fechaNacimiento, telefono = :telefono, correo = :correo,
                    direccion = :direccion, ciudad = :ciudad, tipo_vivienda = :tipoVivienda
                WHERE id_adoptante = :id
                """;
        return namedJdbc.update(sql, params(a).addValue("id", id));
    }

    public int delete(int id) {
        return namedJdbc.update("DELETE FROM adoptante WHERE id_adoptante = :id",
                new MapSqlParameterSource("id", id));
    }

    /** R3: subconsultas IN para obtener adoptantes que solicitaron una especie. */
    public List<Adoptante> findByEspecieSolicitada(String especie) {
        String sql = """
                SELECT * FROM adoptante WHERE id_adoptante IN (
                    SELECT s.id_adoptante FROM solicitud_adopcion s WHERE s.id_animal IN (
                        SELECT a.id_animal FROM animal a JOIN especie e ON e.id_especie = a.id_especie
                        WHERE e.nombre_especie ILIKE :especie
                    )
                ) ORDER BY apellidos, nombres
                """;
        return namedJdbc.query(sql, new MapSqlParameterSource("especie", especie), mapper);
    }

    private MapSqlParameterSource params(Adoptante a) {
        return new MapSqlParameterSource()
                .addValue("documento", a.getDocumento()).addValue("nombres", a.getNombres())
                .addValue("apellidos", a.getApellidos()).addValue("fechaNacimiento", a.getFechaNacimiento())
                .addValue("telefono", a.getTelefono()).addValue("correo", a.getCorreo())
                .addValue("direccion", a.getDireccion()).addValue("ciudad", a.getCiudad())
                .addValue("tipoVivienda", a.getTipoVivienda());
    }
}
