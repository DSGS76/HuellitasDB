# Guía de la demostración: el caso de uso principal fallando a mitad de camino

El caso de uso principal es **aprobar una solicitud de adopción** (`PATCH /api/solicitudes/{id}/respuesta`).
En una sola transacción (`@Transactional` en `AdopcionService.responder`) la API ejecuta:

1. `UPDATE solicitud_adopcion SET estado = 'Aprobada', fecha_respuesta = CURRENT_DATE ...`
2. `UPDATE animal SET estado_adopcion = 'Adoptado' ...`
3. `UPDATE solicitud_adopcion SET estado = 'Rechazada' ...` (las demás pendientes del mismo animal)

La regla de negocio **"un animal en estado Crítico no puede ser adoptado"** está en la base de datos como
`chk_animal_critico_no_adoptado` y no en la API. Por eso, si el animal está Crítico, el paso 1 se ejecuta,
el paso 2 viola el CHECK y PostgreSQL revierte **también** el paso 1: no queda nada a medias.

## Antes de empezar

1. Cargar los datos originales: ejecutar `sql/huellitasdb.sql` (PowerShell o Query Tool de pgAdmin).
2. Iniciar la API desde la carpeta del proyecto: `.\mvnw spring-boot:run`. Dejar la consola visible:
   ahí aparecen las sentencias SQL y el *rollback* (lo activa `logging.level...=DEBUG` en `application.properties`).
3. Abrir `http://localhost:8080/huellitasdb/` y pgAdmin conectado a `huellitasdb`.

Todas las cuentas de prueba usan la contraseña `Huellitas2026*`.

## Paso a paso

| # | Cuenta | Acción en la página | Resultado |
|---|---|---|---|
| 1 | `laura.martinez@gmail.com` (adoptante) | Catálogo → **Nala** → *Solicitar adopción de Nala* | Solicitud *Pendiente*; Nala pasa a *En proceso* |
| 2 | `mf.ruiz@huellitas.co` (veterinaria) | Módulo clínico → Nala → *Estado de salud* → **Crítico** | Nala queda *Crítico* (aún no está adoptada, así que se permite) |
| 3 | `coordinador@huellitas.co` | Solicitudes → la de Laura → *Revisar* → **Aprobar adopción** → *Guardar respuesta* | El diálogo muestra: *"Un animal en estado de salud Crítico no puede ser adoptado… No se guardó ningún cambio"* |

En la **consola** del servidor, justo al pulsar *Guardar respuesta*:

```
Executing prepared SQL statement [UPDATE solicitud_adopcion SET estado = ?, fecha_respuesta = CURRENT_DATE, ...]   <- paso 1 se ejecuta
Executing prepared SQL statement [UPDATE animal SET estado_adopcion = ? WHERE id_animal = ?]                       <- paso 2 viola el CHECK
Initiating transaction rollback
Rolling back JDBC transaction on Connection [...]                                                                    <- se revierte todo
```

## Comprobación en pgAdmin

```sql
-- La solicitud sigue Pendiente y sin fecha de respuesta: el paso 1 se revirtió
SELECT id_solicitud, estado, fecha_respuesta, observacion
FROM   solicitud_adopcion
WHERE  id_animal = 8
ORDER  BY id_solicitud DESC;

-- Nala sigue "En proceso" (no "Adoptado") y "Crítico"
SELECT nombre, estado_salud, estado_adopcion FROM animal WHERE id_animal = 8;

-- La regla que detuvo la transacción
SELECT conname, pg_get_constraintdef(oid)
FROM   pg_constraint
WHERE  conname = 'chk_animal_critico_no_adoptado';
```

## Para cerrar el caso (opcional)

Con la veterinaria, cambiar a Nala a *En recuperación* y volver a aprobar con el coordinador: ahora la
transacción se confirma completa (solicitud *Aprobada* y Nala *Adoptado*).

## Qué decir

> "Aprobar una adopción son varias escrituras en una sola transacción. La regla de que un animal en estado
> crítico no puede ser adoptado la garantiza la base de datos con un CHECK. En la consola se ve que el UPDATE
> de la solicitud sí se ejecutó, pero el del animal violó el CHECK y Spring hizo rollback. En pgAdmin la
> solicitud sigue Pendiente y el animal En proceso: no quedó nada a medias."
