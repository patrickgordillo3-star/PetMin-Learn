# PetMin Learn

Plataforma web MVC para administrar cursos, temas y subtemas, publicar paquetes de 150 preguntas y preparar asignaciones de refuerzo para estudiantes. Las consignas y explicaciones del banco están en español; las alternativas permanecen en inglés cuando ese es el contenido que se practica, con una experiencia breve y guiada inspirada en aplicaciones de aprendizaje.

## Ejecutar con Docker

En Windows, instala Docker Desktop con WSL 2 y ábrelo antes de ejecutar los comandos. Usa PowerShell en la raíz del repositorio clonado. Java y Maven vienen dentro de la imagen de compilación. [Instalar Docker Desktop en Windows](https://docs.docker.com/desktop/setup/install/windows-install/).

```powershell
docker compose version
Copy-Item .env.example .env
notepad .env
```

Asigna una contraseña propia a `POSTGRES_PASSWORD` antes de guardar. El archivo `.env` es local y está excluido de Git. Si tienes datos de la versión anterior, sigue primero [Migrar una base H2 existente](#migrar-una-base-h2-existente). Para una instalación nueva, inicia ambos servicios.

```powershell
docker compose up --build -d
docker compose ps
docker compose logs -f app
```

Abre [la tienda de PetMin Learn](http://localhost:8080) cuando Spring Boot termine de iniciar. Si el puerto está ocupado, cambia `PETMIN_PORT` en `.env`.

Compose levanta Spring Boot con Java 21 y PostgreSQL 17 en la misma red. PostgreSQL usa el volumen `postgres_data` y solo es accesible desde la red de Compose. En una base nueva, Spring Boot carga el banco gratuito de 45 preguntas. Para aplicar cambios locales, vuelve a ejecutar `docker compose up --build -d`. `docker compose down` conserva el volumen. `docker compose down -v` elimina la base y sus datos.

Para comprobar HTTP y los registros guardados en PostgreSQL, sal de los logs con Ctrl+C y ejecuta estos comandos. En una instalación nueva deben devolver `200` y `45` respectivamente. Ajusta el puerto, usuario o base en los comandos si cambiaste los valores de `.env`.

```powershell
(Invoke-WebRequest -UseBasicParsing http://localhost:8080/tienda).StatusCode
docker compose exec -T db psql -U petminlearn -d petminlearn -Atc "SELECT COUNT(*) FROM preguntas"
```

### Acceso administrativo

La tienda abre en `/` y `/tienda`. El rol `ADMIN` permite entrar al panel en `/admin` y gestionar cursos, preguntas, paquetes, docentes, aulas, estudiantes y asignaciones. El formulario está en `/admin/login`. Las cuentas de la tienda siguen iniciando sesión con Firebase.

Para habilitar tu cuenta local, genera un hash BCrypt en PowerShell. El comando te pedirá la contraseña y devolverá una línea con el formato `admin:hash`.

```powershell
docker run --rm -it httpd:2.4-alpine htpasswd -nBC 12 admin
```

En `.env`, configura `PETMIN_ADMIN_USERNAME=admin` y `PETMIN_ADMIN_PASSWORD_HASH` con el texto que aparece después de `admin:`, entre comillas simples para que Compose conserve los signos `$`. Ejecuta `docker compose up --build -d`. La aplicación guarda el usuario, hash BCrypt y rol en `public.admin_users` la primera vez. Un arranque posterior conserva la cuenta de la base. Una vez creada, puedes quitar ambas variables de `.env` y abrir [el panel administrativo](http://localhost:8080/admin). Para la demo, puedes crear su propia cuenta usando `.env.demo`.

El panel web usa sesión. Para un cliente de la API, envía un JSON con `username` y `password` a `POST /api/v1/admin/auth/token`. Usa el `accessToken` de la respuesta como `Authorization: Bearer <token>` en `GET /api/v1/admin/me` o `GET /api/v1/admin/paquetes`. El JWT administrativo dura 15 minutos. Configura `PETMIN_ADMIN_JWT_SECRET` con al menos 32 bytes aleatorios en Base64 para conservar los tokens vigentes tras un reinicio. Si se deja vacío, la aplicación genera una clave nueva por arranque.

### Conectar DBeaver en Windows

En el `.env` del proyecto principal, habilita `COMPOSE_FILE=compose.yaml;compose.dbeaver.yaml` y ejecuta `docker compose up -d --wait`. Compose publica PostgreSQL solo en el equipo local. En DBeaver, crea una conexión PostgreSQL con host `127.0.0.1`, puerto `5433`, base y usuario `petminlearn`, y la contraseña `POSTGRES_PASSWORD` de `.env`. Si cambiaste `POSTGRES_DB`, `POSTGRES_USER` o `PETMIN_DB_PORT`, usa esos valores.

En el navegador de DBeaver, abre **petminlearn → Esquemas → public → Tablas**. Si aparece la base `postgres`, edita la conexión, cambia el campo **Base de datos** a `petminlearn` y vuelve a conectarte. Puedes confirmar la conexión con `SELECT current_database(), count(*) FROM public.preguntas;`.

## Migrar una base H2 existente

1. Detén la aplicación que usa H2 y guarda una copia de `petminlearn.mv.db`. Si el archivo está en otro equipo, trae ese respaldo al tuyo. Cada clon comienza sin ese archivo.
2. Prepara `.env` como en la sección anterior. Si ya levantaste esta instalación con el banco inicial o tienes datos en PostgreSQL, ejecuta `docker compose stop app` y añade `COMPOSE_PROJECT_NAME=petmin-learn-import` a `.env` para usar un volumen nuevo. Usa un nombre de proyecto disponible y mantenlo para los siguientes comandos.
3. Monta una **copia** en modo de solo lectura. El ejemplo usa la carpeta Descargas de Windows. Ajusta la ruta al respaldo antes de ejecutar el comando.

```powershell
New-Item -ItemType Directory -Force data | Out-Null
Copy-Item -LiteralPath "$env:USERPROFILE\Downloads\petminlearn.mv.db" -Destination .\data\petminlearn.mv.db
$respaldo = (Resolve-Path .\data\petminlearn.mv.db).Path
docker compose up -d --wait db
docker compose build app
docker compose run --rm --volume "${respaldo}:/migration/petminlearn.mv.db:ro" app --spring.profiles.active=migrate-h2 --server.address=127.0.0.1 --server.port=0
```

En Linux o macOS, usa `mkdir -p data`, `cp petminlearn.mv.db data/petminlearn.mv.db` y `respaldo="$PWD/data/petminlearn.mv.db"`. Los comandos de Docker son iguales. Conserva el respaldo fuera de Git. Si la base H2 tiene credenciales distintas de `sa` y contraseña vacía, configura `H2_SOURCE_USER` y `H2_SOURCE_PASSWORD` en la sesión y agrega `-e H2_SOURCE_USER -e H2_SOURCE_PASSWORD` antes de `app` en el comando de importación.

4. Cuando la importación termine correctamente, revisa los recuentos por tabla y arranca Spring Boot.

```powershell
docker compose up -d
docker compose logs -f app
```

La importación copia IDs, relaciones, preguntas, cuentas y progreso local del juego, compras y marcas de inicialización. Verifica los conteos y ajusta las secuencias antes de confirmar la transacción. Si falla, PostgreSQL revierte las filas copiadas y puedes reintentar tras corregir el error. La base de destino debe estar vacía. Al volver a iniciar, Spring Boot aplica las actualizaciones de catálogo que falten según las marcas importadas.

### Demo separada en Windows

Para probar compras simuladas o importar `petminlearn-demo.mv.db`, usa un proyecto Compose propio, con otro volumen y otro puerto. Copia `.env.example` a `.env.demo` y asigna una contraseña propia. Configura `POSTGRES_DB=petminlearn_demo`, `PETMIN_PORT=8081` y `PETMIN_STORE_DEMO_ENABLED=true`. Si vas a iniciar sesión en la tienda, configura también `PETMIN_FIREBASE_API_KEY`.

Si ya tienes un respaldo demo, cierra la aplicación H2 y ejecuta la importación antes de iniciar la demo Docker.

```powershell
New-Item -ItemType Directory -Force data | Out-Null
Copy-Item -LiteralPath "$env:USERPROFILE\Downloads\petminlearn-demo.mv.db" -Destination .\data\petminlearn-demo.mv.db
$respaldoDemo = (Resolve-Path .\data\petminlearn-demo.mv.db).Path
docker compose --env-file .env.demo -p petmin-learn-demo up -d --wait db
docker compose --env-file .env.demo -p petmin-learn-demo build app
docker compose --env-file .env.demo -p petmin-learn-demo run --rm --volume "${respaldoDemo}:/migration/petminlearn.mv.db:ro" app --spring.profiles.active=migrate-h2 --server.address=127.0.0.1 --server.port=0
```

Para una demo nueva o después de importar el respaldo demo, inicia el proyecto y abre [http://localhost:8081/tienda](http://localhost:8081/tienda).

```powershell
docker compose --env-file .env.demo -p petmin-learn-demo up --build -d
docker compose --env-file .env.demo -p petmin-learn-demo ps
```

Puedes apagar la demo con `docker compose --env-file .env.demo -p petmin-learn-demo stop`. El volumen demo se conserva y el proyecto principal sigue funcionando. Para volver a iniciarla, usa `up -d` con el mismo archivo y nombre de proyecto.

El archivo `.trace.db` es un log de H2. La importación solo necesita el archivo `.mv.db`.

## Desarrollo sin Docker y futuro VPS

Para ejecutar Spring Boot desde el IDE o con `mvn spring-boot:run`, usa Java 21, Maven 3.6.3 o posterior y configura `PETMIN_DB_URL`, `PETMIN_DB_USER` y `PETMIN_DB_PASSWORD` para una instancia PostgreSQL accesible desde tu equipo.

La referencia para un futuro VPS con Debian 13 está en [el perfil de servidor](docs/publicacion-servidor.md). El perfil `server` requiere autenticación administrativa y está pensado para un proxy HTTPS delante del puerto local de la aplicación.

## Pruebas

```powershell
mvn test
```

La suite verifica reglas y operaciones del servicio con Mockito, consultas y persistencia JPA, la carga inicial de 40 preguntas/8 temas y los módulos MVC, incluido un flujo de asignación automática pendiente. Las pruebas usan una base H2 en memoria y no acceden al archivo de base persistente.

## Arquitectura

- `controller`: recibe formularios y prepara las vistas Thymeleaf de preguntas, docentes, aulas, estudiantes y asignaciones.
- `service`: concentra las operaciones y reglas del banco y las asignaciones.
- `repository`: interfaces Spring Data JPA.
- `entity`: asignatura, tema, pregunta, docente, aula, estudiante, asignación y relación de preguntas asignadas.
- `dto`: formularios validados y vistas sin exponer la respuesta correcta en la experiencia de asignación.
- `mapper`: transforma entidades a DTO.
- `exception`: error de recurso no encontrado y manejo MVC centralizado.
- `config`: carga inicial versionada y configuración de la aplicación.
- `templates` y `static`: vistas Thymeleaf y estilos responsivos.

La relación de datos del banco es `Asignatura 1 → N Tema 1 → N Pregunta`. La parte educativa agrega `Docente 1 → N Aula`, `Aula 1 → N Estudiante`, `Estudiante 1 → N AsignacionRefuerzo` y `AsignacionRefuerzo 1 → N PreguntaAsignada → 1 Pregunta`. Cada asignación conserva las preguntas exactas y el orden de presentación. Solo se asignan preguntas aprobadas, sin repetirlas dentro de una asignación; las nuevas quedan `PENDIENTE`. Si no hay suficientes preguntas, se muestra un error y no se guarda.

El banco gratuito inicial tiene 45 preguntas en nueve temas: conserva las 40 preguntas originales y añade cinco sobre el verbo to be. Cada cuenta recibe una versión estable de esas 45 preguntas; no se consumen al descargar, sino al responder. La entrega completa agrega aritmética en RM y comprensión de textos en RV, junto con los nueve temas de inglés: once paquetes de 150 preguntas. La importación conserva las 45 preguntas originales y el historial existente. La selección de temas sigue una progresión desde saludos, colores y vocabulario hasta verbos y oraciones sencillas. Cada tema mezcla traducción, reconocimiento de palabras, comprensión de frases y ejercicios de completar. Las revisiones pedagógicas usan marcas de migración versionadas: actualizan en su lugar preguntas sin referencias y conservan como rechazadas las versiones antiguas asignadas, creando una fila nueva aprobada para cada revisión. La versión `ingles-basico-revision-pedagogica-v5` ajusta distractores y dificultades; `ingles-basico-redaccion-natural-v6` adapta algunas consignas a primaria; `ingles-basico-vocabulario-directo-v7` uniforma las traducciones de vocabulario con «¿Cómo se dice … en inglés?». Las migraciones no eliminan estudiantes, docentes, aulas, asignaciones ni filas históricas. También se usa versionado seguro al editar desde el banco una pregunta que ya aparece en una asignación.

La gestión educativa está en `/admin/docentes`, `/admin/aulas`, `/admin/estudiantes` y `/admin/asignaciones`. Al elegir preguntas se muestra el enunciado en español y las opciones de inglés, sin indicar cuál es correcta. La integración Android incorpora una API protegida por Firebase y una tienda de paquetes en modo de prueba. Las asignaciones de estudiantes siguen sin registrar respuestas ni resultados académicos. La alimentación física funciona fuera del alcance de este módulo; no se altera ni depende de estas asignaciones. El perfil local escucha solo en `127.0.0.1`. Para publicar con HTTPS y administración protegida, usa el [perfil de servidor](docs/publicacion-servidor.md); no expongas el perfil local directamente.

Las relaciones nuevas se agregan mediante el esquema JPA con `ddl-auto=update`. Para la tienda y la API Android, consulta [la guía de integración](docs/integracion-android.md). El perfil demo usa el puerto 8081 y una base H2 de prueba independiente; el checkout no cobra dinero. El registro de respuestas académicas sigue fuera de esta integración. No se implementan Ollama, horarios, alimentación ni comunicación con el ESP32 en esta etapa.

Las preguntas agregadas manualmente se guardan como `MANUAL` y `APROBADA`. Las 40 preguntas iniciales también usan esos valores.


## Tienda y juego Android (demo)

### Publicar los 12 paquetes del catálogo

Agrega estas variables al `.env` del proyecto para publicar los 11 paquetes de Inglés Básico, Razonamiento Matemático y Razonamiento Verbal junto al de Cuidado responsable de mascotas:

```dotenv
PETMIN_CATALOG_IMPORT_ENABLED=true
PETMIN_CATALOG_DEMO_PRICE=25.00
```

En PowerShell ejecuta `docker compose up -d app` y abre [Explorar cursos](http://127.0.0.1:8080/tienda#explorar). Cada paquete ofrece 150 preguntas. El precio de referencia de los 11 paquetes se fija al publicarlos por primera vez. El de mascotas usa su propia configuración y se publica a S/ 10.00 por defecto. La carga conserva las preguntas, compras y progreso existentes y se registra una sola vez en PostgreSQL.

### Probar una compra simulada en Windows

1. En el `.env` principal configura `PETMIN_STORE_DEMO_ENABLED=true` y `PETMIN_FIREBASE_API_KEY` con la clave pública del proyecto Firebase `petmin-eb99b`. En PowerShell ejecuta `docker compose up --build -d`.
2. En [la tienda](http://127.0.0.1:8080/tienda), inicia sesión con la cuenta que usas en PetMin Android. Abre un tema en **Explorar cursos** y pulsa **Solicitar compra de prueba**. La solicitud queda pendiente en **Mi biblioteca**. La simulación no solicita tarjeta ni genera cobros.
3. Con la cuenta administrativa, entra a [Órdenes](http://127.0.0.1:8080/admin/ordenes) y busca la referencia que aparece en la tienda. Elige **Aprobar** o **Rechazar**. El sistema registra qué administrador decidió y cuándo.
4. En la tienda pulsa **Actualizar estado**. Al aprobar, el paquete aparece en la biblioteca de la cuenta que lo solicitó y queda disponible para retos nuevos en Android. Al rechazar, el cliente puede volver a solicitar el paquete.

El [panel de administración](http://127.0.0.1:8080/admin) muestra paquetes publicados, simulaciones pendientes, órdenes aprobadas y clientes con al menos una orden aprobada. Son indicadores de actividad de prueba. Para conectar Android en otra máquina, consulta [la guía de integración](docs/integracion-android.md). Para publicar la demo con HTTPS, sigue [la guía para Debian 13](docs/publicacion-servidor.md).

### Probar un pago con Mercado Pago en Windows

En un entorno de prueba independiente, establece `PETMIN_STORE_DEMO_ENABLED=false` y configura `PETMIN_FIREBASE_API_KEY` del proyecto `petmin-eb99b` y `PETMIN_MP_TEST_ACCESS_TOKEN` de un vendedor de prueba de Perú. Copia el token desde **Credenciales de prueba** de Checkout Pro. Learn verifica el país y que la cuenta sea de prueba antes de crear una orden. Al desactivar la simulación local, sus paquetes dejan de habilitar preguntas temporalmente.

1. Ejecuta `docker compose up --build -d`. Abre [Conectar mi cuenta](http://127.0.0.1:8080/tienda#cuenta) e ingresa con el mismo correo y contraseña de PetMin Android.
2. En **Explorar cursos**, abre un tema en soles y elige **Pagar con Mercado Pago**. Pulsa **Copiar enlace de prueba** y pégalo en una ventana de incógnito. Elige **Sin cuenta de Mercado Pago → Tarjeta**. Usa una tarjeta de prueba con el titular `APRO` y el correo de sandbox que muestra la tienda si el formulario lo pide. Si Mercado Pago dice que una de las partes es de prueba, cierra las ventanas privadas anteriores y abre el enlace en una nueva sin iniciar sesión en Mercado Pago. [Guía oficial de compras de prueba](https://www.mercadopago.com.pe/developers/en/docs/checkout-pro-orders/integration-test-introduction) · [Tarjetas de prueba](https://www.mercadopago.com.pe/developers/es/docs/checkout-pro-orders/integration-test/test-purchase-with-card?scope=prod).
3. Regresa a la tienda. Puedes pulsar **Verificar pago**. Cuando Mercado Pago acredita el monto correcto, el paquete aparece en **Mi biblioteca** y sus preguntas se incorporan al banco de esa cuenta en Android. Si ya había un reto en curso, sus preguntas se conservan y el banco ampliado se usa al generar uno nuevo.

El servidor también consulta órdenes pendientes recientes en segundo plano. Para recibir notificaciones directas en un entorno público con HTTPS, configura `PETMIN_MP_WEBHOOK_SECRET` y registra `/api/v1/payments/mercadopago/webhook` en el entorno de prueba para el evento **Order (Mercado Pago)**. Los tokens de Mercado Pago y el secreto del webhook se quedan en el servidor. [Notificaciones de Checkout Pro](https://www.mercadopago.com.pe/developers/es/docs/checkout-pro-orders/notifications).

El curso **Cuidado de las mascotas** aparece en **Explorar cursos** con un paquete de 150 preguntas para niños de 6 a 12 años. Al iniciar, Spring Boot publica el paquete una sola vez con un precio de referencia de S/ 10.00. Puedes elegir otro precio con `PETMIN_CATALOG_PETS_DEMO_PRICE` antes de la primera publicación o desactivar la carga con `PETMIN_CATALOG_PETS_ENABLED=false`. El catálogo se puede consultar sin una cuenta de Firebase.

El paquete abarca alimentación, higiene, trato respetuoso, juego, señales de alerta y responsabilidad. Los ejercicios sobre accidentes o malestar enseñan cuándo avisar a un adulto. [CDC, cuidados de higiene alrededor de animales](https://www.cdc.gov/healthy-pets/about/) · [AVMA, cuidado responsable](https://ebusiness.avma.org/files/productdownloads/PetOwnershipPPTNotes-English.pdf).

Para la demo con PostgreSQL, sigue [Demo separada en Windows](#demo-separada-en-windows). Crea un paquete en [el panel de paquetes](http://localhost:8081/admin/paquetes) con la cuenta administrativa de la demo y usa [la tienda](http://localhost:8081/tienda) con la misma cuenta de Firebase de la app. Las compras son simuladas. La [guía de integración](docs/integracion-android.md) incluye el comando anterior para ejecutar la demo H2 sin Docker.


Consulta [cursos, paquetes de 150 preguntas y banco gratuito de 45](docs/marketplace.md) para el flujo, las pruebas y la publicación del marketplace.

Consulta [el catálogo completo y el panel de aprendizaje](docs/catalogo-completo.md) para la entrega de once temas, sus 58 pruebas y el procedimiento de publicación.
