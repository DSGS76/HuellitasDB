# HuellitasDB

Sistema de información para un refugio de animales: registra los animales rescatados, su historial clínico (vacunas y tratamientos) y el proceso de adopción completo, desde la solicitud hasta la aprobación. Lo usan cuatro tipos de personas: **visitantes** que consultan el catálogo, **adoptantes** que solicitan una adopción, **veterinarios** que registran la atención clínica y la **coordinación del refugio**, que administra los datos y responde las solicitudes.

API REST con **Spring Boot + JdbcTemplate + PostgreSQL**, seguridad con **Spring Security + JWT** e interfaz web en **HTML, CSS y TypeScript**.

Proyecto final de Bases de Datos, Universidad Distrital Francisco José de Caldas, grupo 83.

## Integrantes

| Nombre | Código |
|---|---|
| Duván Santiago Gil Salinas | 20232020009 |
| Juan Sebastián Rodríguez Serrano | 20232020038 |

## Requisitos previos

| Herramienta | Versión | Uso |
|---|---|---|
| JDK | 21 o superior | Compilar y ejecutar la API |
| PostgreSQL | 14 o superior (probado en 17) | Base de datos |
| pgAdmin 4 | Opcional | Ejecutar el script y revisar los datos |
| Git | Cualquiera | Clonar el repositorio |

No hace falta instalar Maven ni Node.js: el proyecto trae Maven Wrapper (`mvnw`) y descarga Node dentro del proyecto para compilar la interfaz. La primera compilación necesita conexión a internet.

## Instalación

**1. Clonar el repositorio**

```bash
git clone https://github.com/DSGS76/HuellitasDB.git
cd HuellitasDB
```

**2. Crear la base de datos y ejecutar el script de `/sql/`**

Crear una base de datos vacía llamada `huellitasdb` y ejecutar `sql/huellitasdb.sql` conectado como `postgres` (crea usuarios de PostgreSQL, así que necesita un superusuario). Con pgAdmin: seleccionar `huellitasdb` → *Query Tool* → abrir el archivo → F5. Desde la consola:

```powershell
psql -U postgres -h localhost -c "CREATE DATABASE huellitasdb"
psql -U postgres -h localhost -d huellitasdb -f sql/huellitasdb.sql
```

El script es re-ejecutable: borra y vuelve a crear las tablas, los datos de prueba, las vistas, los usuarios y los permisos. Ejecutarlo de nuevo deja los datos originales.

**3. Configurar la conexión**

Copiar `.env.example` como `.env` en la raíz del proyecto (`.env` está en `.gitignore` y nunca se sube) y completar:

```properties
DB_URL=jdbc:postgresql://localhost:5432/huellitasdb
DB_USERNAME=huellitas_app
DB_PASSWORD=cambiar_esta_clave
JWT_KEY=<clave Base64 de al menos 32 bytes>
```

`application.properties` lee estos valores; no contiene credenciales. Para generar `JWT_KEY` en PowerShell:

```powershell
[Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))
```

**4. Ejecutar la aplicación**

```bash
./mvnw spring-boot:run        # en Windows: .\mvnw spring-boot:run
```

- Interfaz web: <http://localhost:8080/huellitasdb/>
- API: `http://localhost:8080/huellitasdb/api/...`

### Cuentas de prueba

Todas usan la contraseña `Huellitas2026*`.

| Correo | Rol |
|---|---|
| `coordinador@huellitas.co` | Coordinación (administración y solicitudes) |
| `mf.ruiz@huellitas.co` | Veterinaria |
| `j.salazar@huellitas.co` | Veterinario |
| `laura.martinez@gmail.com` | Adoptante |
| `andres.perez@gmail.com` | Adoptante |
| `reportes@huellitas.co` | Solo lectura de reportes |
| `p.gomez@huellitas.co` | Veterinaria **pendiente de aprobación** (no puede ingresar hasta que el coordinador la apruebe) |

## Estructura del repositorio

```
sql/huellitasdb.sql          Tablas, restricciones, datos de prueba, vistas, consultas P1–P10 y DCL
src/main/java/.../huellitasdb
  controller/                Endpoints REST (rutas centralizadas en utils/Constants.java)
  service/                   Casos de uso con @Transactional (adopción, clínica, cuentas, autenticación)
  repository/                Consultas SQL con JdbcTemplate
  config/SecurityConfig.java Reglas de acceso por rol
  utils/filters/             Generación y validación del token JWT
  exception/                 Errores en formato JSON y mensajes por restricción de la BD
src/main/frontend/src/       Interfaz web en TypeScript (se compila a src/main/resources/static/js)
src/main/resources/static/   index.html, estilos y JavaScript compilado
docs/DEMO_SUSTENTACION.md    Guía de la demostración del rollback
```

## Diagrama entidad-relación

```mermaid
erDiagram
    especie ||--o{ animal : "clasifica"
    especie ||--o{ vacuna : "se aplica a"
    animal ||--o{ vacuna_aplicada : "recibe"
    vacuna ||--o{ vacuna_aplicada : "se aplica como"
    veterinario ||--o{ vacuna_aplicada : "aplica"
    animal ||--o{ tratamiento : "recibe"
    veterinario ||--o{ tratamiento : "atiende"
    adoptante ||--o{ solicitud_adopcion : "presenta"
    animal ||--o{ solicitud_adopcion : "es solicitado en"
    adoptante |o--o| usuario_sistema : "tiene cuenta"
    veterinario |o--o| usuario_sistema : "tiene cuenta"

    especie {
        SERIAL id_especie PK
        VARCHAR(50) nombre_especie UK
    }
    animal {
        SERIAL id_animal PK
        VARCHAR(50) nombre
        INT id_especie FK
        VARCHAR(50) raza
        VARCHAR(12) sexo
        DATE fecha_nacimiento_aprox
        DATE fecha_ingreso
        VARCHAR(20) estado_salud
        VARCHAR(20) estado_adopcion
        TEXT descripcion
        VARCHAR(255) url_foto
    }
    adoptante {
        SERIAL id_adoptante PK
        VARCHAR(20) documento UK
        VARCHAR(60) nombres
        VARCHAR(60) apellidos
        DATE fecha_nacimiento
        VARCHAR(15) telefono
        VARCHAR(100) correo UK
        VARCHAR(120) direccion
        VARCHAR(50) ciudad
        VARCHAR(20) tipo_vivienda
    }
    veterinario {
        SERIAL id_veterinario PK
        VARCHAR(20) documento UK
        VARCHAR(60) nombres
        VARCHAR(60) apellidos
        VARCHAR(20) tarjeta_profesional UK
        VARCHAR(15) telefono
        VARCHAR(100) correo UK
    }
    vacuna {
        SERIAL id_vacuna PK
        VARCHAR(80) nombre
        VARCHAR(100) enfermedad_previene
        INT id_especie FK
    }
    vacuna_aplicada {
        SERIAL id_aplicacion PK
        INT id_animal FK
        INT id_vacuna FK
        INT id_veterinario FK
        DATE fecha_aplicacion
        INT numero_dosis
        DATE fecha_proxima_dosis
    }
    tratamiento {
        SERIAL id_tratamiento PK
        INT id_animal FK
        INT id_veterinario FK
        VARCHAR(150) diagnostico
        VARCHAR(100) medicamento
        DATE fecha_inicio
        DATE fecha_fin
    }
    solicitud_adopcion {
        SERIAL id_solicitud PK
        INT id_adoptante FK
        INT id_animal FK
        DATE fecha_solicitud
        TEXT motivo
        VARCHAR(12) estado
        DATE fecha_respuesta
        TEXT observacion
    }
    usuario_sistema {
        SERIAL id_usuario PK
        VARCHAR(100) correo UK
        VARCHAR(255) password_hash
        VARCHAR(25) rol
        BOOLEAN activo
        BOOLEAN aprobada
        INT id_adoptante FK, UK
        INT id_veterinario FK, UK
    }
```

También disponible como imagen: [`docs/diagrama-er.png`](docs/diagrama-er.png).

**Llaves foráneas:** todas usan `ON UPDATE CASCADE`. Las del historial (animal, vacuna, veterinario, especie, adoptante en `vacuna_aplicada`, `tratamiento`, `solicitud_adopcion`, `animal` y `vacuna`) usan `ON DELETE RESTRICT`: no se puede borrar un registro que tenga historial (RN-19). Las de `usuario_sistema` usan `ON DELETE CASCADE`: la cuenta de acceso no tiene sentido sin su persona y se borra con ella.

## Roles y seguridad

| Rol | Puede |
|---|---|
| Visitante (sin sesión) | Ver el catálogo y la ficha de cada animal, registrarse como adoptante, solicitar cuenta de veterinario |
| `ROLE_ADOPTANTE` | Solicitar adopciones; consultar, editar y cancelar **sus propias** solicitudes; editar su perfil |
| `ROLE_VETERINARIO` | Registrar vacunas y tratamientos (a su nombre), finalizar tratamientos, cambiar el estado de salud, ver reportes clínicos |
| `ROLE_COORDINADOR` | CRUD del refugio, responder solicitudes, aprobar veterinarios, desactivar accesos, ver todos los reportes |
| `ROLE_REPORTES` | Solo lectura del panel de reportes |

La seguridad tiene dos capas. En la **aplicación**, Spring Security valida el token JWT y el rol de cada petición; la identidad del adoptante o veterinario se toma del token, no del JSON. En la **base de datos**, la API se conecta siempre con `huellitas_app`, que solo tiene los permisos que necesita; el script crea además `huellitas_veterinario` y `huellitas_reportes` (este último solo lee vistas) para demostrar el principio de mínimo privilegio. Las contraseñas se guardan con BCrypt (RNF-04).

## Endpoints

Ruta base: `http://localhost:8080/huellitasdb`. Las peticiones protegidas llevan el encabezado `Authorization: Bearer <token>`. Los errores se devuelven en JSON con `estado`, `error`, `mensaje` y `ruta`.

### Autenticación y cuentas

| Método | URL | Descripción | Acceso |
|---|---|---|---|
| POST | `/api/auth/login` | Inicia sesión y devuelve el token JWT | Público |
| POST | `/api/auth/registro` | Registra un adoptante y su cuenta (devuelve el token) | Público |
| POST | `/api/auth/registro-veterinario` | Solicita una cuenta de veterinario (queda pendiente de aprobación) | Público |
| GET | `/api/auth/yo` | Datos de la sesión actual | Con sesión |
| GET | `/api/cuentas/veterinarios-pendientes` | Veterinarios que esperan aprobación | Coordinador |
| PATCH | `/api/cuentas/{id}/aprobar` | Aprueba y activa una cuenta de veterinario | Coordinador |
| DELETE | `/api/cuentas/{id}` | Rechaza un registro de veterinario | Coordinador |
| GET | `/api/cuentas/accesos` | Estado de acceso de adoptantes y veterinarios | Coordinador |
| PATCH | `/api/cuentas/{id}/acceso` | Desactiva o reactiva el acceso (`{"activo": false}`) | Coordinador |

### Animales

| Método | URL | Descripción | Acceso |
|---|---|---|---|
| GET | `/api/animales/disponibles` | Catálogo de disponibles; filtros `idEspecie`, `sexo`, `edadMin`, `edadMax` (vista `v_animales_disponibles`) | Público |
| GET | `/api/animales/{id}/ficha` | Ficha: datos, historial de vacunas (vista `v_historial_vacunacion`) y tratamientos | Público |
| GET | `/api/animales` | Retorna todos los animales | Coordinador, veterinario |
| GET | `/api/animales/{id}` | Retorna un animal por id | Coordinador, veterinario |
| POST | `/api/animales` | Registra un animal | Coordinador |
| PUT | `/api/animales/{id}` | Actualiza un animal | Coordinador |
| DELETE | `/api/animales/{id}` | Elimina un animal sin historial | Coordinador |
| PATCH | `/api/animales/{id}/estado-salud` | Cambia el estado de salud | Veterinario |

### Especies, veterinarios, vacunas y adoptantes

| Método | URL | Descripción | Acceso |
|---|---|---|---|
| GET | `/api/especies` · `/api/especies/{id}` | Lista o busca especies | Público |
| POST · PUT · DELETE | `/api/especies` · `/api/especies/{id}` | Crea, actualiza o elimina una especie | Coordinador |
| GET | `/api/veterinarios` · `/api/veterinarios/{id}` | Lista o busca veterinarios | Coordinador |
| POST · PUT · DELETE | `/api/veterinarios` · `/api/veterinarios/{id}` | Crea, actualiza o elimina un veterinario | Coordinador |
| GET | `/api/vacunas` · `/api/vacunas/{id}` | Catálogo de vacunas | Público |
| GET | `/api/vacunas/especie/{idEspecie}` | Vacunas de una especie | Público |
| POST · PUT | `/api/vacunas` · `/api/vacunas/{id}` | Crea o actualiza una vacuna | Coordinador, veterinario |
| DELETE | `/api/vacunas/{id}` | Elimina una vacuna nunca aplicada | Coordinador |
| GET | `/api/adoptantes` | Retorna todos los adoptantes | Coordinador |
| GET · PUT | `/api/adoptantes/{id}` | Consulta o actualiza un adoptante (el adoptante, solo el suyo) | Coordinador, adoptante |
| POST · DELETE | `/api/adoptantes` · `/api/adoptantes/{id}` | Crea o elimina un adoptante | Coordinador |
| GET | `/api/adoptantes/por-especie-solicitada?especie=Perro` | Adoptantes que solicitaron una especie (**subconsulta IN**) | Coordinador |

### Historial clínico

| Método | URL | Descripción | Acceso |
|---|---|---|---|
| GET | `/api/vacunas-aplicadas` · `/{id}` · `/animal/{idAnimal}` | Vacunas aplicadas | Veterinario, coordinador |
| POST · PUT | `/api/vacunas-aplicadas` · `/{id}` | Registra o corrige una vacuna aplicada (valida la especie, RN-16) | Veterinario |
| DELETE | `/api/vacunas-aplicadas/{id}` | Elimina una vacuna aplicada | Veterinario |
| GET | `/api/tratamientos` · `/{id}` · `/animal/{idAnimal}` | Tratamientos | Veterinario, coordinador |
| POST · PUT | `/api/tratamientos` · `/{id}` | Registra o actualiza un tratamiento | Veterinario |
| PATCH | `/api/tratamientos/{id}/finalizar` | Finaliza un tratamiento | Veterinario |
| DELETE | `/api/tratamientos/{id}` | Elimina un tratamiento | Veterinario |

### Solicitudes de adopción

| Método | URL | Descripción | Acceso |
|---|---|---|---|
| POST | `/api/solicitudes` | Solicita la adopción de un animal disponible | Adoptante |
| GET | `/api/solicitudes/adoptante/{idAdoptante}` | Solicitudes de un adoptante | Adoptante (las suyas), coordinador |
| GET | `/api/solicitudes/{id}` | Retorna una solicitud | Adoptante (la suya), coordinador |
| PUT | `/api/solicitudes/{id}` | Edita el motivo de una solicitud pendiente | Adoptante (la suya) |
| PATCH | `/api/solicitudes/{id}/cancelar` | Cancela una solicitud pendiente | Adoptante (la suya) |
| GET | `/api/solicitudes` | Retorna todas las solicitudes | Coordinador |
| PATCH | `/api/solicitudes/{id}/respuesta` | Aprueba o rechaza (`{"estado": "Aprobada", "observacion": "..."}`) | Coordinador |
| DELETE | `/api/solicitudes/{id}` | Elimina una solicitud | Coordinador |

### Reportes

| Método | URL | Descripción | Acceso |
|---|---|---|---|
| GET | `/api/reportes/especies` | Total, disponibles, adoptados y días promedio por especie (vista `v_reporte_especie`) | Coordinador, reportes |
| GET | `/api/reportes/adopciones-mensuales?anio=` | Adopciones aprobadas por mes y especie (RF-17) | Coordinador, reportes |
| GET | `/api/reportes/tiempo-promedio-adopcion` | Días promedio hasta la adopción por especie (RF-18) | Coordinador, reportes |
| GET | `/api/reportes/porcentaje-solicitudes-por-estado` | Porcentaje de solicitudes en cada estado (P5) | Coordinador, reportes |
| GET | `/api/reportes/adoptantes-multiples-solicitudes` | Adoptantes con más de una solicitud (P6) | Coordinador, reportes |
| GET | `/api/reportes/animales-mas-de-180-dias` | Animales con más de 180 días sin adoptar (P10) | Coordinador, reportes |
| GET | `/api/reportes/proximas-dosis?dias=15` | Dosis que vencen en los próximos días (RF-16) | Coordinador, veterinario, reportes |
| GET | `/api/reportes/tratamientos-activos` | Tratamientos sin finalizar (P9) | Coordinador, veterinario, reportes |
| GET | `/api/reportes/vacunas-por-veterinario` | Vacunas aplicadas por veterinario en el último semestre (P4) | Coordinador, veterinario, reportes |
| GET | `/api/reportes/animales-sin-vacunas` | Disponibles sin ninguna vacuna (**subconsulta NOT EXISTS**, P8) | Coordinador, veterinario, reportes |
| GET | `/api/reportes/vacunas-sin-aplicar` | Vacunas del catálogo nunca aplicadas (**subconsulta NOT IN**) | Coordinador, veterinario, reportes |

## Requerimientos funcionales (R5)

Cada funcionalidad se ejecuta en una sola transacción (`@Transactional`): si un paso falla, PostgreSQL revierte todo.

| # | Funcionalidad | Qué hace | Endpoint | Tablas |
|---|---|---|---|---|
| 1 | **Solicitar una adopción** (RF-07) | Verifica que el adoptante sea mayor de edad (RN-10), que el animal esté *Disponible* (RN-11) y que no tenga ya una solicitud pendiente por él; crea la solicitud *Pendiente* y deja el animal *En proceso*. El adoptante se toma del token. | `POST /api/solicitudes` | Lee `adoptante`, `animal` (bloqueo `FOR UPDATE`); escribe `solicitud_adopcion`, `animal` |
| 2 | **Aprobar o rechazar una solicitud** (RF-10) | Al aprobar: la solicitud pasa a *Aprobada*, el animal a *Adoptado* y las demás pendientes del animal se rechazan (RN-13, RN-14). Al rechazar: el animal vuelve a *Disponible* si no tiene otras pendientes. Un animal *Crítico* no puede quedar adoptado (`chk_animal_critico_no_adoptado`). | `PATCH /api/solicitudes/{id}/respuesta` | `solicitud_adopcion`, `animal` |
| 3 | **Cancelar una solicitud** (RF-09) | Solo el adoptante dueño y solo si está *Pendiente*; libera el animal si no quedan otras solicitudes pendientes. | `PATCH /api/solicitudes/{id}/cancelar` | `solicitud_adopcion`, `animal` |
| 4 | **Registrar una vacuna aplicada** (RF-13) | Verifica que el animal, la vacuna y el veterinario existan y que la vacuna sea de la especie del animal (RN-16); la firma con el veterinario del token. | `POST /api/vacunas-aplicadas` | Lee `animal`, `vacuna`, `veterinario`; escribe `vacuna_aplicada` |
| 5 | **Registrar y finalizar tratamientos** (RF-14, RF-15) | Un tratamiento abierto pasa el animal a *En tratamiento*; al finalizar el último tratamiento activo, el animal pasa a *En recuperación*. | `POST /api/tratamientos`, `PATCH /api/tratamientos/{id}/finalizar` | `tratamiento`, `animal` |
| 6 | **Registrarse como adoptante** (RF-06) | Crea el adoptante y su cuenta con contraseña BCrypt; si el adoptante incumple una regla (por ejemplo, menor de edad), no queda ni el adoptante ni la cuenta. Devuelve el token. | `POST /api/auth/registro` | `adoptante`, `usuario_sistema` |
| 7 | **Registro y aprobación de veterinarios** | El veterinario solicita su cuenta, que queda inactiva; el coordinador la aprueba o la rechaza. También puede desactivar el acceso de quien tenga historial en lugar de borrarlo. | `POST /api/auth/registro-veterinario`, `PATCH /api/cuentas/{id}/aprobar`, `PATCH /api/cuentas/{id}/acceso` | `veterinario`, `usuario_sistema` |

## Requisitos técnicos

| Requisito | Dónde se cumple |
|---|---|
| R1 · 8+ tablas con FK, CHECK, DEFAULT y UNIQUE | 9 tablas en `sql/huellitasdb.sql`, restricciones con nombre (`pk_`, `uq_`, `chk_`, `fk_`) |
| R2 · CRUD de 5+ entidades con 200, 201, 404 y 204 | Animales, especies, veterinarios, vacunas y adoptantes (además de solicitudes, tratamientos y vacunas aplicadas) |
| R3 · 2+ endpoints con subconsulta | `adoptantes/por-especie-solicitada` (IN), `reportes/vacunas-sin-aplicar` (NOT IN), `reportes/animales-sin-vacunas` (NOT EXISTS) |
| R4 · 2+ vistas con JOIN usadas por la API | `v_historial_vacunacion` (ficha del animal), `v_reporte_especie` (reportes); además `v_animales_disponibles` (catálogo) |
| R5 · 5+ funcionalidades del dominio | Tabla anterior |
| R6 · Interfaz que usa la API | Interfaz web en `http://localhost:8080/huellitasdb/`: catálogo, caso de uso de adopción y mensajes de error de la API |

## Demostración y pruebas

- **Rollback a mitad de camino:** [`docs/DEMO_SUSTENTACION.md`](docs/DEMO_SUSTENTACION.md) explica cómo aprobar la solicitud de un animal en estado *Crítico* para que la transacción falle después del primer UPDATE, y cómo comprobar en pgAdmin que no quedó nada a medias. La consola del servidor muestra cada sentencia SQL y el *rollback*.
- **Pruebas automáticas** (no necesitan PostgreSQL): reglas de adopción, módulo clínico y permisos por rol.

  ```bash
  ./mvnw test -Dtest="SeguridadRolesTest,AdopcionServiceTest,ClinicaServiceTest"
  ```
