# PetMin Learn conectado con PetMin Android — versión de prueba

El banco web permite publicar paquetes con preguntas aprobadas. La tienda identifica a la misma cuenta de Firebase que usa la app. En modo simulado, la tienda crea una solicitud y un administrador la revisa. La compra simulada no solicita tarjeta ni genera cobros.

## Demo local

La tienda demo está en **http://localhost:8081/tienda**. La administración de paquetes está en **http://localhost:8081/admin/paquetes** y el banco en **http://localhost:8081/admin/preguntas**. Ambas rutas requieren la cuenta `ADMIN` de la demo descrita en el [README](../README.md#acceso-administrativo).

Con Docker y PostgreSQL, sigue [la prueba principal en Windows](../README.md#probar-una-compra-simulada-en-windows) y usa el puerto 8080 en los pasos de Android. El perfil `demo` sin Docker usa `petminlearn-demo.mv.db` y el puerto 8081.

Para iniciar la demo cuando no esté ejecutándose, abre PowerShell en PetMin-Learn:

```powershell
.\tools\Run-Demo.ps1 -Build
```

El script toma la configuración pública del proyecto Firebase desde el archivo local ignorado `../PetMin/app/google-services.json`. La clave se pasa por una variable de entorno al servidor, sin escribirla en el código ni mostrarla en los logs. Usa Java 21 o posterior; el parámetro `-JavaHome` permite elegir su instalación.

## Probar el recorrido

1. Usa un paquete publicado como **Cuidado de las mascotas** o publica otro desde `/admin/paquetes` con un tema de 150 preguntas aprobadas.
2. En `/tienda`, inicia sesión con **la misma cuenta de Firebase de PetMin Android**. El SDK web envía las credenciales directamente a Firebase. Si quieres probar Checkout Pro y la entrega al mismo UID, sigue [la guía de Mercado Pago](../README.md#probar-un-pago-con-mercado-pago-en-windows).
3. Pulsa **Solicitar compra de prueba**. Con la cuenta ADMIN, entra a `/admin/ordenes` y aprueba la referencia. En la tienda, pulsa **Actualizar estado** en **Mi biblioteca**. Las solicitudes rechazadas no habilitan el paquete.
4. Instala el APK actualizado. En **Ajustes → Conexión educativa**, configura PetMin Learn si es necesario.
5. Abre **Seleccionar bancos de preguntas** y pulsa **Actualizar compras**. Los paquetes aprobados de la misma cuenta aparecerán en la lista; los nuevos se seleccionan automáticamente y puedes marcar o desmarcar temas.
6. Después de comprar otro paquete desde la tienda, vuelve a Ajustes y pulsa **Actualizar compras**. La selección se guarda por cuenta y se aplica en los siguientes retos.
7. Para emulador, guarda `http://10.0.2.2:8081`.
8. Para teléfono físico conectado por USB con depuración habilitada, prepara el túnel:

```powershell
adb reverse tcp:8081 tcp:8081
```

Luego guarda `http://127.0.0.1:8081` mediante **Usar teléfono por USB**.
9. Pulsa **Nuevo reto libre** o prepara una misión. El servidor elige cinco preguntas de los temas seleccionados; si no hay temas seleccionados, usa las preguntas gratuitas.
10. Usa otra cuenta para comprobar que sus compras y selección están aisladas.

La app obtiene los paquetes aprobados de `GET /api/v1/mobile/packages`. Los retos se solicitan a `GET /api/v1/mobile/quiz` con el JWT de Firebase, `selectedBanks=true` y un `packageId` repetido por cada tema seleccionado. El servidor vuelve a comprobar que cada paquete pertenezca al UID autenticado. Las misiones de comida conservan el snapshot de preguntas guardado en Room; cambiar la selección no altera una misión ya iniciada ni envía comandos al ESP32.

La demo no escucha en la red Wi-Fi. HTTP solo se admite en Android debug para loopback, USB o el alias del emulador. Las conexiones remotas requieren HTTPS. El tutor Ollama sigue usando su configuración independiente.

## Garantías de la implementación

- La API valida la firma del ID token de Firebase con claves públicas de Google, su proyecto, emisor, audiencia, expiración, sujeto y tiempos de autenticación. El proyecto esperado es `petmin-eb99b`; no se necesitan claves privadas de una cuenta de servicio.
- El UID se obtiene del token validado, nunca de un campo enviado para elegir al comprador.
- Crear una orden la deja pendiente. Solo un administrador puede revisarla mediante un formulario con CSRF. La entrega de preguntas usa el UID del dueño de la orden.
- Las órdenes guardan modo `DEMO`, importe, moneda, administrador y fecha de revisión. Los reintentos conservan la misma orden pendiente y repetir una decisión conserva su auditoría original.
- Deshabilitar `petmin.store.demo-enabled` impide confirmar compras simuladas y excluye sus habilitaciones. No se convierten en pagos reales al cambiar el perfil.
- El catálogo público solo muestra metadatos. Las preguntas y respuestas correctas se entregan únicamente a cuentas habilitadas. Es un juego educativo con corrección en el cliente, no una evaluación académica protegida contra manipulación del dispositivo.
- Publicar un paquete guarda una copia estable del contenido aprobado. Editar o borrar una pregunta del banco después no altera un paquete ya publicado. Publica otro paquete para distribuir una revisión.
- La app usa la API para los retos nuevos, sin fallback local cuando faltan permisos o falla el servidor. Las misiones anteriores conservan sus preguntas guardadas.
- El formato de preguntas guardadas admite ahora tres o cuatro alternativas y sigue leyendo las misiones de formato anterior. Se mantienen Room v9, los puntos únicos, el avance por selección y los sonidos existentes.
- Las compras no envían órdenes al ESP32. Los retos de comida conservan su flujo anterior; el horario confirmado en la placa sigue siendo el respaldo independientemente de las compras o de la disponibilidad de Learn.
- Para conectar Android a un servidor remoto, guarda la URL HTTPS de [la instalación en Debian 13](publicacion-servidor.md) como servidor de PetMin Learn.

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
