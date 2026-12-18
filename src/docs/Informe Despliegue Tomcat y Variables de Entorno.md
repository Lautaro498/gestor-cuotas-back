# Informe Técnico — Variables de Entorno, Compilación WAR y Despliegue en Tomcat

Este documento explica el ciclo completo de **UniversidadJPA** desde el código fuente hasta su ejecución real en Apache Tomcat (instalado en otra carpeta del sistema o dentro de un contenedor Docker): cómo se cargan las variables de entorno, cómo Maven compila y construye el `.war`, qué archivos viven dentro del `.war` y qué ocurre internamente cuando Tomcat arranca y atiende peticiones.

---

## 1. Cómo se levantan las variables de entorno (`EnvConfig`)

El proyecto **no guarda contraseñas ni URLs de base de datos en `persistence.xml`**. Toda la configuración externa pasa por una única clase utilitaria: `org.universidadJPA.util.EnvConfig`.

### 1.1. Orden de prioridad de resolución

Cuando cualquier clase llama a `EnvConfig.get("CLAVE")`, se consulta en este orden estricto (el primero que tenga un valor no vacío gana):

```mermaid
flowchart TD
    A["EnvConfig.get(CLAVE)"] --> B{"1. System.getenv(CLAVE)\n(Docker / Render / Railway / setenv.sh / Run Config)"}
    B -->|Encontrado| Z["Devuelve valor"]
    B -->|No existe| C{"2. System.getProperty(CLAVE)\n(Propiedad JVM -DCLAVE=valor)"}
    C -->|Encontrado| Z
    C -->|No existe| D{"3. Mapa cargado desde archivo .env\n(Solo desarrollo local)"}
    D -->|Encontrado| Z
    D -->|No existe| E["Devuelve null\n(usa default o lanza error si es obligatoria)"]
```

### 1.2. Cómo busca el archivo `.env` local (aunque Tomcat corra desde otra carpeta)

La primera vez que se carga la clase `EnvConfig` en memoria (`static final Map<String, String> DOTENV_VALUES`), ejecuta `localizarArchivoEnv()` buscando un archivo `.env` en este orden:

1. **Ruta explícita JVM (`-Denv.file=/ruta/al/.env`):** útil si querés apuntar manualmente a un `.env` ubicado en cualquier carpeta.
2. **Directorio de trabajo actual (`user.dir/.env`) y su carpeta padre (`user.dir/../.env`):**
   - En **IntelliJ SmartTomcat** o **Maven**, `user.dir` es la raíz del proyecto → encuentra `<proyecto>/.env` al instante.
   - Si corrés Tomcat manual desde `~/tomcat/bin`, `user.dir/..` es `~/tomcat` → encuentra `~/tomcat/.env` si lo pusiste ahí.
3. **Carpeta base de Tomcat (`catalina.base/.env` y `catalina.base/conf/.env`):** útil al desplegar un `.war` en un Tomcat independiente en otra carpeta del disco.
4. **Subiendo desde los `.class` compilados (`ProtectionDomain` hasta 6 niveles):** cuando IntelliJ ejecuta un **Tomcat nativo** apuntando al *exploded WAR* dentro de `<proyecto>/target/UniversidadJPA-1.0-SNAPSHOT/WEB-INF/classes`, `user.dir` es la carpeta de Tomcat, pero subiendo desde `WEB-INF/classes` `EnvConfig` llega hasta `<proyecto>/.env` y lo carga igual.

> **En Docker y servidores de producción:** `.dockerignore` excluye `.env`, por lo que nunca entra a la imagen. Todas las variables llegan por `System.getenv(...)` (prioridad #1), y nunca se depende de un archivo local.

### 1.3. Mapa de variables y clases que las consumen

| Variable | Clase que la lee | Obligatoria | Comportamiento si no está definida |
| :--- | :--- | :---: | :--- |
| `DB_URL` | `EntityManagerUtil` | Sí (`UniversidadPU`) | Lanza `IllegalStateException` explícita |
| `DB_USER` | `EntityManagerUtil` | Sí (`UniversidadPU`) | Lanza `IllegalStateException` explícita |
| `DB_PASS` | `EntityManagerUtil` | Sí (`UniversidadPU`) | Lanza `IllegalStateException` explícita |
| `HIBERNATE_DDL_AUTO` | `EntityManagerUtil` | No | No sobreescribe `hibernate.hbm2ddl.auto` (ej. `update` para crear tablas al inicio, `validate` en prod) |
| `JWT_SECRET` | `JwtUtil` | Recomendada en prod | Usa clave de desarrollo local |
| `JWT_EXPIRATION_MINUTES` | `JwtUtil` | No | Si se define (ej. `30`), tiene prioridad sobre horas |
| `JWT_EXPIRATION_HOURS` | `JwtUtil` | No | `8` horas por defecto |
| `FRONTEND_URL` | `CorsFilter` | No | `http://localhost:4200` y `http://127.0.0.1:4200` |
| `APP_ENV` | `HttpErrorUtil` | No | Si es `production`, oculta `detalleTecnico` en errores `500` |
| `ALLOW_SEED` | `SeedController` | No | Si es `false`, bloquea `POST /seed` (`409 Conflict`) |

> **Aislamiento de tests:** `EntityManagerUtil` solo inyecta `DB_URL`/`DB_USER`/`DB_PASS`/`HIBERNATE_DDL_AUTO` cuando la unidad de persistencia es `UniversidadPU`. Los tests JUnit 5 usan `UniversidadTestPU` (SQLite embebido definido en `src/test/resources/META-INF/persistence.xml`), por lo que jamás tocan tu PostgreSQL ni requieren `.env`.

---

## 2. Cómo sucede la compilación y el empaquetado con Maven

El `pom.xml` declara `<packaging>war</packaging>` y Java `21`. Al ejecutar:

```bash
mvn package -DskipTests
```

Maven ejecuta secuencialmente su ciclo de vida de construcción:

```mermaid
flowchart LR
    S1["1. resources\nCopia persistence.xml y logback.xml\na target/classes"] --> S2["2. compile\njavac (target 21) compila\nsrc/main/java -> target/classes/*.class"]
    S2 --> S3["3. test-compile\nCompila src/test/java\na target/test-classes (sin correrlos con -DskipTests)"]
    S3 --> S4["4. war:war (exploded)\nArma target/UniversidadJPA-1.0-SNAPSHOT/\ncon webapp + classes + lib"]
    S4 --> S5["5. war:war (empaquetado)\nComprime todo en\ntarget/UniversidadJPA-1.0-SNAPSHOT.war"]
```

### Diferencia entre las carpetas que ves en `target/`

- **`target/classes/`**: únicamente tus `.class` compilados y los recursos (`META-INF/persistence.xml`, `logback.xml`). Por sí sola **no sirve** para desplegar en Tomcat porque faltan las librerías (Hibernate, Gson, JWT, PostgreSQL) y `src/main/webapp/`.
- **`target/UniversidadJPA-1.0-SNAPSHOT/`** (*exploded WAR*): la aplicación web ya ensamblada y lista para desplegar, sin comprimir. Es lo que IntelliJ despliega rápidamente en modo desarrollo.
- **`target/UniversidadJPA-1.0-SNAPSHOT.war`**: exactamente la misma carpeta anterior comprimida en formato ZIP estándar (`.war` = *Web Application Archive*) para copiar fácilmente a cualquier Tomcat o contenedor Docker.

### Qué hace el `Dockerfile` multi-stage
En el `Dockerfile` se ejecutan dos etapas limpias:
1. **Etapa `build` (`maven:3.9-eclipse-temurin-21`):** descarga dependencias desde `pom.xml` y ejecuta `mvn -B package -DskipTests` para producir el `.war`.
2. **Etapa final (`tomcat:10.1-jdk21-temurin-jammy`):** descarta Maven y el código fuente `.java`, limpia `/usr/local/tomcat/webapps/*` y copia únicamente el `.war` compilado como `/usr/local/tomcat/webapps/universidad.war`.

---

## 3. Qué hay exactamente dentro del archivo `.war`

Un `.war` es un archivo ZIP (podés inspeccionarlo con `jar tf target/UniversidadJPA-1.0-SNAPSHOT.war`). Su estructura interna es la especificación estándar de Jakarta EE / Servlet 6.0:

```text
universidad.war
├── index.html                        # Pantalla de inicio (botones /seed, Swagger y URL API)
├── docs.html                         # Interfaz Swagger UI
├── openApi1.yaml / openApi2.yaml     # Especificaciones OpenAPI
├── META-INF/
│   └── MANIFEST.MF                   # Metadatos del paquete WAR
└── WEB-INF/                          # Carpeta PRIVADA (Tomcat nunca sirve su contenido por HTTP)
    ├── web.xml                       # Registro y orden de filtros: CorsFilter -> AuthFilter en /api/*
    ├── classes/                      # Classpath propio de la aplicación
    │   ├── logback.xml               # Configuración de logs (consola + ${catalina.base}/logs/universidad-app.log)
    │   ├── META-INF/
    │   │   └── persistence.xml       # Unidad UniversidadPU (entidades JPA + driver PostgreSQL, sin claves)
    │   └── org/universidadJPA/       # Todos los .class compilados (servlet, filter, controller, data, entities, dto, util, exceptions)
    └── lib/                          # Dependencias JAR de scope compile/runtime
        ├── hibernate-core-6.4.4.Final.jar
        ├── postgresql-42.7.15.jar
        ├── gson-2.14.0.jar
        ├── java-jwt-4.6.2.jar
        ├── bcrypt-0.10.2.jar
        ├── logback-classic-1.6.8.jar
        ├── swagger-ui-5.18.2.jar     # WebJar servido en /webjars/swagger-ui/5.18.2/...
        └── ... (dependencias transitivas)
```

### Qué NO entra nunca al `.war`
- **Código fuente `.java`** (solo entran los `.class` compilados en `WEB-INF/classes/`).
- **Tests (`src/test/` y JUnit 5):** tienen `<scope>test</scope>` en `pom.xml`.
- **`jakarta.servlet-api`:** tiene `<scope>provided</scope>` en `pom.xml` porque **el propio Tomcat ya provee esa librería** (incluirla dentro del `.war` provocaría conflictos de *classloader*).
- **Archivo `.env`:** no está dentro de `src/main/resources/` ni `src/main/webapp/`, así que nunca queda empaquetado en el `.war`.

---

## 4. Qué hace Tomcat al ejecutarse desde otra carpeta levantando el `.war`

Supongamos que instalaste Apache Tomcat 10.1 en `~/tomcat` (fuera de la carpeta de tu proyecto) y copiaste el archivo:

```bash
cp target/UniversidadJPA-1.0-SNAPSHOT.war ~/tomcat/webapps/universidad.war
```

Al ejecutar `~/tomcat/bin/catalina.sh run` (o `startup.sh`), ocurre esta secuencia interna:

```mermaid
sequenceDiagram
    autonumber
    participant Shell as Terminal / Docker
    participant Cat as catalina.sh (Tomcat)
    participant Host as WebappClassLoader (Tomcat)
    participant App as UniversidadJPA (Filtros/Servlets)
    participant Env as EnvConfig + EntityManagerUtil
    participant DB as PostgreSQL

    Shell->>Cat: ./bin/catalina.sh run
    Cat->>Cat: Detecta CATALINA_HOME/BASE y ejecuta bin/setenv.sh (si existe)
    Cat->>Cat: Lee conf/server.xml (abre conector HTTP en puerto 8080)
    Cat->>Host: Escanea webapps/ y encuentra universidad.war
    Host->>Host: Descomprime universidad.war -> webapps/universidad/
    Host->>Host: Define Context Path = "/universidad" (o "/" si es ROOT.war)
    Host->>App: Lee WEB-INF/web.xml -> registra CorsFilter y AuthFilter en /api/*
    Host->>App: Escanea WEB-INF/classes -> registra @WebServlet (/api/* y /seed)
    Host->>App: Carga WEB-INF/classes/logback.xml -> abre logs/universidad-app.log
    Cat-->>Shell: Server startup in [xxx] ms (listo en http://localhost:8080/universidad/)

    Note over Shell,DB: Al llegar la primera petición HTTP (ej. POST /universidad/seed o /api/auth/login)
    Shell->>App: HTTP Request
    App->>App: Pasa por CorsFilter -> AuthFilter (si /api/*) -> Servlet -> Controller -> Data
    App->>Env: EntityManagerUtil.getEntityManager() (inicialización lazy)
    Env->>Env: Lee DB_URL, DB_USER, DB_PASS (getenv -> -D -> .env)
    Env->>DB: Hibernate abre EntityManagerFactory y conecta por JDBC
    DB-->>App: Resultados SQL
    App-->>Shell: Respuesta JSON HTTP
```

### Detalles importantes al correr Tomcat desde otra carpeta

1. **El nombre del `.war` define la URL (Context Path):**
   - `webapps/universidad.war` → Tomcat crea `webapps/universidad/` y sirve en `http://localhost:8080/universidad/`.
   - `webapps/ROOT.war` → sirve directamente en la raíz `http://localhost:8080/`.
   - **Precaución al actualizar:** si ya existe la carpeta descomprimida `webapps/universidad/` y copiás un nuevo `universidad.war`, conviene detener Tomcat, borrar `webapps/universidad/` (la carpeta vieja) y luego copiar el nuevo `.war` para evitar archivos residuales.
2. **Dónde poner las variables de entorno en un Tomcat externo:**
   - **Opción recomendada (estándar Tomcat):** crear `~/tomcat/bin/setenv.sh` con `export DB_URL=...`, `export DB_USER=...`, `export DB_PASS=...`, `export JWT_SECRET=...` y darle `chmod +x`. Tomcat lo ejecuta automáticamente antes de levantar la JVM.
   - **Opción alternativa con `.env`:** colocar tu archivo `.env` en `~/tomcat/.env` o `~/tomcat/conf/.env` (o pasar `-Denv.file=/ruta/.env` en `CATALINA_OPTS`), y `EnvConfig` lo detectará automáticamente.
3. **Inicialización *lazy* de la base de datos:**
   - Tomcat puede arrancar en ~1 segundo sin conectarse todavía a PostgreSQL, porque `EntityManagerUtil` crea el `EntityManagerFactory` **en el primer request que toca la BD** (`POST /seed`, `POST /api/auth/login`, etc.).
   - Si falta `DB_URL`/`DB_USER`/`DB_PASS` o PostgreSQL está caído, el error se verá en esa primera petición (registrado con stack trace completo en los logs).
4. **Dónde revisar los logs:**
   - **Salida del servidor Tomcat:** en consola (si usaste `catalina.sh run` o `docker compose logs -f api`) o en `~/tomcat/logs/catalina.out` (si usaste `startup.sh`).
   - **Logs propios de la aplicación (SLF4J + Logback):** en `~/tomcat/logs/universidad-app.log` (configurado en `WEB-INF/classes/logback.xml` mediante `${catalina.base:-.}/logs`, con rotación diaria de 30 días).
