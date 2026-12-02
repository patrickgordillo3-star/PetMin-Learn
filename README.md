# PetMin Learn

Plataforma web MVC para administrar cursos, temas y subtemas, publicar paquetes de 150 preguntas y preparar asignaciones de refuerzo para estudiantes. Las consignas y explicaciones del banco están en español; las alternativas permanecen en inglés cuando ese es el contenido que se practica, con una experiencia breve y guiada inspirada en aplicaciones de aprendizaje.

## Requisitos

- Java 21.
- Apache Maven 3.6.3 o posterior.

## Ejecutar

1. Instala Java 21 y Apache Maven 3.6.3 o posterior.
2. Abre PowerShell en la carpeta del proyecto (`C:\petmin learn`).
3. Compila el proyecto y descarga sus dependencias:

```powershell
mvn clean package
```

4. Inicia la aplicación:

```powershell
mvn spring-boot:run
```

Abre [http://localhost:8080](http://localhost:8080). La página principal muestra el resumen. Desde la navegación puedes administrar el banco de preguntas (`/preguntas`), docentes (`/docentes`), aulas (`/aulas`), estudiantes (`/estudiantes`) y asignaciones (`/asignaciones`). Para preparar un refuerzo, crea una asignación para un estudiante y elige preguntas aprobadas del banco.

La base H2 se guarda como `petminlearn.mv.db` en la carpeta del proyecto. La marca `ingles-basico-v1` evita repetir la carga inicial, incluso si más adelante se eliminan todas las preguntas. La migración versionada de enunciados en español actualiza el texto inicial sin reiniciar la base ni borrar preguntas. El archivo de base de datos está excluido de Git.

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

La interfaz para docentes está en `/docentes`, `/aulas`, `/estudiantes` y `/asignaciones`. Al elegir preguntas se muestra el enunciado en español y las opciones de inglés, sin indicar cuál es correcta. La integración Android incorpora una API protegida por Firebase y una tienda de paquetes en modo de prueba. Las asignaciones de estudiantes siguen sin registrar respuestas ni resultados académicos. La alimentación física funciona fuera del alcance de este módulo; no se altera ni depende de estas asignaciones. El perfil local escucha solo en `127.0.0.1`. Para publicar con HTTPS y administración protegida, usa el [perfil de servidor](docs/publicacion-servidor.md); no expongas el perfil local directamente.

Las relaciones nuevas se agregan mediante el esquema JPA con `ddl-auto=update`; no borres el archivo H2 existente. Para la tienda y la API Android, consulta docs/integracion-android.md. El perfil demo usa el puerto 8081 y una base de prueba independiente; el checkout no cobra dinero. El registro de respuestas académicas sigue fuera de esta integración. No se implementan Ollama, horarios, alimentación ni comunicación con el ESP32 en esta etapa.

Las preguntas agregadas manualmente se guardan como `MANUAL` y `APROBADA`. Las 40 preguntas iniciales también usan esos valores.


## Tienda y juego Android (demo)

Consulta [la guía de integración](docs/integracion-android.md). Inicia con tools/Run-Demo.ps1 -Build. Crea un paquete en http://localhost:8081/paquetes y usa http://localhost:8081/tienda con la misma cuenta de Firebase de la app. Las compras son simuladas.


Consulta [cursos, paquetes de 150 preguntas y banco gratuito de 45](docs/marketplace.md) para el flujo, las pruebas y la publicación del marketplace.

Consulta [el catálogo completo y el panel de aprendizaje](docs/catalogo-completo.md) para la entrega de once temas, sus 58 pruebas y el procedimiento de publicación.
