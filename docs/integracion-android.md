# PetMin Learn conectado con PetMin Android — versión de prueba

El banco web permite publicar paquetes con preguntas aprobadas. La tienda identifica a la misma cuenta de Firebase que usa la app. El checkout **simula** una aprobación o rechazo: no hay tarjetas, cobros, pasarela ni pagos reales.

## Demo local

La tienda demo está en **http://localhost:8081/tienda**. La administración de paquetes está en **http://localhost:8081/admin/paquetes** y el banco en **http://localhost:8081/admin/preguntas**. Ambas rutas requieren la cuenta `ADMIN` de la demo descrita en el [README](../README.md#acceso-administrativo).

El perfil `demo` utiliza `petminlearn-demo.mv.db`, separado del PostgreSQL que usa la ejecución principal en el puerto 8080. El banco inicial se carga mediante las migraciones existentes. El catálogo de paquetes de una demo nueva comienza vacío.

Para iniciar la demo cuando no esté ejecutándose, abre PowerShell en PetMin-Learn:

```powershell
.\tools\Run-Demo.ps1 -Build
```

El script toma la configuración pública del proyecto Firebase desde el archivo local ignorado `../PetMin/app/google-services.json`. La clave se pasa por una variable de entorno al servidor, sin escribirla en el código ni mostrarla en los logs. Usa Java 21 o posterior; el parámetro `-JavaHome` permite elegir su instalación.

## Probar el recorrido

1. En `/admin/paquetes`, selecciona un tema con 150 preguntas aprobadas. Escribe el nombre, descripción, precio de referencia y moneda para crear el paquete de prueba.
2. En `/tienda`, inicia sesión con **la misma cuenta de Firebase de PetMin Android**. No se envían contraseñas al servidor Learn: el SDK web las tramita con Firebase.
3. Elige **Comprar en modo de prueba** y después **Simular pago aprobado**. Una simulación rechazada no habilita preguntas.
4. Instala el APK actualizado. En **Juego → Conectar con PetMin Learn**, elige el tipo de conexión.
5. Para emulador, guarda `http://10.0.2.2:8081`.
6. Para teléfono físico conectado por USB con depuración habilitada, prepara el túnel:

```powershell
adb reverse tcp:8081 tcp:8081
```

Luego guarda `http://127.0.0.1:8081` mediante **Usar teléfono por USB**.
7. Pulsa **Nuevo reto libre** o reintenta la preparación del reto. El servidor selecciona cinco preguntas de los paquetes habilitados para esa cuenta.
8. Repite la compra con resultado rechazado o usa otra cuenta sin compra aprobada: el servidor debe negar las preguntas. La app muestra el error y no sustituye ese fallo por preguntas locales.

La demo no escucha en la red Wi-Fi. HTTP solo se admite en Android debug para loopback, USB o el alias del emulador. Las conexiones remotas requieren HTTPS. El tutor Ollama sigue usando su configuración independiente.

## Garantías de la implementación

- La API valida la firma del ID token de Firebase con claves públicas de Google, su proyecto, emisor, audiencia, expiración, sujeto y tiempos de autenticación. El proyecto esperado es `petmin-eb99b`; no se necesitan claves privadas de una cuenta de servicio.
- El UID se obtiene del token validado, nunca de un campo enviado para elegir al comprador.
- Crear una orden solo la deja pendiente. La confirmación de prueba y la lectura de preguntas comprueban su propietario.
- Las órdenes guardan modo `DEMO`, importe y moneda del paquete. Repetir el identificador de solicitud no crea otra orden; repetir la misma confirmación es idempotente.
- Deshabilitar `petmin.store.demo-enabled` impide confirmar compras simuladas y excluye sus habilitaciones. No se convierten en pagos reales al cambiar el perfil.
- El catálogo público solo muestra metadatos. Las preguntas y respuestas correctas se entregan únicamente a cuentas habilitadas. Es un juego educativo con corrección en el cliente, no una evaluación académica protegida contra manipulación del dispositivo.
- Publicar un paquete guarda una copia estable del contenido aprobado. Editar o borrar una pregunta del banco después no altera un paquete ya publicado. Publica otro paquete para distribuir una revisión.
- La app usa la API para los retos nuevos, sin fallback local cuando faltan permisos o falla el servidor. Las misiones anteriores conservan sus preguntas guardadas.
- El formato de preguntas guardadas admite ahora tres o cuatro alternativas y sigue leyendo las misiones de formato anterior. Se mantienen Room v9, los puntos únicos, el avance por selección y los sonidos existentes.
- Las compras no envían órdenes al ESP32. Los retos de comida conservan su flujo anterior; el horario confirmado en la placa sigue siendo el respaldo independientemente de las compras o de la disponibilidad de Learn.
- La administración web continúa limitada al equipo local y sus formularios incorporan CSRF. No exponer este prototipo directamente a Internet ni tratar el checkout simulado como una integración de cobro.

## Archivos principales

En PetMin Android:
- `data/learn/LearnStoreConfig.kt`, `LearnStoreRepository.kt`.
- `data/ollama/OllamaChatRepository.kt`, `data/MissionQuestions.kt`, `MainActivity.kt`.
- `ui/components/LearnStoreSettings.kt`.
- `viewmodel/LearnViewModel.kt` y `PetMinViewModelFactory.kt`: inicio sin preguntas de ejemplo antes de validar los paquetes.
- Pruebas: `LearnStoreConfigTest.kt`, `PurchasedQuizSourceTest.kt`, `MissionQuestionsTest.kt`, `LearnStoreRepositoryTest.kt`, `PetMinNavigationTest.kt`.

En PetMin-Learn:
- `store/StorePackage.java`, `PurchaseOrder.java`, sus repositorios, `StoreModels.java`, `StoreService.java`, `StoreApiController.java`, `StoreSecurityConfig.java`, `StoreWebController.java`.
- Plantillas `store/admin.html`, `store/shop.html`, navegación y recursos `static/shop/`.
- `pom.xml`, `application.properties`, `application-demo.properties`, `tools/Run-Demo.ps1`.
- Pruebas: `StoreIntegrationTest.java`, `FirebaseTokenValidationTest.java` y adecuación CSRF de las pruebas MVC existentes.

## Validación

- PetMin-Learn: 33 pruebas correctas y JAR empaquetado. Las pruebas usan H2 en memoria; no generan compras en la base real.
- Android: 177 pruebas unitarias correctas; APK principal e instrumentado compilados. Lint: 0 errores y 33 advertencias.
- Sintaxis del módulo JavaScript verificada con Node.
- Demo real: tienda HTTP 200, configuración Firebase disponible, catálogo inicialmente vacío y API de preguntas HTTP 401 sin autenticación.
- Revisión visual en el navegador de la tienda y del formulario de paquetes. No se introdujeron credenciales ni se crearon compras desde el navegador.
- No había teléfono ni emulador conectado. La compra con una cuenta real de Firebase y el recorrido visual completo en el dispositivo quedan pendientes. No se realizaron cobros ni se enviaron órdenes físicas.

Referencias: [verificación de ID tokens de Firebase](https://firebase.google.com/docs/auth/admin/verify-id-tokens), [JWT en Spring Security](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html), [SDK web de Firebase](https://firebase.google.com/docs/web/setup).
