package com.db.huellitasdb.repository;

import com.db.huellitasdb.model.VacunaAplicada;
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
 * Persistencia del historial de vacunación.
 * Este repositorio solo ejecuta SQL; la validación RN-16 que cruza animal,
 * vacuna y especie se realiza en ClinicaService antes de guardar.
 */
@Repository
public class VacunaAplicadaRepository {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbc;

    public VacunaAplicadaRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbc = namedJdbc;
    }

    private final RowMapper<VacunaAplicada> mapper = (rs, rowNum) -> new VacunaAplicada(
            rs.getInt("id_aplicacion"), rs.getInt("id_animal"), rs.getInt("id_vacuna"),
            rs.getInt("id_veterinario"), rs.getObject("fecha_aplicacion", LocalDate.class),
            rs.getInt("numero_dosis"), rs.getObject("fecha_proxima_dosis", LocalDate.class));

    // ── Lecturas del historial completo o de un solo animal ──
    public List<VacunaAplicada> findAll() {
        return jdbcTemplate.query("SELECT * FROM vacuna_aplicada ORDER BY id_aplicacion", mapper);
    }

    public VacunaAplicada findById(int id) {
        List<VacunaAplicada> resultado = jdbcTemplate.query(
                "SELECT * FROM vacuna_aplicada WHERE id_aplicacion = ?", mapper, id);
        return resultado.isEmpty() ? null : resultado.getFirst();
    }

    public List<VacunaAplicada> findByAnimal(int idAnimal) {
        return jdbcTemplate.query("SELECT * FROM vacuna_aplicada WHERE id_animal = ? ORDER BY fecha_aplicacion DESC",
                mapper, idAnimal);
    }

    // ── Escrituras; las restricciones UNIQUE y CHECK siguen activas en la BD ──
    public int save(VacunaAplicada va) {
        String sql = """
                INSERT INTO vacuna_aplicada (id_animal, id_vacuna, id_veterinario, fecha_aplicacion,
                                             numero_dosis, fecha_proxima_dosis)
                VALUES (:idAnimal, :idVacuna, :idVeterinario, :fechaAplicacion, :dosis, :fechaProxima)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        namedJdbc.update(sql, params(va), keyHolder, new String[]{"id_aplicacion"});
        return keyHolder.getKey().intValue();
    }

    public int update(int id, VacunaAplicada va) {
        String sql = """
                UPDATE vacuna_aplicada SET id_animal = :idAnimal, id_vacuna = :idVacuna,
                    id_veterinario = :idVeterinario, fecha_aplicacion = :fechaAplicacion,
                    numero_dosis = :dosis, fecha_proxima_dosis = :fechaProxima
                WHERE id_aplicacion = :id
                """;
        return namedJdbc.update(sql, params(va).addValue("id", id));
    }

    public int delete(int id) {
        return namedJdbc.update("DELETE FROM vacuna_aplicada WHERE id_aplicacion = :id",
                new MapSqlParameterSource("id", id));
    }

    private MapSqlParameterSource params(VacunaAplicada va) {
        return new MapSqlParameterSource().addValue("idAnimal", va.getIdAnimal())
                .addValue("idVacuna", va.getIdVacuna()).addValue("idVeterinario", va.getIdVeterinario())
                .addValue("fechaAplicacion", va.getFechaAplicacion()).addValue("dosis", va.getNumeroDosis())
                .addValue("fechaProxima", va.getFechaProximaDosis());
    }
}
