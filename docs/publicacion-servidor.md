# Perfil público de PetMin Learn

El perfil `server` permite desplegar Learn detrás de un proxy HTTPS local. El perfil local continúa reservado a localhost; no publicar `demo` directamente. El sitio público mantiene la API protegida por tokens Firebase y los paquetes por propietario.

Variables obligatorias: `PETMIN_ADMIN_USERNAME` (3-40 letras/números/punto/guion) y `PETMIN_ADMIN_PASSWORD_HASH` (BCrypt). La cuenta administrativa usa HTTP Basic sobre HTTPS para el banco y los formularios; se conserva CSRF. El perfil público no autoriza por IP loopback, porque las peticiones de Nginx también llegan desde esa IP.

`PETMIN_FIREBASE_API_KEY` contiene la configuración pública del SDK web. `PETMIN_STORE_DEMO_ENABLED=true` habilita exclusivamente el checkout simulado existente; su valor por defecto es false. No se aceptan claves privadas de una cuenta de servicio.

El servicio escucha en 127.0.0.1:8081, usa cookies de sesión seguras y guarda la base en /var/lib/petmin-learn/petminlearn.mv.db. El proxy debe sustituir las cabeceras Forwarded/X-Forwarded-* para que los clientes no puedan falsificarlas.

La infraestructura preparada está en el proyecto Android hermano: `PetMin/deploy/learn`, `PetMin/tools/learn/Build-ServerBundle.ps1` y `PetMin/docs/petmin-learn-servidor.md`. Conserva el dominio MQTT existente para HTTPS y no reemplaza el sitio Node-RED. El paquete de primera publicación copia una base H2 cerrada, nunca una base abierta, y rechaza sobrescribir una instalación previa.

Validación: `mvn package` ejecuta 37 pruebas, incluidas las de administración pública con BCrypt, protección frente a loopback del proxy, CSRF y separación de credenciales administrativas respecto de Firebase. Las pruebas usan H2 en memoria y no modifican bancos reales.
