# UniversidadJPA — Backend API REST

API REST para la gestión académica y administrativa de una institución educativa (alumnos, cursos, ciclos lectivos, inscripciones, becas, cuotas, pagos y dashboard administrativo), desarrollada con **Java 21**, **Jakarta Servlet 6.0**, **Hibernate 6 / JPA**, **PostgreSQL** y autenticación **JWT + RBAC**.

---

## Tecnologías principales

- **Lenguaje y Build:** Java 21, Maven (`war`)
- **Persistencia:** Jakarta Persistence 3.0 / Hibernate ORM 6.4.4 (`PostgreSQL` en ejecución, `SQLite` en tests de integración)
- **Web / Transporte:** Jakarta Servlet API 6.0 (Apache Tomcat 10.1+), Gson 2.14
- **Seguridad:** Auth0 Java JWT 4.6.2 (HS256) + BCrypt (`at.favre.lib:bcrypt`)
- **Logging y Documentación:** SLF4J + Logback, Swagger UI WebJar
- **Testing:** JUnit 5 (Jupiter)

---

## Arquitectura del proyecto

El proyecto sigue una arquitectura en 3 capas desacopladas mediante DTOs planos (`@Expose`):

```text
src/main/java/org/universidadJPA/
├── servlet/      # Capa HTTP: Servlets, parseo de query params, Gson y códigos de estado
├── filter/       # CorsFilter y AuthFilter (validación JWT en /api/*)
├── controller/   # Capa de negocio: validaciones, cálculos y orquestación
├── data/         # Capa DAO: EntityManagerUtil, DataGenerico y consultas JPQL agregadas
├── entities/     # Modelo de dominio JPA
├── dto/          # DTOs planos de entrada/salida, paginación y enums de estado
├── exceptions/   # AppException, AutenticacionException, RecursoNoEncontradoException, ReglaNegocioException
└── util/         # JwtUtil, PasswordUtil, HttpErrorUtil
```

---

## Requisitos previos (en una máquina nueva)

- **Git**
- **JDK 21** (por ejemplo Eclipse Temurin / OpenJDK 21)
- **Maven 3.9+** (o el Maven integrado de IntelliJ IDEA)
- **Apache Tomcat 10.1 o superior** (compatible con Jakarta Servlet 6.0)
- **PostgreSQL 14+** *(o bien **Docker** + **Docker Compose** si se ejecuta en contenedores)*

---

## Cómo ejecutarlo en otra máquina (paso a paso)

### 1. Clonar el repositorio

```bash
git clone <URL_DEL_REPOSITORIO>
cd UniversidadJPA
```

### 2. Preparar la base de datos PostgreSQL

Creá la base de datos y el usuario en PostgreSQL (ajustando usuario/contraseña según tu entorno):

```sql
CREATE USER admin_universidad WITH PASSWORD 'root';
CREATE DATABASE universidad_jpa OWNER admin_universidad;
```

> **Si la base de datos está vacía:** Podés restaurar un dump SQL propio (`psql -U admin_universidad -d universidad_jpa -f backup.sql`) o habilitar temporalmente `<property name="hibernate.hbm2ddl.auto" value="update"/>` en `src/main/resources/META-INF/persistence.xml` en el primer arranque para que Hibernate genere las tablas automáticamente (luego conviene quitarlo o comentarlo).

### 3. Configurar variables de entorno

Para desarrollo local, `src/main/resources/META-INF/persistence.xml` incluye valores por defecto (`localhost:5432/universidad_jpa`, `admin_universidad` / `root`).  
En cualquier otro entorno (u otra máquina con credenciales distintas), las siguientes variables de entorno sobreescriben automáticamente la configuración:

| Variable | Descripción | Valor por defecto (local) |
| :--- | :--- | :--- |
| `DB_URL` | URL JDBC de PostgreSQL | `jdbc:postgresql://localhost:5432/universidad_jpa` |
| `DB_USER` | Usuario de la base de datos | `admin_universidad` |
| `DB_PASS` | Contraseña de la base de datos | `root` |
| `HIBERNATE_DDL_AUTO` | Modo DDL de Hibernate (ej. `update` en primer arranque o `validate`) | *(sin definir)* |
| `JWT_SECRET` | Clave HMAC-SHA256 (mín. 32 caracteres en producción) | Clave dev local |
| `JWT_EXPIRATION_HOURS` | Duración del token JWT en horas | `8` |
| `FRONTEND_URL` | Orígenes CORS permitidos (separados por coma) | `http://localhost:4200,http://127.0.0.1:4200` |
| `APP_ENV` | Con `production`, oculta `detalleTecnico` en errores `500` | `development` |
| `API_PORT` | Puerto expuesto por Docker Compose en el host | `8080` |

Plantilla disponible en la raíz: `.env.example` (copiar como `.env` antes de levantar Docker).

> Nunca commitear archivos `.env` reales (están ignorados por `*.env` en `.gitignore`).

### 4. Compilar y ejecutar la aplicación

#### Opción A: Con IntelliJ IDEA (SmartTomcat)
1. Abrí la carpeta del proyecto en IntelliJ IDEA como proyecto Maven.
2. Verificá que el SDK del proyecto sea **Java 21**.
3. Si usás credenciales distintas a las de `persistence.xml`, agregá `DB_URL`, `DB_USER`, `DB_PASS` (y opcionalmente `JWT_SECRET`, `FRONTEND_URL`) en las variables de entorno de la configuración de **SmartTomcat**.
4. Ejecutá la Run Configuration **SmartTomcat** incluida en `.smarttomcat/UniversidadJPA` (Context Path: `/universidad`, Puerto: `8080`).

#### Opción B: Empaquetado WAR en Tomcat standalone
1. Compilá y empaquetá el `.war`:
   ```bash
   mvn package -DskipTests
   ```
2. *(Opcional)* Exportá las variables de entorno en `$CATALINA_HOME/bin/setenv.sh`:
   ```bash
   export DB_URL="jdbc:postgresql://localhost:5432/universidad_jpa"
   export DB_USER="admin_universidad"
   export DB_PASS="tu_password"
   export JWT_SECRET="$(openssl rand -base64 48)"
   export FRONTEND_URL="http://localhost:4200"
   ```
3. Copiá el WAR renombrado a `universidad.war` e iniciá Tomcat:
   ```bash
   cp target/UniversidadJPA-1.0-SNAPSHOT.war "$CATALINA_HOME/webapps/universidad.war"
   "$CATALINA_HOME/bin/startup.sh"
   ```

La API quedará disponible en:
`http://localhost:8080/universidad/api/...`

#### Opción C: Con Docker (sin instalar Java, Maven ni PostgreSQL en el host)
1. Creá el archivo `.env` a partir de la plantilla:
   ```bash
   cp .env.example .env
   ```
2. Editá `.env` con tus credenciales y una clave `JWT_SECRET` generada con `openssl rand -base64 48`.
3. Levantá los servicios (`api` + `db` PostgreSQL 16) usando `Dockerfile` y `docker-compose.yml`:
   ```bash
   docker compose up -d --build
   ```
4. Verificá estado y logs:
   ```bash
   docker compose ps
   docker compose logs -f api
   ```

---

## Verificación rápida

1. **Autenticación (`POST /api/auth/login`):**
   ```bash
   curl -s -X POST http://localhost:8080/universidad/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"email":"director@universidad.edu","password":"tu_password"}'
   ```
2. **Probar un endpoint protegido (ej. Dashboard):**
   ```bash
   curl -s http://localhost:8080/universidad/api/dashboard/resumen \
     -H "Authorization: Bearer <TOKEN_JWT>"
   ```

---

## Seguridad y roles (RBAC + Anti-IDOR)

Todas las rutas bajo `/api/*` (excepto `POST /api/auth/login` y `OPTIONS`) requieren el encabezado `Authorization: Bearer <token>`.

- **`DIRECTOR`:** Acceso completo a catálogos, usuarios, alumnos, inscripciones, becas, cuotas, pagos y dashboard.
- **`SECRETARIO`:** Lectura de catálogos; gestión operativa de alumnos, inscripciones, becas, cuotas, pagos, usuarios `ALUMNO_PADRE` y dashboard.
- **`ALUMNO_PADRE`:** Solo lectura de sus alumnos vinculados (`/api/alumnos/mis-alumnos` y endpoints con control Anti-IDOR por DNI/cuota).

---

## Ejecución de tests

Las pruebas de integración usan la unidad `UniversidadTestPU` (SQLite embebido con `hibernate.connection.pool_size=1`), por lo que **no requieren PostgreSQL corriendo** para ejecutarse.  
Para evitar sobrecarga de CPU/RAM, ejecutar **una clase de test por vez**:

```bash
mvn test-compile
mvn test -Dtest=DtoEnriquecimientoTest
mvn test -Dtest=FiltrosYLegajoIntegracionTest
mvn test -Dtest=ServletSeguridadYContratoTest
mvn test -Dtest=DashboardIntegracionYSeguridadTest
```

---

## Documentación técnica y de API

- **Guía de Integración API REST (Angular):** [Guia API_Universidad.md](src/docs/Guia%20API_Universidad.md)
- **Diagrama de Clases por Capas:** [Diagrama Clases Capas.md](src/docs/Diagrama%20Clases%20Capas.md)
- **Diagramas de Secuencia:** [Diagramas Secuencia.md](src/docs/Diagramas%20Secuencia.md)
- **Diagrama de DTOs:** [Diagrama DTOs.md](src/docs/Diagrama%20DTOs.md)
- **Capas y Responsabilidades:** [Guia Capas y Responsabilidades .md](src/docs/Guia%20Capas%20y%20Responsabilidades%20.md)
- **Manejo de Excepciones y Seguridad:** [Guia Excepciones JAVA.md](src/docs/Guia%20Excepciones%20JAVA.md)
- **Colecciones HTTP de prueba:** `src/test/*.http`
