# Publicar PetMin Learn en Debian 13

La aplicación se ejecuta en Docker con el perfil `server`. Nginx sirve HTTPS en el puerto 443 y redirige HTTP desde el 80. Spring Boot escucha en el puerto local 8080 y PostgreSQL queda en la red interna de Compose. El despliegue inicia con compras simuladas y revisión ADMIN.

## 1. Preparar el VPS

Apunta el registro DNS de tu dominio a la IP pública del VPS. Configura un registro AAAA solo si el VPS recibe conexiones IPv6. Mantén accesible tu puerto de SSH y permite tráfico TCP en 80 y 443. Instala Docker Engine con el complemento Compose y clona el repositorio. Ejecuta los siguientes comandos desde la raíz del clon, con un usuario autorizado para usar Docker. [Instalación oficial de Docker en Debian](https://docs.docker.com/engine/install/debian/).

```bash
sudo apt update
sudo apt install nginx certbot python3-certbot-nginx
cp .env.example .env.vps
chmod 600 .env.vps
nano .env.vps
```

Configura las variables en `.env.vps`:

| Variable | Valor para el VPS |
| --- | --- |
| `POSTGRES_DB` y `POSTGRES_USER` | `petminlearn` en ambos, o tus nombres de base y usuario. |
| `POSTGRES_PASSWORD` | Una contraseña única. Puedes generarla con `openssl rand -hex 24`. |
| `PETMIN_ADMIN_USERNAME` | La cuenta ADMIN inicial en una base nueva. |
| `PETMIN_ADMIN_PASSWORD_HASH` | El hash BCrypt de una contraseña fuerte, entre comillas simples para conservar los signos `$`. |
| `PETMIN_ADMIN_JWT_SECRET` | Un secreto persistente para JWT administrativos, generado con `openssl rand -base64 32`. |
| `PETMIN_FIREBASE_API_KEY` | La clave pública del SDK del proyecto existente `petmin-eb99b`. Si la clave tiene restricciones por referente, añade el dominio del VPS en Google Cloud. |
| `PETMIN_STORE_DEMO_ENABLED` | `true` para solicitudes simuladas con revisión en el panel. |
| `PETMIN_CATALOG_IMPORT_ENABLED` | `true` para publicar todos los cursos en una base nueva. Una base restaurada también conserva sus paquetes publicados. |
| `PETMIN_CATALOG_DEMO_PRICE` | `25.00` como precio de referencia en soles para los paquetes de Inglés Básico, Razonamiento Matemático y Razonamiento Verbal al publicarlos por primera vez. |

Para generar el hash usa `docker run --rm -it httpd:2.4-alpine htpasswd -nBC 12 admin`. Sustituye `admin` por el usuario elegido y copia únicamente lo que viene después del primer `:`. Conserva los valores de un mismo VPS entre despliegues. PostgreSQL solo usa las variables de inicialización al crear el volumen.

## 2. Arrancar con una base nueva o migrar los datos

Para conservar el banco, las cuentas administrativas, el progreso y las órdenes del equipo, exporta PostgreSQL desde Windows antes de arrancar la aplicación en el VPS. Estos comandos usan el proyecto Compose principal del equipo.

```powershell
New-Item -ItemType Directory -Force data | Out-Null
docker compose exec -T db sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc -f /tmp/petminlearn.dump'
docker compose cp db:/tmp/petminlearn.dump ./data/petminlearn.dump
scp ./data/petminlearn.dump operador@learn.example.com:~/petminlearn.dump
```

En Debian, restaura sobre una base vacía antes de iniciar Spring Boot. Los comandos usan el proyecto `petmin-learn-vps` en todas las operaciones y omiten el archivo Compose de DBeaver.

```bash
docker compose --env-file .env.vps -f compose.yaml -f compose.vps.yaml -p petmin-learn-vps up -d --wait db
docker compose --env-file .env.vps -f compose.yaml -f compose.vps.yaml -p petmin-learn-vps cp ~/petminlearn.dump db:/tmp/petminlearn.dump
docker compose --env-file .env.vps -f compose.yaml -f compose.vps.yaml -p petmin-learn-vps exec -T db sh -c 'pg_restore --exit-on-error --single-transaction --no-owner --no-privileges -U "$POSTGRES_USER" -d "$POSTGRES_DB" /tmp/petminlearn.dump'
```

Una restauración conserva los hashes previos. Si conservas la cuenta local `admin`, reemplaza su contraseña por una nueva para el VPS antes de usar el panel externo. Genera el hash, abre una sesión interactiva con el comando siguiente y pega solo el hash al pedírtelo.

```bash
docker compose --env-file .env.vps -f compose.yaml -f compose.vps.yaml -p petmin-learn-vps exec db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```

```sql
\prompt 'Nuevo hash BCrypt: ' nuevo_hash
UPDATE public.admin_users SET password_hash = :'nuevo_hash' WHERE username = 'admin';
\q
```

Si partes con una base nueva, Spring Boot crea el esquema y la cuenta ADMIN definida en `.env.vps`. Si aún tienes un archivo H2, [migra primero a PostgreSQL](../README.md#migrar-una-base-h2-existente).

```bash
docker compose --env-file .env.vps -f compose.yaml -f compose.vps.yaml -p petmin-learn-vps up --build -d --wait
curl -i http://127.0.0.1:8080/healthz
```

La comprobación devuelve HTTP 204 cuando Spring Boot está listo. Si falla, ejecuta `logs --tail 100 app db` usando el mismo comando base de Compose.

## 3. Configurar Nginx y HTTPS

Instala [la configuración de ejemplo](../deploy/nginx/petmin-learn.conf) y reemplaza `learn.example.com` por tu dominio antes de habilitarla. Si elegiste otro `PETMIN_PORT`, usa ese mismo puerto en `proxy_pass`. Nginx genera sus propias cabeceras de reenvío para la aplicación. [Directivas oficiales del proxy Nginx](https://nginx.org/en/docs/http/ngx_http_proxy_module.html).

```bash
sudo install -m 0644 deploy/nginx/petmin-learn.conf /etc/nginx/sites-available/petmin-learn
sudoedit /etc/nginx/sites-available/petmin-learn
sudo ln -s /etc/nginx/sites-available/petmin-learn /etc/nginx/sites-enabled/petmin-learn
sudo nginx -t
sudo systemctl reload nginx
sudo certbot --nginx -d learn.example.com --redirect
curl -i https://learn.example.com/healthz
```

Tras activar HTTPS, entra en `https://learn.example.com/admin`, revisa que se muestren las métricas y realiza [una compra simulada](../README.md#probar-una-compra-simulada-en-windows) con una cuenta de prueba de Firebase. En Android, configura `https://learn.example.com` como servidor de PetMin Learn y crea un reto nuevo con esa misma cuenta.

Antes de actualizar el código, guarda un `pg_dump` fuera del VPS y comprueba que puedas restaurarlo. Para actualizar usa `up --build -d --wait` con los mismos archivos y el mismo nombre de proyecto; así reutilizas el volumen PostgreSQL. La aplicación aplica las actualizaciones del esquema al iniciar.
