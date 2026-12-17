# Reglas del Proyecto — UniversidadJPA

## Ejecución de Tests (Cuidado de Recursos de la PC)
- Ejecutar siempre los tests **de a poco** (una clase de test o un método por vez) para evitar sobrecargar CPU/RAM y que se tilde la PC.
- Con Maven, filtrar explícitamente cada clase con `-Dtest=<NombreClase>` (por ejemplo: `mvn -o test -Dtest=DtoEnriquecimientoTest`, luego `mvn -o test -Dtest=FiltrosYLegajoIntegracionTest`, luego `mvn -o test -Dtest=ServletSeguridadYContratoTest`), en lugar de disparar toda la suite junta o compilar y correr múltiples procesos pesados en paralelo.
- Evitar ejecutar `mvn clean` innecesariamente entre corridas de test consecutivas si no cambiaron dependencias o recursos críticos; preferir `mvn -o test-compile` y luego correr cada clase de test por separado.
- Mantener `hibernate.connection.pool_size=1` en `src/test/resources/META-INF/persistence.xml` para evitar contención y bloqueos con SQLite.
