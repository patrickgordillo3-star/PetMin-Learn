# Perfil público de PetMin Learn

El perfil `server` permite desplegar Learn detrás de un proxy HTTPS local. El perfil local continúa reservado a localhost; no publicar `demo` directamente. El sitio público mantiene la API protegida por tokens Firebase y los paquetes por propietario.

Para crear la primera cuenta del servidor, configura `PETMIN_ADMIN_USERNAME` (3 a 40 letras, números, puntos, guiones o guiones bajos) y `PETMIN_ADMIN_PASSWORD_HASH` (BCrypt). El perfil `server` requiere una cuenta activa con rol `ADMIN` en PostgreSQL. El panel usa el formulario de `/admin/login` sobre HTTPS y conserva la protección CSRF. Los clientes existentes también pueden usar HTTP Basic sobre HTTPS. La tienda pública abre en `/` y `/tienda`.

La API administrativa utiliza JWT por separado de Firebase. Define `PETMIN_ADMIN_JWT_SECRET` si necesitas que los tokens duren sus 15 minutos aun cuando el contenedor se reinicie.

`PETMIN_FIREBASE_API_KEY` contiene la configuración pública del SDK web. `PETMIN_STORE_DEMO_ENABLED=true` habilita exclusivamente el checkout simulado existente; su valor por defecto es false. No se aceptan claves privadas de una cuenta de servicio.

En un VPS con Docker, configura `PETMIN_PROFILES=server` y las credenciales administrativas en `.env`. Escribe el hash BCrypt entre comillas simples para conservar los signos `$`. `docker compose up --build -d` publica la aplicación en el puerto local definido por `PETMIN_PORT` y mantiene PostgreSQL en la red interna. Configura Nginx con HTTPS y usa `http://127.0.0.1:8080` como upstream si conservas el puerto predeterminado. El proxy debe sustituir las cabeceras Forwarded/X-Forwarded-* para que los clientes no puedan falsificarlas.

Si el servidor anterior guarda datos en `/var/lib/petmin-learn/petminlearn.mv.db`, detén el servicio anterior y sigue [la migración H2 del README](../README.md#migrar-una-base-h2-existente) antes de levantar el nuevo servicio web. Guarda respaldos de PostgreSQL fuera del VPS y comprueba la restauración antes del cambio. Los scripts de despliegue del proyecto Android hermano corresponden a la instalación anterior con H2.

Ejecutar sin Docker también es posible con el perfil `server`, las variables `PETMIN_DB_URL`, `PETMIN_DB_USER` y `PETMIN_DB_PASSWORD` y un PostgreSQL accesible. En ese modo Spring Boot escucha en `127.0.0.1:8081` por defecto. `mvn package` incluye las pruebas de administración con BCrypt, CSRF y separación de credenciales administrativas respecto de Firebase.
