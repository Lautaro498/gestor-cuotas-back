-- Migracion: agregar columna motivo_baja a la tabla inscripciones
-- Ejecutar en PostgreSQL sobre la base universidad_jpa antes de desplegar la nueva version.

ALTER TABLE inscripciones
    ADD COLUMN IF NOT EXISTS motivo_baja VARCHAR(255);
