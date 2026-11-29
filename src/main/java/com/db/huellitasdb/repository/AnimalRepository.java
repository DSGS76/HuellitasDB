package com.db.huellitasdb.repository;

import com.db.huellitasdb.dto.AnimalCatalogo;
import com.db.huellitasdb.dto.HistorialVacunacion;
import com.db.huellitasdb.model.Animal;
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
 * Repositorio de animal y de sus consultas públicas.
 * Contiene el CRUD, bloqueos FOR UPDATE para adopciones, filtros dinámicos,
 * subconsultas y acceso a vistas. CATALOGO_SELECT se reutiliza para no repetir
 * el JOIN entre la vista de disponibles y especie.
 */
@Repository
public class AnimalRepository {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbc;

    public AnimalRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbc = namedJdbc;
    }

    private final RowMapper<Animal> mapper = (rs, rowNum) -> new Animal(
            rs.getInt("id_animal"), rs.getString("nombre"), rs.getInt("id_especie"),
            rs.getString("raza"), rs.getString("sexo"),
            rs.getObject("fecha_nacimiento_aprox", LocalDate.class),
            rs.getObject("fecha_ingreso", LocalDate.class), rs.getString("estado_salud"),
            rs.getString("estado_adopcion"), rs.getString("descripcion"), rs.getString("url_foto"));

    private final RowMapper<AnimalCatalogo> catalogoMapper = (rs, rowNum) -> new AnimalCatalogo(
            rs.getInt("id_animal"), rs.getString("nombre"), rs.getString("especie"),
            rs.getString("raza"), rs.getString("sexo"), rs.getBigDecimal("edad_anios"),
            rs.getObject("fecha_ingreso", LocalDate.class), rs.getString("estado_salud"),
            rs.getString("descripcion"), rs.getString("url_foto"));

    private static final String CATALOGO_SELECT = """
            SELECT v.id_animal, v.nombre, e.nombre_especie AS especie, v.raza, v.sexo,
                   ROUND((CURRENT_DATE - v.fecha_nacimiento_aprox) / 365.25, 1) AS edad_anios,
                   v.fecha_ingreso, v.estado_salud, v.descripcion, v.url_foto
            FROM v_animales_disponibles v
            JOIN especie e ON e.id_especie = v.id_especie
            """;

    // ── CRUD: lecturas y bloqueo pesimista usado durante una adopción ──
    public List<Animal> findAll() {
        return jdbcTemplate.query("SELECT * FROM animal ORDER BY id_animal", mapper);
    }

    public Animal findById(int id) {
        List<Animal> resultado = jdbcTemplate.query("SELECT * FROM animal WHERE id_animal = ?", mapper, id);
        return resultado.isEmpty() ? null : resultado.getFirst();
    }

    public Animal findByIdForUpdate(int id) {
        List<Animal> resultado = jdbcTemplate.query(
                "SELECT * FROM animal WHERE id_animal = ? FOR UPDATE", mapper, id);
        return resultado.isEmpty() ? null : resultado.getFirst();
    }

    // COALESCE conserva en la inserción los DEFAULT definidos por PostgreSQL.
    public int save(Animal a) {
        String sql = """
                INSERT INTO animal (nombre, id_especie, raza, sexo, fecha_nacimiento_aprox,
                                    fecha_ingreso, estado_salud, estado_adopcion, descripcion, url_foto)
                VALUES (:nombre, :idEspecie, :raza, :sexo, :fechaNacimiento,
                        COALESCE(:fechaIngreso, CURRENT_DATE), COALESCE(:estadoSalud, 'Sano'),
                        COALESCE(:estadoAdopcion, 'Disponible'), :descripcion, :urlFoto)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        namedJdbc.update(sql, params(a), keyHolder, new String[]{"id_animal"});
        return keyHolder.getKey().intValue();
    }

    public int update(int id, Animal a) {
        String sql = """
                UPDATE animal SET nombre = :nombre, id_especie = :idEspecie, raza = :raza,
                    sexo = :sexo, fecha_nacimiento_aprox = :fechaNacimiento,
                    fecha_ingreso = :fechaIngreso, estado_salud = :estadoSalud,
                    estado_adopcion = :estadoAdopcion, descripcion = :descripcion, url_foto = :urlFoto
                WHERE id_animal = :id
                """;
        return namedJdbc.update(sql, params(a).addValue("id", id));
    }

    public int delete(int id) {
        return namedJdbc.update("DELETE FROM animal WHERE id_animal = :id",
                new MapSqlParameterSource("id", id));
    }

    /**
     * Construye el WHERE solamente con los filtros recibidos.
     * Se concatenan fragmentos SQL controlados por el backend; los valores del
     * usuario se agregan como :parámetros para impedir inyección SQL.
     */
    public List<AnimalCatalogo> findDisponibles(Integer idEspecie, String sexo,
                                                 Integer edadMin, Integer edadMax) {
        StringBuilder sql = new StringBuilder(CATALOGO_SELECT).append(" WHERE 1=1");
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (idEspecie != null) {
            sql.append(" AND v.id_especie = :idEspecie");
            params.addValue("idEspecie", idEspecie);
        }
        if (sexo != null && !sexo.isBlank()) {
            sql.append(" AND v.sexo = :sexo");
            params.addValue("sexo", sexo);
        }
        if (edadMin != null) {
            sql.append(" AND (CURRENT_DATE - v.fecha_nacimiento_aprox) / 365.25 >= :edadMin");
            params.addValue("edadMin", edadMin);
        }
        if (edadMax != null) {
            sql.append(" AND (CURRENT_DATE - v.fecha_nacimiento_aprox) / 365.25 <= :edadMax");
            params.addValue("edadMax", edadMax);
        }
        sql.append(" ORDER BY v.nombre");
        return namedJdbc.query(sql.toString(), params, catalogoMapper);
    }

    /** R3: subconsulta NOT EXISTS para encontrar animales disponibles sin vacunas. */
    public List<AnimalCatalogo> findDisponiblesSinVacunas() {
        String sql = CATALOGO_SELECT + """
                 WHERE NOT EXISTS (
                     SELECT 1 FROM vacuna_aplicada va WHERE va.id_animal = v.id_animal
                 ) ORDER BY v.nombre
                """;
        return jdbcTemplate.query(sql, catalogoMapper);
    }

    /** R4: consulta la vista que encapsula el JOIN del historial clínico. */
    public List<HistorialVacunacion> findHistorialVacunacion(int idAnimal) {
        String sql = """
                SELECT vacuna, previene, dosis, fecha_aplicacion, fecha_proxima_dosis, veterinario
                FROM v_historial_vacunacion WHERE id_animal = :idAnimal
                ORDER BY fecha_aplicacion DESC, vacuna
                """;
        return namedJdbc.query(sql, new MapSqlParameterSource("idAnimal", idAnimal),
                (rs, rowNum) -> new HistorialVacunacion(
                        rs.getString("vacuna"), rs.getString("previene"), rs.getInt("dosis"),
                        rs.getObject("fecha_aplicacion", LocalDate.class),
                        rs.getObject("fecha_proxima_dosis", LocalDate.class), rs.getString("veterinario")));
    }

    public String findNombreEspecie(int idAnimal) {
        List<String> resultado = jdbcTemplate.queryForList("""
                SELECT e.nombre_especie FROM animal a JOIN especie e ON e.id_especie = a.id_especie
                WHERE a.id_animal = ?
                """, String.class, idAnimal);
        return resultado.isEmpty() ? null : resultado.getFirst();
    }

    public int updateEstadoSalud(int id, String estadoSalud) {
        return namedJdbc.update("UPDATE animal SET estado_salud = :estado WHERE id_animal = :id",
                new MapSqlParameterSource("estado", estadoSalud).addValue("id", id));
    }

    public int updateEstadoAdopcion(int id, String estadoAdopcion) {
        return namedJdbc.update("UPDATE animal SET estado_adopcion = :estado WHERE id_animal = :id",
                new MapSqlParameterSource("estado", estadoAdopcion).addValue("id", id));
    }

    private MapSqlParameterSource params(Animal a) {
        return new MapSqlParameterSource()
                .addValue("nombre", a.getNombre()).addValue("idEspecie", a.getIdEspecie())
                .addValue("raza", a.getRaza()).addValue("sexo", a.getSexo())
                .addValue("fechaNacimiento", a.getFechaNacimientoAprox())
                .addValue("fechaIngreso", a.getFechaIngreso()).addValue("estadoSalud", a.getEstadoSalud())
                .addValue("estadoAdopcion", a.getEstadoAdopcion())
                .addValue("descripcion", a.getDescripcion()).addValue("urlFoto", a.getUrlFoto());
    }
}
