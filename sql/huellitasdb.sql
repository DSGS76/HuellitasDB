-- =====================================================================
--  HuellitasDB - Script completo de creación, vistas, consultas y DCL
--  Refugio de animales y procesos de adopción
--  Proyecto Final Bases de Datos - Grupo 83
--  Duván Santiago Gil Salinas (20232020009)
--  Juan Sebastián Rodriguez Serrano (20232020038)
--  Motor: PostgreSQL
--
--  Ejecutable de principio a fin sobre una base de datos vacía sin
--  errores. Las pruebas de integridad y de denegación de permisos por
--  rol (que fallan intencionalmente) se mantienen en un script aparte.
-- =====================================================================

-- El archivo está en UTF-8. Sin esta línea, psql en Windows lo lee con la
-- codificación de la consola (WIN1252) y guarda mal las tildes ("HÃ¡mster"),
-- incluidos los valores de los CHECK como 'Crítico' o 'En recuperación'.
SET client_encoding = 'UTF8';

-- Permite ejecutar el script varias veces sin errores
DROP TABLE IF EXISTS usuario_sistema, solicitud_adopcion, tratamiento,
    vacuna_aplicada, vacuna, veterinario,
    adoptante, animal, especie CASCADE;

-- =====================================================================
-- 1. TABLAS PADRE (no tienen claves foráneas)
-- =====================================================================

CREATE TABLE especie (
                         id_especie      SERIAL       PRIMARY KEY,
                         nombre_especie  VARCHAR(50)  NOT NULL UNIQUE
);

CREATE TABLE adoptante (
                           id_adoptante      SERIAL        PRIMARY KEY,
                           documento         VARCHAR(20)   NOT NULL UNIQUE,              -- RN-02
                           nombres           VARCHAR(60)   NOT NULL,
                           apellidos         VARCHAR(60)   NOT NULL,
                           fecha_nacimiento  DATE          NOT NULL,
                           telefono          VARCHAR(15)   NOT NULL,
                           correo            VARCHAR(100)  NOT NULL UNIQUE,
                           direccion         VARCHAR(120)  NOT NULL,
                           ciudad            VARCHAR(50)   NOT NULL,
                           tipo_vivienda     VARCHAR(20)   NOT NULL
                               CHECK (tipo_vivienda IN ('Casa', 'Apartamento', 'Finca', 'Otro'))
);

CREATE TABLE veterinario (
                             id_veterinario       SERIAL        PRIMARY KEY,
                             documento            VARCHAR(20)   NOT NULL UNIQUE,
                             nombres              VARCHAR(60)   NOT NULL,
                             apellidos            VARCHAR(60)   NOT NULL,
                             tarjeta_profesional  VARCHAR(20)   NOT NULL UNIQUE,           -- RN-03
                             telefono             VARCHAR(15)   NOT NULL,
                             correo               VARCHAR(100)  NOT NULL UNIQUE
);

-- Credenciales de la aplicación web (Spring Security + JWT).
-- La contraseña se guarda cifrada con BCrypt, nunca en texto plano (RNF-04).
-- Un adoptante o un veterinario tienen como máximo una cuenta (UNIQUE), y el
-- CHECK de perfil obliga a que el rol coincida con la entidad vinculada.
-- activo = FALSE impide iniciar sesión (cuenta desactivada o aún sin aprobar);
-- aprobada = FALSE marca a un veterinario registrado desde la web que espera
-- la aprobación del coordinador.
-- Las FK hacia adoptante y veterinario usan ON DELETE CASCADE: la cuenta no
-- tiene sentido sin su persona y se borra con ella. El historial (solicitudes,
-- vacunas, tratamientos) sigue en RESTRICT, así que una persona con historial
-- no se puede borrar: en ese caso se desactiva su acceso.
CREATE TABLE usuario_sistema (
                             id_usuario      SERIAL        CONSTRAINT pk_usuario_sistema PRIMARY KEY,
                             correo          VARCHAR(100)  NOT NULL
                                 CONSTRAINT uq_usuario_sistema_correo UNIQUE
                                 CONSTRAINT chk_usuario_sistema_correo
                                     CHECK (correo ~* '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$'),
                             password_hash   VARCHAR(255)  NOT NULL
                                 CONSTRAINT chk_usuario_sistema_password_no_vacio
                                     CHECK (btrim(password_hash) <> ''),
                             rol             VARCHAR(25)   NOT NULL
                                 CONSTRAINT chk_usuario_sistema_rol
                                     CHECK (rol IN ('ROLE_ADOPTANTE', 'ROLE_VETERINARIO',
                                                    'ROLE_COORDINADOR', 'ROLE_REPORTES')),
                             activo          BOOLEAN       NOT NULL DEFAULT TRUE,
                             aprobada        BOOLEAN       NOT NULL DEFAULT TRUE,
                             id_adoptante    INT
                                 CONSTRAINT uq_usuario_sistema_adoptante UNIQUE
                                 CONSTRAINT fk_usuario_sistema_adoptante
                                     REFERENCES adoptante (id_adoptante)
                                     ON DELETE CASCADE ON UPDATE CASCADE,
                             id_veterinario  INT
                                 CONSTRAINT uq_usuario_sistema_veterinario UNIQUE
                                 CONSTRAINT fk_usuario_sistema_veterinario
                                     REFERENCES veterinario (id_veterinario)
                                     ON DELETE CASCADE ON UPDATE CASCADE,
                             -- Una cuenta que no ha sido aprobada no puede estar activa
                             CONSTRAINT chk_usuario_sistema_aprobada_activa CHECK (aprobada OR NOT activo),
                             CONSTRAINT chk_usuario_sistema_perfil_rol CHECK (
                                 (rol = 'ROLE_ADOPTANTE'   AND id_adoptante IS NOT NULL AND id_veterinario IS NULL) OR
                                 (rol = 'ROLE_VETERINARIO' AND id_veterinario IS NOT NULL AND id_adoptante IS NULL) OR
                                 (rol IN ('ROLE_COORDINADOR', 'ROLE_REPORTES')
                                      AND id_adoptante IS NULL AND id_veterinario IS NULL)
                             )
);

-- =====================================================================
-- 2. TABLAS QUE DEPENDEN DE ESPECIE
-- =====================================================================

CREATE TABLE animal (
                        id_animal               SERIAL        PRIMARY KEY,            -- RN-01
                        nombre                  VARCHAR(50)   NOT NULL,
                        id_especie              INT           NOT NULL                -- RN-04
                            REFERENCES especie(id_especie),
                        raza                    VARCHAR(50),
                        sexo                    VARCHAR(12)   NOT NULL
                            CHECK (sexo IN ('Macho', 'Hembra', 'Desconocido')),      -- RN-05
                        fecha_nacimiento_aprox  DATE,
                        fecha_ingreso           DATE          NOT NULL DEFAULT CURRENT_DATE,
                        estado_salud            VARCHAR(20)   NOT NULL DEFAULT 'Sano'
                            CHECK (estado_salud IN ('Sano', 'En tratamiento',
                                                    'En recuperación', 'Crítico')),  -- RN-06
                        estado_adopcion         VARCHAR(20)   NOT NULL DEFAULT 'Disponible'  -- RN-08
                            CHECK (estado_adopcion IN ('Disponible', 'En proceso',
                                                       'Adoptado', 'No disponible')),-- RN-07
                        descripcion             TEXT,
                        url_foto                VARCHAR(255),
                        CHECK (fecha_nacimiento_aprox <= fecha_ingreso)               -- RN-09
);

CREATE TABLE vacuna (
                        id_vacuna           SERIAL        PRIMARY KEY,
                        nombre              VARCHAR(80)   NOT NULL,
                        enfermedad_previene VARCHAR(100)  NOT NULL,
                        id_especie          INT           NOT NULL
                            REFERENCES especie(id_especie)
);

-- =====================================================================
-- 3. TABLAS INTERMEDIAS (relacionan varias entidades)
--    ON DELETE RESTRICT impide borrar un animal con historial (RN-19)
-- =====================================================================

CREATE TABLE vacuna_aplicada (
                                 id_aplicacion        SERIAL  PRIMARY KEY,
                                 id_animal            INT     NOT NULL
                                     REFERENCES animal(id_animal) ON DELETE RESTRICT,          -- RN-15
                                 id_vacuna            INT     NOT NULL
                                     REFERENCES vacuna(id_vacuna),
                                 id_veterinario       INT     NOT NULL
                                     REFERENCES veterinario(id_veterinario),
                                 fecha_aplicacion     DATE    NOT NULL,
                                 numero_dosis         INT     NOT NULL CHECK (numero_dosis > 0),
                                 fecha_proxima_dosis  DATE,
                                 CHECK (fecha_proxima_dosis > fecha_aplicacion)                -- RN-17
);

CREATE TABLE tratamiento (
                             id_tratamiento  SERIAL        PRIMARY KEY,
                             id_animal       INT           NOT NULL
                                 REFERENCES animal(id_animal) ON DELETE RESTRICT,
                             id_veterinario  INT           NOT NULL
                                 REFERENCES veterinario(id_veterinario),
                             diagnostico     VARCHAR(150)  NOT NULL,
                             medicamento     VARCHAR(100)  NOT NULL,
                             fecha_inicio    DATE          NOT NULL,
                             fecha_fin       DATE,                                         -- NULL = sigue activo
                             CHECK (fecha_fin >= fecha_inicio)                             -- RN-18
);

CREATE TABLE solicitud_adopcion (
                                    id_solicitud     SERIAL       PRIMARY KEY,
                                    id_adoptante     INT          NOT NULL
                                        REFERENCES adoptante(id_adoptante),
                                    id_animal        INT          NOT NULL
                                        REFERENCES animal(id_animal) ON DELETE RESTRICT,
                                    fecha_solicitud  DATE         NOT NULL DEFAULT CURRENT_DATE,
                                    motivo           TEXT         NOT NULL,
                                    estado           VARCHAR(12)  NOT NULL DEFAULT 'Pendiente'
                                        CHECK (estado IN ('Pendiente', 'Aprobada',
                                                          'Rechazada', 'Cancelada')),            -- RN-12
                                    fecha_respuesta  DATE,
                                    observacion      TEXT,
                                    CHECK (fecha_respuesta >= fecha_solicitud)
);

-- RN-13: un animal puede tener máximo UNA solicitud aprobada
CREATE UNIQUE INDEX uq_una_aprobada_por_animal
    ON solicitud_adopcion (id_animal)
    WHERE estado = 'Aprobada';

-- =====================================================================
-- 4. DATOS DE PRUEBA
-- =====================================================================

INSERT INTO especie (nombre_especie) VALUES
                                         ('Perro'),      -- 1
                                         ('Gato'),       -- 2
                                         ('Loro'),       -- 3
                                         ('Hámster'),    -- 4
                                         ('Conejo'),     -- 5  (sin animales a propósito)
                                         ('Tortuga');    -- 6  (sin animales a propósito)

INSERT INTO animal (nombre, id_especie, raza, sexo, fecha_nacimiento_aprox,
                    fecha_ingreso, estado_salud, estado_adopcion, descripcion, url_foto) VALUES
                                                                                             ('Max',    1, 'Criollo',     'Macho',       '2022-03-10', '2025-11-20', 'Sano',            'Adoptado',      'Juguetón y muy cariñoso con niños.',   'https://encrypted-tbn0.gstatic.com/licensed-image?q=tbn:ANd9GcTXXbNw7bGwA9FKgjH6qqO22PMKNy443YSzLCJGwioFbJjJoZO-wpKleSKMeMKt3is_-Y591eOkN2CTFKM'),
                                                                                             ('Luna',   2, 'Siamés',      'Hembra',      '2023-06-01', '2026-01-15', 'Sano',            'Disponible',    'Tranquila, ideal para apartamento.',   'https://encrypted-tbn3.gstatic.com/licensed-image?q=tbn:ANd9GcSCLebQxsaDwIS6RxXxE-HHcqmrAFeiZvY2_fadv1Acky1TfeXNwyJNRlm7S2vRSubosNeI16ouWYE0rHI'),
                                                                                             ('Rocky',  1, 'Pitbull',     'Macho',       '2020-08-15', '2025-02-03', 'En tratamiento',  'Disponible',    'Leal, necesita espacio para correr.',  'https://encrypted-tbn1.gstatic.com/licensed-image?q=tbn:ANd9GcQBm6vjjqO4K54HunyLRnuoZc6I8p4ltdiXFOF-7EVyLt6VATuryFIGkQ6uFaJyphv94zgTRUEn0sDC7ZQ'),
                                                                                             ('Mía',    2, 'Criollo',     'Hembra',      '2024-02-10', '2026-05-22', 'Sano',            'Adoptado',      'Curiosa y muy activa.',                'https://thumb.wikimedia.org/wikipedia/commons/thumb/0/0c/American_Shorthair.jpg/330px-American_Shorthair.jpg'),
                                                                                             ('Kiwi',   3, 'Perico',      'Desconocido', '2021-01-01', '2025-09-10', 'Sano',            'Disponible',    'Sabe decir "hola" y silbar.',          'https://encrypted-tbn2.gstatic.com/licensed-image?q=tbn:ANd9GcS2j9V1SWmCSpyd122ahx8Ln1rMV3Z077himAn20TlAIJpsmCO81Rkl0to4HP6F1mnAgQyTrbPrtmP2cO4'),
                                                                                             ('Bolita', 4, 'Sirio',       'Macho',       '2025-12-01', '2026-08-01', 'Sano',            'Disponible',    'Pequeño y fácil de cuidar.',           'https://encrypted-tbn2.gstatic.com/licensed-image?q=tbn:ANd9GcTrtER1OmZpijQXv_XE-ldE6_ignyIfMPCFtwhPkqwf10YRmdlHRAnhpHQ9y3B_JRLhp0uAFXl4C4ZDfxo'),
                                                                                             ('Toby',   1, 'Labrador',    'Macho',       '2019-05-20', '2026-07-11', 'En recuperación', 'En proceso',    'Se recupera de una fractura.',         'https://encrypted-tbn3.gstatic.com/licensed-image?q=tbn:ANd9GcR8EU3S-AlikiZQ6kPFdsP2L3Jd11WlDaSJJTKw4F5AVXo9hg0R1M3hnbGtDqHrU2sT-Uedce0i6OyPhjE'),
                                                                                             ('Nala',   1, 'Beagle',      'Hembra',      '2023-09-09', '2026-09-01', 'Sano',            'Disponible',    'Recién llegada, muy sociable.',        'https://encrypted-tbn1.gstatic.com/licensed-image?q=tbn:ANd9GcQQdCU26AA0TETcEG9U4pt6affyC8CX_CRCoSIThtUDSdzJMb9VFX0zn0zUm7hbBWKRsulJ8Rne--SU6X4'),
                                                                                             ('Simba',  2, 'Persa',       'Macho',       '2018-04-04', '2025-06-30', 'Crítico',         'No disponible', 'Gato mayor bajo cuidado especial.',    'https://encrypted-tbn1.gstatic.com/licensed-image?q=tbn:ANd9GcREBz4KKdwSsLtuflS6Q7w_DMlRqik8aljffQqbIFZEbZ9HcgoeiEsOrZ1lTm5j2ro9uUYAqwfAiMa2CIg'),
                                                                                             ('Pelusa', 2, 'Angora',      'Hembra',      '2025-03-15', '2026-09-20', 'Sano',            'Disponible',    'Muy peluda y dormilona.',              'https://encrypted-tbn2.gstatic.com/licensed-image?q=tbn:ANd9GcT-BRKOVF888axiaYE5gVd4O8S_RXREMmviVYJU_oMrtNlI9LLzYcXScIUJrbtB7qCHNCdMfymn7WbHP3U');

INSERT INTO adoptante (documento, nombres, apellidos, fecha_nacimiento, telefono,
                       correo, direccion, ciudad, tipo_vivienda) VALUES
                                                                     ('1012345678', 'Laura',     'Martínez Gómez',  '1995-04-12', '3104567890', 'laura.martinez@gmail.com',  'Cra 15 # 45-20',      'Bogotá', 'Apartamento'),
                                                                     ('1023456789', 'Andrés',    'Pérez Ruiz',      '1988-11-03', '3157894561', 'andres.perez@gmail.com',    'Calle 80 # 20-35',    'Bogotá', 'Casa'),
                                                                     ('1034567890', 'Camila',    'Torres Díaz',     '2000-07-25', '3201237894', 'camila.torres@hotmail.com', 'Vereda Fusca casa 3', 'Chía',   'Casa'),
                                                                     ('1045678901', 'Santiago',  'López Rojas',     '1992-02-14', '3009876543', 'santi.lopez@gmail.com',     'Calle 13 # 7-40',     'Soacha', 'Apartamento'),
                                                                     ('1056789012', 'Valentina', 'Castro Herrera',  '1998-09-30', '3112223344', 'vale.castro@outlook.com',   'Av Boyacá # 60-12',   'Bogotá', 'Casa'),
                                                                     ('1067890123', 'Felipe',    'Moreno Ríos',     '2003-01-19', '3185556677', 'felipe.moreno@gmail.com',   'Calle 26 # 68-90',    'Bogotá', 'Apartamento'); -- sin solicitudes a propósito

INSERT INTO veterinario (documento, nombres, apellidos, tarjeta_profesional,
                         telefono, correo) VALUES
                                               ('52123456', 'María Fernanda', 'Ruiz Vargas',   'TP-10234', '3014445566', 'mf.ruiz@huellitas.co'),
                                               ('79234567', 'Jorge Iván',     'Salazar Mejía', 'TP-11567', '3026667788', 'j.salazar@huellitas.co'),
                                               ('53345678', 'Diana Carolina', 'Ortiz León',    'TP-12890', '3038889900', 'd.ortiz@huellitas.co'),
                                               ('80456789', 'Carlos Andrés',  'Niño Patiño',   'TP-13421', '3041112233', 'c.nino@huellitas.co'),
                                               ('52567890', 'Paola Andrea',   'Gómez Suárez',  'TP-14756', '3053334455', 'p.gomez@huellitas.co'); -- sin vacunas ni tratamientos a propósito

INSERT INTO vacuna (nombre, enfermedad_previene, id_especie) VALUES
                                                                 ('Antirrábica canina',      'Rabia',                                1),
                                                                 ('Polivalente canina',      'Moquillo, parvovirus y hepatitis',     1),
                                                                 ('Triple felina',           'Panleucopenia, rinotraqueitis y calicivirus', 2),
                                                                 ('Antirrábica felina',      'Rabia',                                2),
                                                                 ('Polyomavirus aviar',      'Polyomavirus',                         3),
                                                                 ('Leptospirosis canina',    'Leptospirosis',                        1),  -- nunca aplicada
                                                                 ('Mixomatosis',             'Mixomatosis',                          5);  -- nunca aplicada

-- La vacuna siempre corresponde a la especie del animal (RN-16)
INSERT INTO vacuna_aplicada (id_animal, id_vacuna, id_veterinario, fecha_aplicacion,
                             numero_dosis, fecha_proxima_dosis) VALUES
                                                                    (1,  1, 1, '2025-12-01', 1, '2026-12-01'),
                                                                    (1,  2, 1, '2025-12-01', 1, '2026-12-01'),
                                                                    (3,  1, 2, '2025-03-01', 1, '2026-03-01'),
                                                                    (3,  2, 2, '2026-10-01', 2, '2026-10-25'),
                                                                    (2,  3, 3, '2026-02-01', 1, '2026-10-20'),
                                                                    (4,  4, 3, '2026-06-01', 1, '2027-06-01'),
                                                                    (5,  5, 4, '2025-10-01', 1, NULL),
                                                                    (7,  1, 1, '2026-07-20', 1, '2027-07-20'),
                                                                    (10, 3, 4, '2026-09-25', 1, '2026-10-25'),
                                                                    (9,  3, 2, '2025-07-05', 1, '2026-07-05');
-- Bolita (6) y Nala (8) quedan sin vacunas a propósito

INSERT INTO tratamiento (id_animal, id_veterinario, diagnostico, medicamento,
                         fecha_inicio, fecha_fin) VALUES
                                                      (3, 2, 'Dermatitis alérgica',        'Prednisolona',          '2026-09-20', NULL),
                                                      (7, 1, 'Fractura de pata trasera',   'Meloxicam',             '2026-07-15', '2026-08-30'),
                                                      (9, 3, 'Insuficiencia renal',        'Benazepril',            '2026-08-01', NULL),
                                                      (1, 1, 'Parásitos intestinales',     'Albendazol',            '2025-11-22', '2025-11-25'),
                                                      (2, 4, 'Otitis externa',             'Gotas óticas',          '2026-02-05', '2026-02-15'),
                                                      (5, 4, 'Desnutrición leve',          'Suplemento vitamínico', '2025-09-12', '2025-10-30');

INSERT INTO solicitud_adopcion (id_adoptante, id_animal, fecha_solicitud, motivo,
                                estado, fecha_respuesta, observacion) VALUES
                                                                          (1, 1, '2026-02-10', 'Quiero un compañero para salir a correr.',      'Aprobada',  '2026-02-20', 'Vivienda adecuada y buena entrevista.'),
                                                                          (2, 1, '2026-02-12', 'Mis hijos quieren un perro.',                   'Rechazada', '2026-02-20', 'El animal ya fue asignado a otra solicitud.'),
                                                                          (3, 4, '2026-06-15', 'Tengo espacio y experiencia con gatos.',        'Aprobada',  '2026-06-25', 'Cumple todos los requisitos.'),
                                                                          (2, 7, '2026-09-25', 'Tenemos patio grande para un perro grande.',    'Pendiente', NULL,         NULL),
                                                                          (4, 2, '2026-03-01', 'Busco una mascota tranquila.',                  'Cancelada', '2026-03-05', 'El adoptante canceló por viaje.'),
                                                                          (5, 3, '2026-04-10', 'Me gustan los perros grandes.',                 'Rechazada', '2026-04-18', 'Vivienda sin espacio suficiente.');

-- Cuentas de prueba de la aplicación web. Todas usan la contraseña de prueba
-- Huellitas2026*  (hash BCrypt generado con BCryptPasswordEncoder, costo 10).
-- Cámbienla antes de cualquier despliegue real.
INSERT INTO usuario_sistema (correo, password_hash, rol, id_adoptante, id_veterinario) VALUES
    ('coordinador@huellitas.co',  '$2a$10$OFgFl.06MxJBYBtvlwA2O.ZU8.u9aWAIwMy4LwvWsHtVKY83MM6x2', 'ROLE_COORDINADOR', NULL, NULL),
    ('reportes@huellitas.co',     '$2a$10$OFgFl.06MxJBYBtvlwA2O.ZU8.u9aWAIwMy4LwvWsHtVKY83MM6x2', 'ROLE_REPORTES',    NULL, NULL),
    ('mf.ruiz@huellitas.co',      '$2a$10$OFgFl.06MxJBYBtvlwA2O.ZU8.u9aWAIwMy4LwvWsHtVKY83MM6x2', 'ROLE_VETERINARIO', NULL, 1),
    ('j.salazar@huellitas.co',    '$2a$10$OFgFl.06MxJBYBtvlwA2O.ZU8.u9aWAIwMy4LwvWsHtVKY83MM6x2', 'ROLE_VETERINARIO', NULL, 2),
    ('laura.martinez@gmail.com',  '$2a$10$OFgFl.06MxJBYBtvlwA2O.ZU8.u9aWAIwMy4LwvWsHtVKY83MM6x2', 'ROLE_ADOPTANTE',   1,    NULL),
    ('andres.perez@gmail.com',    '$2a$10$OFgFl.06MxJBYBtvlwA2O.ZU8.u9aWAIwMy4LwvWsHtVKY83MM6x2', 'ROLE_ADOPTANTE',   2,    NULL),
    ('felipe.moreno@gmail.com',   '$2a$10$OFgFl.06MxJBYBtvlwA2O.ZU8.u9aWAIwMy4LwvWsHtVKY83MM6x2', 'ROLE_ADOPTANTE',   6,    NULL);

-- Veterinaria que se registró desde la web y espera la aprobación del
-- coordinador: su cuenta está inactiva y todavía no puede iniciar sesión.
INSERT INTO usuario_sistema (correo, password_hash, rol, activo, aprobada, id_veterinario) VALUES
    ('p.gomez@huellitas.co',      '$2a$10$OFgFl.06MxJBYBtvlwA2O.ZU8.u9aWAIwMy4LwvWsHtVKY83MM6x2', 'ROLE_VETERINARIO', FALSE, FALSE, 5);

-- =====================================================================
-- 5. RESTRICCIONES CON NOMBRE (diccionario de datos)
-- =====================================================================

-- Tabla especie
ALTER TABLE especie RENAME CONSTRAINT especie_pkey TO pk_especie;
ALTER TABLE especie RENAME CONSTRAINT especie_nombre_especie_key TO uq_especie_nombre;
ALTER TABLE especie ADD CONSTRAINT chk_especie_nombre_no_vacio
    CHECK (btrim(nombre_especie) <> '');

-- Tabla adoptante
ALTER TABLE adoptante RENAME CONSTRAINT adoptante_pkey TO pk_adoptante;
ALTER TABLE adoptante RENAME CONSTRAINT adoptante_documento_key TO uq_adoptante_documento;
ALTER TABLE adoptante RENAME CONSTRAINT adoptante_correo_key TO uq_adoptante_correo;
ALTER TABLE adoptante RENAME CONSTRAINT adoptante_tipo_vivienda_check TO chk_adoptante_tipo_vivienda;
ALTER TABLE adoptante ADD CONSTRAINT chk_adoptante_mayor_edad
    CHECK (fecha_nacimiento <= CURRENT_DATE - INTERVAL '18 years');
ALTER TABLE adoptante ADD CONSTRAINT chk_adoptante_telefono
    CHECK (telefono ~ '^[0-9]{7,15}$');
ALTER TABLE adoptante ADD CONSTRAINT chk_adoptante_correo
    CHECK (correo ~* '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$');

-- Tabla veterinario
ALTER TABLE veterinario RENAME CONSTRAINT veterinario_pkey TO pk_veterinario;
ALTER TABLE veterinario RENAME CONSTRAINT veterinario_documento_key TO uq_veterinario_documento;
ALTER TABLE veterinario RENAME CONSTRAINT veterinario_tarjeta_profesional_key TO uq_veterinario_tarjeta;
ALTER TABLE veterinario RENAME CONSTRAINT veterinario_correo_key TO uq_veterinario_correo;
ALTER TABLE veterinario ADD CONSTRAINT chk_veterinario_telefono
    CHECK (telefono ~ '^[0-9]{7,15}$');
ALTER TABLE veterinario ADD CONSTRAINT chk_veterinario_correo
    CHECK (correo ~* '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$');

-- Tabla animal
ALTER TABLE animal RENAME CONSTRAINT animal_pkey TO pk_animal;
ALTER TABLE animal RENAME CONSTRAINT animal_sexo_check TO chk_animal_sexo;
ALTER TABLE animal RENAME CONSTRAINT animal_estado_salud_check TO chk_animal_estado_salud;
ALTER TABLE animal RENAME CONSTRAINT animal_estado_adopcion_check TO chk_animal_estado_adopcion;
ALTER TABLE animal RENAME CONSTRAINT animal_check TO chk_animal_nacimiento_ingreso;
ALTER TABLE animal ADD CONSTRAINT chk_animal_nombre_no_vacio
    CHECK (btrim(nombre) <> '');
ALTER TABLE animal ADD CONSTRAINT chk_animal_ingreso_no_futuro
    CHECK (fecha_ingreso <= CURRENT_DATE);
ALTER TABLE animal ADD CONSTRAINT chk_animal_url_foto
    CHECK (url_foto ~* '^https?://');
-- Regla de negocio: un animal en estado de salud Crítico no puede ser
-- adoptado (y uno ya adoptado no puede quedar registrado como Crítico,
-- porque el refugio no hace seguimiento después de la adopción).
-- La valida la base de datos, no la API: al aprobar una solicitud de un
-- animal Crítico, el UPDATE de la solicitud se ejecuta, el UPDATE del
-- animal viola este CHECK y PostgreSQL revierte toda la transacción.
ALTER TABLE animal ADD CONSTRAINT chk_animal_critico_no_adoptado
    CHECK (NOT (estado_salud = 'Crítico' AND estado_adopcion = 'Adoptado'));

-- Tabla vacuna
ALTER TABLE vacuna RENAME CONSTRAINT vacuna_pkey TO pk_vacuna;
ALTER TABLE vacuna ADD CONSTRAINT uq_vacuna_nombre_especie
    UNIQUE (nombre, id_especie);

-- Tabla vacuna_aplicada
ALTER TABLE vacuna_aplicada RENAME CONSTRAINT vacuna_aplicada_pkey TO pk_vacuna_aplicada;
ALTER TABLE vacuna_aplicada RENAME CONSTRAINT vacuna_aplicada_numero_dosis_check
    TO chk_vacuna_aplicada_dosis_positiva;
ALTER TABLE vacuna_aplicada RENAME CONSTRAINT vacuna_aplicada_check
    TO chk_vacuna_aplicada_proxima_posterior;
ALTER TABLE vacuna_aplicada ADD CONSTRAINT chk_vacuna_aplicada_fecha_no_futura
    CHECK (fecha_aplicacion <= CURRENT_DATE);
ALTER TABLE vacuna_aplicada ADD CONSTRAINT uq_vacuna_aplicada_animal_vacuna_dosis
    UNIQUE (id_animal, id_vacuna, numero_dosis);

-- Tabla tratamiento
ALTER TABLE tratamiento RENAME CONSTRAINT tratamiento_pkey TO pk_tratamiento;
ALTER TABLE tratamiento RENAME CONSTRAINT tratamiento_check TO chk_tratamiento_fechas;
ALTER TABLE tratamiento ADD CONSTRAINT chk_tratamiento_diagnostico_no_vacio
    CHECK (btrim(diagnostico) <> '');
ALTER TABLE tratamiento ADD CONSTRAINT chk_tratamiento_medicamento_no_vacio
    CHECK (btrim(medicamento) <> '');

-- Tabla solicitud_adopcion
ALTER TABLE solicitud_adopcion RENAME CONSTRAINT solicitud_adopcion_pkey TO pk_solicitud_adopcion;
ALTER TABLE solicitud_adopcion RENAME CONSTRAINT solicitud_adopcion_estado_check TO chk_solicitud_estado;
ALTER TABLE solicitud_adopcion RENAME CONSTRAINT solicitud_adopcion_check TO chk_solicitud_respuesta_posterior;
ALTER TABLE solicitud_adopcion ADD CONSTRAINT chk_solicitud_fecha_no_futura
    CHECK (fecha_solicitud <= CURRENT_DATE);
ALTER TABLE solicitud_adopcion ADD CONSTRAINT chk_solicitud_motivo_no_vacio
    CHECK (btrim(motivo) <> '');
ALTER TABLE solicitud_adopcion ADD CONSTRAINT chk_solicitud_estado_respuesta
    CHECK ((estado = 'Pendiente' AND fecha_respuesta IS NULL)
        OR (estado <> 'Pendiente' AND fecha_respuesta IS NOT NULL));
CREATE UNIQUE INDEX uq_solicitud_pendiente_adoptante_animal
    ON solicitud_adopcion (id_adoptante, id_animal)
    WHERE estado = 'Pendiente';

-- =====================================================================
-- 6. LLAVES FORÁNEAS CON NOMBRE Y COMPORTAMIENTO EXPLÍCITO
-- =====================================================================

ALTER TABLE animal DROP CONSTRAINT animal_id_especie_fkey;
ALTER TABLE animal ADD CONSTRAINT fk_animal_especie
    FOREIGN KEY (id_especie) REFERENCES especie (id_especie)
        ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE vacuna DROP CONSTRAINT vacuna_id_especie_fkey;
ALTER TABLE vacuna ADD CONSTRAINT fk_vacuna_especie
    FOREIGN KEY (id_especie) REFERENCES especie (id_especie)
        ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE vacuna_aplicada DROP CONSTRAINT vacuna_aplicada_id_animal_fkey;
ALTER TABLE vacuna_aplicada ADD CONSTRAINT fk_vacuna_aplicada_animal
    FOREIGN KEY (id_animal) REFERENCES animal (id_animal)
        ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE vacuna_aplicada DROP CONSTRAINT vacuna_aplicada_id_vacuna_fkey;
ALTER TABLE vacuna_aplicada ADD CONSTRAINT fk_vacuna_aplicada_vacuna
    FOREIGN KEY (id_vacuna) REFERENCES vacuna (id_vacuna)
        ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE vacuna_aplicada DROP CONSTRAINT vacuna_aplicada_id_veterinario_fkey;
ALTER TABLE vacuna_aplicada ADD CONSTRAINT fk_vacuna_aplicada_veterinario
    FOREIGN KEY (id_veterinario) REFERENCES veterinario (id_veterinario)
        ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE tratamiento DROP CONSTRAINT tratamiento_id_animal_fkey;
ALTER TABLE tratamiento ADD CONSTRAINT fk_tratamiento_animal
    FOREIGN KEY (id_animal) REFERENCES animal (id_animal)
        ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE tratamiento DROP CONSTRAINT tratamiento_id_veterinario_fkey;
ALTER TABLE tratamiento ADD CONSTRAINT fk_tratamiento_veterinario
    FOREIGN KEY (id_veterinario) REFERENCES veterinario (id_veterinario)
        ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE solicitud_adopcion DROP CONSTRAINT solicitud_adopcion_id_adoptante_fkey;
ALTER TABLE solicitud_adopcion ADD CONSTRAINT fk_solicitud_adoptante
    FOREIGN KEY (id_adoptante) REFERENCES adoptante (id_adoptante)
        ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE solicitud_adopcion DROP CONSTRAINT solicitud_adopcion_id_animal_fkey;
ALTER TABLE solicitud_adopcion ADD CONSTRAINT fk_solicitud_animal
    FOREIGN KEY (id_animal) REFERENCES animal (id_animal)
        ON DELETE RESTRICT ON UPDATE CASCADE;

-- =====================================================================
-- 7. VISTAS
-- =====================================================================

-- VISTA: v_historial_vacunacion
-- Propósito: consolidar el esquema de vacunación completo por animal.
-- Lógica: combina vacuna_aplicada con animal, especie, vacuna y veterinario.
-- Usada en GET /api/animales/{id}/ficha (historial de vacunas de la ficha).
CREATE OR REPLACE VIEW v_historial_vacunacion AS
SELECT a.id_animal,
       a.nombre                              AS animal,
       e.nombre_especie                      AS especie,
       v.nombre                              AS vacuna,
       v.enfermedad_previene                 AS previene,
       va.numero_dosis                       AS dosis,
       va.fecha_aplicacion,
       va.fecha_proxima_dosis,
       vt.nombres || ' ' || vt.apellidos     AS veterinario
FROM   vacuna_aplicada va
           JOIN   animal      a  ON a.id_animal       = va.id_animal
           JOIN   especie     e  ON e.id_especie      = a.id_especie
           JOIN   vacuna      v  ON v.id_vacuna       = va.id_vacuna
           JOIN   veterinario vt ON vt.id_veterinario = va.id_veterinario;

-- VISTA: v_reporte_especie
-- Propósito: mostrar métricas de población y permanencia por especie.
-- Lógica: LEFT JOIN entre especie y animal con conteos filtrados por estado
-- y promedio de días en el refugio.
-- Usada en GET /api/reportes/especies.
CREATE OR REPLACE VIEW v_reporte_especie AS
SELECT e.nombre_especie                                                   AS especie,
       COUNT(a.id_animal)                                                 AS total_animales,
       COUNT(a.id_animal) FILTER (WHERE a.estado_adopcion = 'Disponible') AS disponibles,
    COUNT(a.id_animal) FILTER (WHERE a.estado_adopcion = 'Adoptado')   AS adoptados,
    COALESCE(ROUND(AVG(CURRENT_DATE - a.fecha_ingreso), 1), 0)         AS prom_dias_en_refugio
FROM   especie e
           LEFT JOIN animal a ON a.id_especie = e.id_especie
GROUP  BY e.id_especie, e.nombre_especie
ORDER  BY total_animales DESC, especie;

-- VISTA: v_animales_disponibles
-- Propósito: exponer únicamente los animales habilitados para adopción.
-- Lógica: filtra estado_adopcion = 'Disponible' con WITH CHECK OPTION
-- para impedir inserciones o cambios inconsistentes desde la vista.
-- Usada en GET /api/animales/disponibles.
CREATE OR REPLACE VIEW v_animales_disponibles AS
SELECT id_animal, nombre, id_especie, raza, sexo,
       fecha_nacimiento_aprox, fecha_ingreso, estado_salud,
       estado_adopcion, descripcion, url_foto
FROM   animal
WHERE  estado_adopcion = 'Disponible'
    WITH CHECK OPTION;

-- VISTA: v_adoptantes_publico
-- Propósito: ocultar datos personales sensibles (documento, teléfono, correo, dirección).
-- Lógica: proyecta solo identificador, primer nombre, ciudad y tipo de vivienda.
-- Vista de seguridad para el usuario de BD huellitas_reportes (rol_lectura):
-- puede consultarla sin tener permiso sobre la tabla adoptante. No la usa la API.
CREATE OR REPLACE VIEW v_adoptantes_publico AS
SELECT id_adoptante,
       nombres,
       ciudad,
       tipo_vivienda
FROM   adoptante;

-- =====================================================================
-- 8. SUBCONSULTAS Y PREGUNTAS DE NEGOCIO (P1 - P10)
--    Consultas de solo lectura para verificar los reportes de la API.
-- =====================================================================

-- SUBCONSULTA 1 (WHERE escalar anidado): Animales mayores al promedio de edad de los gatos.
-- Lógica: calcula la edad aproximada en años y la compara contra el AVG de la especie 'Gato'.
-- Consulta de verificación del taller (no expuesta en la API).
SELECT a.nombre,
       e.nombre_especie,
       ROUND((CURRENT_DATE - a.fecha_nacimiento_aprox) / 365.25, 1) AS edad_anios
FROM   animal a
           JOIN   especie e ON e.id_especie = a.id_especie
WHERE  (CURRENT_DATE - a.fecha_nacimiento_aprox) / 365.25 > (
    SELECT AVG((CURRENT_DATE - fecha_nacimiento_aprox) / 365.25)
    FROM   animal
    WHERE  id_especie = (
        SELECT id_especie
        FROM   especie
        WHERE  nombre_especie = 'Gato'
    )
)
ORDER  BY edad_anios DESC;

-- SUBCONSULTA 2 (WHERE con IN anidado): Adoptantes que han solicitado adopción de perros.
-- Lógica: filtra adoptantes cuyo id figura en solicitudes asociadas a animales de especie 'Perro'.
-- Usada en GET /api/adoptantes/por-especie-solicitada?especie=Perro
-- (la API recibe la especie como parámetro).
SELECT documento, nombres, apellidos, ciudad
FROM   adoptante
WHERE  id_adoptante IN (
    SELECT id_adoptante
    FROM   solicitud_adopcion
    WHERE  id_animal IN (
        SELECT a.id_animal
        FROM   animal a
                   JOIN   especie e ON e.id_especie = a.id_especie
        WHERE  e.nombre_especie = 'Perro'
    )
)
ORDER  BY apellidos;

-- SUBCONSULTA 3 (WHERE con NOT IN): Vacunas registradas en catálogo nunca aplicadas.
-- Lógica: descarta los id_vacuna presentes en vacuna_aplicada para detectar biológicos sin uso.
-- Usada en GET /api/reportes/vacunas-sin-aplicar.
SELECT v.nombre AS vacuna, v.enfermedad_previene, e.nombre_especie
FROM   vacuna v
           JOIN   especie e ON e.id_especie = v.id_especie
WHERE  v.id_vacuna NOT IN (
    SELECT id_vacuna
    FROM   vacuna_aplicada
);

-- P1: ¿Cuántos animales disponibles para adopción hay de cada especie?
SELECT e.nombre_especie AS especie, COUNT(a.id_animal) AS disponibles
FROM   especie e
           LEFT JOIN animal a
                     ON a.id_especie = e.id_especie
                         AND a.estado_adopcion = 'Disponible'
GROUP  BY e.id_especie, e.nombre_especie
ORDER  BY disponibles DESC, especie;

-- P2: ¿Cuántas adopciones se aprobaron en cada mes del último año, por especie?
SELECT EXTRACT(YEAR FROM s.fecha_respuesta)::int  AS anio,
    EXTRACT(MONTH FROM s.fecha_respuesta)::int AS mes,
    e.nombre_especie                           AS especie,
       COUNT(*)                                   AS total_adopciones
FROM   solicitud_adopcion s
           JOIN   animal  a ON a.id_animal  = s.id_animal
           JOIN   especie e ON e.id_especie = a.id_especie
WHERE  s.estado = 'Aprobada'
  AND  s.fecha_respuesta >= CURRENT_DATE - INTERVAL '1 year'
GROUP  BY anio, mes, e.id_especie, e.nombre_especie
ORDER  BY anio, mes, especie;

-- P3: ¿Cuál es el tiempo promedio, en días, antes de ser adoptado, por especie?
SELECT e.nombre_especie AS especie,
       COUNT(s.id_solicitud) AS total_adopciones,
       ROUND(AVG(s.fecha_respuesta - a.fecha_ingreso), 1) AS promedio_dias
FROM   especie e
           JOIN   animal a ON a.id_especie = e.id_especie
           JOIN   solicitud_adopcion s
                  ON s.id_animal = a.id_animal
                      AND s.estado = 'Aprobada'
GROUP  BY e.id_especie, e.nombre_especie
ORDER  BY especie;

-- P4: ¿Cuántas vacunas aplicó cada veterinario en el último semestre?
SELECT vt.id_veterinario,
       vt.nombres || ' ' || vt.apellidos AS veterinario,
       COUNT(va.id_aplicacion)            AS total_vacunas
FROM   veterinario vt
           LEFT JOIN vacuna_aplicada va
                     ON va.id_veterinario = vt.id_veterinario
                         AND va.fecha_aplicacion >= CURRENT_DATE - INTERVAL '6 months'
GROUP  BY vt.id_veterinario, vt.nombres, vt.apellidos
ORDER  BY total_vacunas DESC, veterinario;

-- P5: ¿Qué porcentaje de las solicitudes terminó en cada estado?
SELECT estado,
       COUNT(*) AS total,
       ROUND(COUNT(*) * 100.0 / SUM(COUNT(*)) OVER (), 1) AS porcentaje
FROM   solicitud_adopcion
GROUP  BY estado
ORDER  BY total DESC, estado;

-- P6: ¿Qué adoptantes han presentado más de una solicitud y cuántas fueron aprobadas?
SELECT ad.id_adoptante,
       ad.documento,
       ad.nombres || ' ' || ad.apellidos AS adoptante,
       COUNT(s.id_solicitud)             AS total_solicitudes,
       COUNT(s.id_solicitud) FILTER (WHERE s.estado = 'Aprobada') AS aprobadas
FROM   adoptante ad
           JOIN   solicitud_adopcion s ON s.id_adoptante = ad.id_adoptante
GROUP  BY ad.id_adoptante, ad.documento, ad.nombres, ad.apellidos
HAVING COUNT(s.id_solicitud) > 1
ORDER  BY total_solicitudes DESC, adoptante;

-- P7: ¿Qué animales tienen una próxima dosis en los siguientes 15 días?
SELECT a.id_animal,
       a.nombre AS animal,
       e.nombre_especie AS especie,
       v.nombre AS vacuna,
       va.fecha_proxima_dosis,
       va.fecha_proxima_dosis - CURRENT_DATE AS dias_restantes
FROM   vacuna_aplicada va
           JOIN   animal  a ON a.id_animal  = va.id_animal
           JOIN   especie e ON e.id_especie = a.id_especie
           JOIN   vacuna  v ON v.id_vacuna  = va.id_vacuna
WHERE  va.fecha_proxima_dosis BETWEEN CURRENT_DATE
           AND CURRENT_DATE + INTERVAL '15 days'
ORDER  BY va.fecha_proxima_dosis, a.nombre;

-- P8 (SUBCONSULTA con NOT EXISTS): ¿Qué animales disponibles no han recibido ninguna vacuna?
-- Lógica: verifica la ausencia de registros en vacuna_aplicada para cada animal disponible.
-- Usada en GET /api/reportes/animales-sin-vacunas.
SELECT a.id_animal, a.nombre AS animal, e.nombre_especie AS especie
FROM   animal a
           JOIN   especie e ON e.id_especie = a.id_especie
WHERE  a.estado_adopcion = 'Disponible'
  AND  NOT EXISTS (
    SELECT 1 FROM vacuna_aplicada va WHERE va.id_animal = a.id_animal
)
ORDER  BY a.nombre;

-- P9: ¿Qué animales están en tratamiento, con qué diagnóstico y veterinario?
SELECT a.id_animal,
       a.nombre AS animal,
       t.diagnostico,
       t.medicamento,
       vt.nombres || ' ' || vt.apellidos AS veterinario,
       t.fecha_inicio
FROM   tratamiento t
           JOIN   animal      a  ON a.id_animal      = t.id_animal
           JOIN   veterinario vt ON vt.id_veterinario = t.id_veterinario
WHERE  t.fecha_fin IS NULL
ORDER  BY t.fecha_inicio, a.nombre;

-- P10: ¿Cuáles animales llevan más de 180 días en el refugio sin ser adoptados?
SELECT a.id_animal,
       a.nombre AS animal,
       e.nombre_especie AS especie,
       a.fecha_ingreso,
       (CURRENT_DATE - a.fecha_ingreso) AS dias_en_refugio,
       a.estado_adopcion
FROM   animal a
           JOIN   especie e ON e.id_especie = a.id_especie
WHERE  a.estado_adopcion <> 'Adoptado'
  AND  (CURRENT_DATE - a.fecha_ingreso) > 180
ORDER  BY dias_en_refugio DESC, a.nombre;

-- =====================================================================
-- 9. CONTROL DE ACCESO (DCL - ROLES, USUARIOS Y PERMISOS)
-- =====================================================================

-- 0. Limpieza para poder volver a ejecutar el script sin errores
DO $$
DECLARE r TEXT;
BEGIN
    FOREACH r IN ARRAY ARRAY['huellitas_app', 'huellitas_veterinario',
                             'huellitas_reportes', 'rol_lectura']
    LOOP
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = r) THEN
            EXECUTE format('DROP OWNED BY %I', r);
EXECUTE format('DROP ROLE %I', r);
END IF;
END LOOP;
END $$;

-- 1. Roles y usuarios (CREATE USER = CREATE ROLE + LOGIN)
CREATE ROLE rol_lectura;                                           -- grupo, sin login
CREATE USER huellitas_app         PASSWORD 'cambiar_esta_clave';   -- backend de la app web
CREATE USER huellitas_veterinario PASSWORD 'cambiar_esta_clave';   -- módulo clínico
CREATE USER huellitas_reportes    PASSWORD 'cambiar_esta_clave';   -- panel de reportes
GRANT rol_lectura TO huellitas_reportes;

-- ---------------------------------------------------------------------
-- 2. Usuario de operación (app): backend Spring Boot (JdbcTemplate).
--    La API se conecta SIEMPRE con este usuario (un solo DataSource) y
--    la separación por actor (adoptante, veterinario, coordinador,
--    reportes) la hace Spring Security con los roles del token JWT.
--
--    Necesita SELECT, INSERT, UPDATE y DELETE en las tablas del dominio
--    porque la API expone el CRUD completo (requerimiento R2). Esto NO
--    rompe RN-19: lo que impide borrar un animal (o una especie, vacuna,
--    veterinario o adoptante) con historial es el ON DELETE RESTRICT de
--    las llaves foráneas, no la falta del privilegio DELETE.
-- ---------------------------------------------------------------------
GRANT SELECT, INSERT, UPDATE, DELETE
    ON especie, animal, veterinario, vacuna,
       vacuna_aplicada, tratamiento,
       adoptante, solicitud_adopcion        TO huellitas_app;

-- Credenciales: la app consulta, registra y actualiza cuentas (aprobar a un
-- veterinario, desactivar o reactivar el acceso). DELETE se usa para rechazar
-- un registro de veterinario y, por el ON DELETE CASCADE, al eliminar a un
-- adoptante o veterinario que tiene cuenta.
GRANT SELECT, INSERT, UPDATE, DELETE ON usuario_sistema TO huellitas_app;

-- Necesario para INSERT ... RETURNING id o KeyHolder en JdbcTemplate
GRANT USAGE ON SEQUENCE especie_id_especie_seq,
                        animal_id_animal_seq,
                        veterinario_id_veterinario_seq,
                        vacuna_id_vacuna_seq,
                        vacuna_aplicada_id_aplicacion_seq,
                        tratamiento_id_tratamiento_seq,
                        adoptante_id_adoptante_seq,
                        solicitud_adopcion_id_solicitud_seq,
                        usuario_sistema_id_usuario_seq      TO huellitas_app;

GRANT SELECT ON v_historial_vacunacion,
    v_animales_disponibles,
    v_reporte_especie,
    v_adoptantes_publico                  TO huellitas_app;

-- ---------------------------------------------------------------------
-- 3. Usuario veterinario: registra vacunas y tratamientos y cambia el
--    estado de salud. No ve adoptantes ni solicitudes.
-- ---------------------------------------------------------------------
GRANT SELECT ON animal, especie, vacuna, veterinario,
    vacuna_aplicada, tratamiento          TO huellitas_veterinario;
GRANT INSERT ON vacuna_aplicada, tratamiento          TO huellitas_veterinario;
GRANT UPDATE (estado_salud) ON animal                 TO huellitas_veterinario;
GRANT UPDATE (fecha_fin)    ON tratamiento            TO huellitas_veterinario;
GRANT USAGE ON SEQUENCE vacuna_aplicada_id_aplicacion_seq,
                        tratamiento_id_tratamiento_seq TO huellitas_veterinario;
GRANT SELECT ON v_historial_vacunacion                TO huellitas_veterinario;

-- ---------------------------------------------------------------------
-- 4. Solo lectura: únicamente vistas, nunca tablas base
-- ---------------------------------------------------------------------
GRANT SELECT ON v_reporte_especie,
    v_historial_vacunacion,
    v_animales_disponibles,
    v_adoptantes_publico                  TO rol_lectura;

-- 5. Revocación explícita de acceso público sobre datos personales y credenciales
REVOKE ALL ON adoptante, usuario_sistema FROM PUBLIC;

-- ---------------------------------------------------------------------
-- 6. Consultas de verificación de permisos y herencia de roles
-- ---------------------------------------------------------------------
SELECT grantee, table_name, privilege_type
FROM   information_schema.role_table_grants
WHERE  grantee IN ('huellitas_app', 'huellitas_veterinario', 'huellitas_reportes', 'rol_lectura')
  AND  table_schema = 'public'
ORDER  BY grantee, table_name;

SELECT grantee, table_name, column_name, privilege_type
FROM   information_schema.column_privileges
WHERE  grantee IN ('huellitas_app', 'huellitas_veterinario')
  AND  privilege_type = 'UPDATE'
ORDER  BY grantee, table_name, column_name;

SELECT u.rolname AS usuario, r.rolname AS rol_heredado
FROM   pg_auth_members m
           JOIN   pg_roles r ON m.roleid = r.oid
           JOIN   pg_roles u ON m.member = u.oid
WHERE  u.rolname IN ('huellitas_app', 'huellitas_veterinario', 'huellitas_reportes');