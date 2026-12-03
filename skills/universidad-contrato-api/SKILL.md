---
name: universidad-contrato-api
description: Reglas para mantener sincronizados los contratos de la API (OpenAPI, guía de Angular y pruebas HTTP) cada vez que se agrega o modifica un endpoint o DTO en UniversidadJPA.
---

# Sincronización de Contrato API — UniversidadJPA

## 1. Regla de Sincronización Obligatoria
Cada vez que se cree, modifique o elimine un endpoint, query parameter o DTO de entrada/salida en el backend Java, se debe actualizar en el mismo cambio:
1. **`docs/api-universidad-angular.md`** (o el `.md` de integración Angular en la raíz): actualizar la interfaz TypeScript correspondiente y la tabla de endpoints.
2. **`docs/openapi.yaml`** (si existe en el repositorio): reflejar el nuevo path, parámetros y schema.
3. **`requests/api-tests.http`**: agregar o actualizar la petición de prueba lista para ejecutar con el HTTP Client de IntelliJ.

## 2. Mapeo de Tipos Java -> TypeScript
* `Integer`, `int`, `Long`, `BigDecimal` -> `number`
* `String` -> `string`
* `Boolean`, `boolean` -> `boolean`
* `LocalDate` -> `string` (documentar formato `"YYYY-MM-DD"`)
* Campos opcionales o anulables -> `campo?: tipo | null`

## 3. Base URL y Pruebas `.http`
* Contexto local por defecto: `http://localhost:8080/universidad`
* Incluir siempre `Content-Type: application/json` en `POST`, `PUT` y `DELETE`.
* Documentar ejemplos de respuesta `200`/`201` y los casos de error `400` más relevantes cuando se agrega un DTO nuevo.