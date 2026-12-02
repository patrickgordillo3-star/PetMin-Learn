# Catálogo completo y panel de aprendizaje

Entrega del 1 de diciembre de 2026. El código y el paquete de publicación están verificados localmente. La publicación remota requiere autenticación interactiva SSH; no se considera instalada hasta comprobar el servidor.

## Contenido

Once temas con 150 preguntas cada uno (1 650 en total): Inglés incluye animales, objetos escolares, colores, números, verbos básicos, saludos, familia, verbo to be y oraciones sencillas; RM incluye aritmética; RV incluye comprensión de textos. Los temas se dividen en subtemas. Comprensión incorpora treinta lecturas originales con cinco preguntas cada una.

Cada pregunta tiene cuatro alternativas distintas y una correcta, con explicación. La selección de alternativas del juego conserva su mezcla aleatoria y evita repetir consecutivamente la posición correcta. Las 45 preguntas gratuitas originales se conservan, igual que compras y respuestas anteriores. En una base con esas 45 preguntas, el importador agrega 1 605. No reinicia el progreso.

El precio demo se hereda del primer paquete existente con precio positivo en PEN (25 en la copia comprobada); también puede configurarse explícitamente. No hay cobros reales. Los paquetes antiguos de cinco preguntas conservan sus propietarios, pero no se ofrecen como compras nuevas.

## Panel

La ruta `/tienda` presenta Inicio, Mi biblioteca, Explorar cursos y Mi progreso. Incluye filtros por curso, búsqueda sin depender de las tildes, orden alfabético y detalle de subtemas. La biblioteca muestra preguntas disponibles y usadas por cuenta; el progreso requiere Firebase. El catálogo público no expone respuestas correctas. El diseño incorpora el logo de PetMin, navegación móvil y estados de carga, vacío y error.

## Archivos principales

En PetMin-Learn: `market/CompleteCatalogImporter.java`, `StoreService.java`, `StoreApiController.java`, `MobileGameService.java`, `MobileGameController.java`, `catalog/complete-v1.json`, `templates/store/shop.html`, `static/shop/store.js`, `static/shop/panel.css`, `static/shop/petmin-logo.png` y `market/CompleteCatalogTest.java`.

En PetMin: generadores y comprobador en `tools/learn/`, scripts de entrega `Build-CompleteCatalogBundle.ps1` y `Publish-CompleteCatalog.ps1`, actualizador y verificador en `deploy/learn/`. No se modificó el código de producción Android ni el firmware en esta entrega.

## Comprobaciones

- Maven: 58 pruebas, cero fallos y errores; JAR compilado. Incluyen importación completa, conservación de preguntas originales, idempotencia, paquetes históricos, formato y privacidad.
- Python: revisión independiente de las 1 650 preguntas, alternativas distintas, plurales, concordancia, parentescos y verbo to be. Las pruebas Java recalculan aritmética.
- Sintaxis JavaScript, PowerShell y Bash comprobada. Verificador de catálogo probado con un catálogo válido y rechazo de paquetes con 149 preguntas.
- Revisión visual en navegador, escritorio y móvil de 390 px, sin desbordamiento horizontal. La conexión real de cuentas debe comprobarse tras publicar; la vista local no tiene clave Firebase configurada.

## Publicación

Ejecutar en PowerShell de Windows:

```powershell
& "C:\Users\Usuario\Downloads\Petmin-App\PetMin\tools\learn\Publish-CompleteCatalog.ps1"
```

Introduce las contraseñas SSH y sudo únicamente en esa consola. El script sube `build/learn-server/petmin-learn-complete.tar.gz` e invoca el actualizador en el servidor Linux. No contiene contraseñas ni una copia de la base de datos.

El actualizador respalda el JAR y la base cerrada en `/var/backups/petmin-learn/complete-*`, habilita la importación mediante su propio archivo de configuración systemd y comprueba once paquetes de 150 preguntas, HTTPS y protección de rutas privadas. La importación es transaccional y tiene una marca de versión para no repetirse.

Si falla la comprobación, repone el JAR y su configuración anteriores. Conserva la base y su respaldo; no restaura automáticamente datos para evitar perder transacciones posteriores. Mantiene la configuración existente de Firebase, Nginx, MQTT, Node-RED y firewall. No envía comandos al servo.

Al finalizar, verificar el panel en https://petmin-iot.duckdns.org/tienda y probar con la misma cuenta de Firebase en la app. La autenticación SSH automática fue rechazada con `Permission denied (publickey,password)`; por ello falta ejecutar este paso interactivo y confirmar el acceso público actualizado.
