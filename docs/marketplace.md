# PetMin Learn: cursos, temas y preguntas usadas

## Comportamiento implementado

- Jerarquía **curso → tema → subtema → pregunta**. Se conserva Inglés Básico y se incorporan RM y RV para organizar contenido nuevo.
- Administración en `/admin/contenido`, con creación de cursos, temas y subtemas y avance real de cada tema hacia 150 preguntas aprobadas.
- Los paquetes nuevos corresponden a un solo tema y necesitan exactamente **150 preguntas aprobadas**, asignadas a sus subtemas. Los paquetes anteriores y sus compras se conservan.
- La primera conexión de cada cuenta prepara una versión estable de **45 preguntas gratuitas**. El banco inicial conserva las 40 preguntas existentes y agrega cinco sobre el verbo to be. No se rellenan paquetes con preguntas ficticias.
- Cada pregunta tiene cuatro alternativas distintas y una respuesta correcta. Se mezclan las alternativas al preparar un reto con `SecureRandom`: la posición correcta se elige entre las tres diferentes de la anterior, sin recorrer un ciclo fijo. Los distractores también se mezclan.
- El reto conserva su selección y el orden de sus alternativas. Retomar un reto no lo vuelve a sortear. El botón de nuevo reto libre reemplaza el anterior; las preguntas que todavía no se respondieron no se gastan.
- Responder, incluso incorrectamente, registra la pregunta como **Usada**. Se puede corregir la pregunta dentro del mismo reto; no vuelve a ofrecerse en un reto nuevo. Los reintentos de red no duplican el uso ni los puntos.
- El historial pertenece a la **cuenta Firebase**, compartido entre sus teléfonos. No se ha introducido una identidad de niño distinta de la cuenta existente.
- Cada reto contiene preguntas del mismo curso y puede combinar sus temas y subtemas disponibles. Los contenidos comprados y la selección gratuita se deduplican por identificador y por enunciado normalizado.
- La tienda muestra cursos, paquetes, biblioteca, cantidades sin usar y hasta 100 preguntas usadas recientes. Comprar un paquete ya habilitado vuelve a mostrar un error; reintentar la misma orden sigue siendo idempotente.
- Los pagos siguen siendo **simulados**. No se ha configurado una pasarela de cobro real.

Cuando no quedan cinco preguntas nuevas disponibles, el juego informa el agotamiento y orienta a terminar retos pendientes o consultar la tienda. Esto no modifica el plan confirmado ni el respaldo por horario del ESP32. El servicio educativo no recibe acceso al dispensador.

## Persistencia y autenticación

Learn añade las tablas `subtemas`, `mobile_learners`, `mobile_quizzes` y `used_questions`, una relación opcional de subtema en preguntas y etiquetas de curso/tema en los paquetes. La migración es aditiva y no reemplaza archivos H2. El historial y las compras existentes no se borran.

Los nuevos endpoints `/api/v1/mobile/quiz`, `/answers` y `/progress` requieren el JWT Firebase. Las consultas se limitan al UID autenticado. Las reservas y respuestas concurrentes se serializan mediante bloqueo de la cuenta en base de datos; el historial exige unicidad por cuenta e identificador/enunciado. Los snapshots de las compras conservan su contenido aunque cambie el banco.

El reto libre usa su UUID de Learn para reservar la apertura. Antes de publicar MQTT se solicita `/api/v1/mobile/quizzes/{id}/opening-claim`: Learn comprueba la cuenta, el tipo de reto y sus cinco respuestas correctas, y concede la reserva una sola vez entre dispositivos. La app conserva además su reserva local. El servidor no controla el servo ni recibe credenciales MQTT. Si se pierde la confirmación de una reserva, no se fuerza una nueva apertura; esta política prioriza evitar duplicados.

Android conserva Room y MVVM. La instantánea de preguntas usa formato v3 para guardar identidad del reto, identidad de pregunta y orden de opciones; sigue leyendo los formatos v1 y v2. Una respuesta remota se confirma antes de avanzar o habilitar la apertura. Ante un fallo se ofrece reintentar la misma respuesta.

## Estado del contenido

Los temas muestran su cantidad real de preguntas; la estructura no implica que ya tengan 150. Para publicar un paquete nuevo hay que completar y aprobar las 150 preguntas de ese tema. Las 45 gratuitas constituyen el banco inicial disponible; RM y RV quedan preparados para ingresar y revisar su contenido.

Si una pregunta coincide con contenido que la cuenta ya utilizó, comprar otro paquete que la incluya no reinicia su uso. Los contadores de preguntas nuevas reflejan ese solapamiento.

## Vista previa y publicación

Vista local: `http://127.0.0.1:18083/contenido` y `/tienda`. Usa una copia cerrada de la base demo en `build/learn-marketplace/preview`, sin modificar la original. En la copia local no se configuró el inicio de sesión Firebase; se revisaron el panel y el catálogo público sin introducir credenciales.

Primero actualiza el servidor; después instala la app que registra las respuestas. El acceso SSH automático no está disponible: devolvió `Permission denied (publickey,password)`. No se solicitaron contraseñas.

En **PowerShell de Windows**:

```powershell
scp -P 2222 "C:\Users\Usuario\Downloads\Petmin-App\PetMin\build\learn-server\petmin-learn-update.tar.gz" patrick@179.66.140.229:~/
ssh -p 2222 patrick@179.66.140.229
```

Después de entrar y ver `patrick@srv2204537:~$`, ejecuta en **el servidor Linux**:

```bash
mkdir -p ~/petmin-learn-update
tar -xzf ~/petmin-learn-update.tar.gz -C ~/petmin-learn-update
sudo bash ~/petmin-learn-update/update-server.sh petmin-iot.duckdns.org
```

El actualizador conserva configuración y credenciales, respalda el JAR anterior y la base cerrada y actualiza únicamente el JAR. No usa la base local como base del servidor. No modifica MQTT, Node-RED ni firewall.

El APK correspondiente se entrega en `build/apk/PetMin-Learn-marketplace-debug.apk`. Actualizar sobre la app instalada conserva sus datos. El usuario indicó que lo instalará después; no se realizaron pruebas instrumentadas ni movimientos del servo en este cambio.

## Archivos principales

En Learn: `market/ContentController`, `ContentService`, `Subtema`, `MarketplaceBootstrap`, `MobileGameController`, `MobileGameService`, entidades/repositorios de cuentas, retos y preguntas usadas, y `QuestionOrder`; integración con `Pregunta`, formularios/mapper/servicio, `TemaRepository`, paquetes/modelos/controladores y navegación. Vistas `contenido`, `store/admin`, `store/shop`, formulario de preguntas, inicio y CSS/JS correspondientes. Pruebas nuevas en `market` y adaptación de las expectativas del banco inicial.

En Android: `LearnStoreRepository`, `OllamaChatRepository`, `OllamaQuizQuestion`, `MissionQuestions`, `LearnViewModel`, `MainActivity`, `LearnQuestionConsumptionTest` y la prueba HTTP instrumentada `LearnStoreRepositoryTest`.

## Verificación final

- Learn: **53 pruebas**, cero fallos, con Maven offline y empaquetado del JAR. Incluyen agotamiento de las 45 gratuitas, respuestas incorrectas y reintentos, concurrencia entre dispositivos, aislamiento por cuenta, cuatro alternativas, posiciones sin repetición consecutiva ni ciclo fijo, paquetes de 149/150/151 preguntas, conservación del uso tras editar y republicar y reserva única de apertura del reto libre entre teléfonos.
- Android: **202 pruebas unitarias** en la suite final, cero fallos; compilación de la app y del APK de pruebas instrumentadas. Lint: cero errores y 32 advertencias.
- Panel y tienda inspeccionados en escritorio y a 390 × 844. Sin desbordamiento horizontal. Los formularios se ajustaron después de la inspección visual.
- Se comprobó el arranque y la migración en una copia local del H2 existente, conservando el paquete anterior. No se importó esa copia al servidor.
- `git diff --check` pasó en los dos proyectos. El archivo de actualización contiene solo JAR, scripts de despliegue y sumas SHA-256; no contiene bases ni credenciales.
- Pendientes: ejecutar el actualizador en la sesión SSH del usuario, instalar el APK y verificar los flujos con Firebase real y el teléfono. No se ejecutaron las pruebas instrumentadas por decisión del usuario de instalar después.
