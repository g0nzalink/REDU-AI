# RedU

Red social universitaria para encontrar clubes, eventos y proyectos de tu campus. Esta es una reescritura completa de
[RedU](https://github.com/g0nzalink/RedU): mantiene sus funcionalidades y cambia cómo está construido.

El backend es Spring Boot (`backend/`) y la interfaz es React (`frontend/`). Se publican juntos, como una sola aplicación.

## Probarlo

Con Docker:

```bash
docker compose up --build
```

O con Java 21, dejando solo la base de datos en Docker:

```bash
docker compose up -d db
cd backend
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run

# En otra terminal, con Node 22 o posterior: http://localhost:5173
cd frontend
npm install
npm run dev
```

Con Docker, abre <http://localhost:8080>. La documentación de la API está en <http://localhost:8080/api/docs>: entra con
`POST /api/v1/auth/sesion`, copia el `token` y pégalo en **Authorize**.
El perfil `dev` carga datos de ejemplo con personas ficticias:

| Cuenta | Contraseña | Rol |
|---|---|---|
| `ana.torres@utec.edu.pe` | `Demo1234!` | Alumna, directiva del CPC |
| `bruno.salas@utec.edu.pe` | `Demo1234!` | Alumno, directiva de GIIT Robotics |
| `admin@utec.edu.pe` | `Admin123!` | Administrador |

Las pruebas usan un PostgreSQL real, así que necesitan Docker: `cd backend && ./mvnw test`.
Las del frontend: `cd frontend && npm test`.

## Arquitectura

Un monolito modular con Java 21, Spring Boot 4, Spring Modulith y PostgreSQL. Cada carpeta de `lat.redu` es un módulo:

| Módulo | Qué hace |
|---|---|
| `usuario` | Registro, inicio de sesión, perfiles y directorio |
| `club` | Clubes, seguidores, miembros y directiva |
| `publicacion` | Eventos y proyectos, comentarios, me gusta, asistencia y calendario |
| `notificacion` | Avisos generados por lo que ocurre en los demás módulos |
| `chat` | Conversaciones directas |
| `tiemporeal` | Entrega de avisos y mensajes al navegador (SSE) |
| `imagenes` | Fotos en PostgreSQL o en Cloudinary |
| `correo` | Correo de bienvenida, opcional |
| `demo` | Datos de ejemplo, solo si se activan |
| `compartido` | Errores, seguridad y configuración |

Dentro de cada módulo, el paquete raíz es lo que los demás pueden usar, `web` contiene los controladores e `internal` es
privado. `ModularidadTest` falla si un módulo entra en el `internal` de otro o si aparece un ciclo.

Los módulos se avisan con eventos. Por ejemplo, `publicacion` anuncia que hubo un comentario y no sabe que existen las
notificaciones.

## Interfaz

React 19, TypeScript, Vite y TanStack Query, sin librería de componentes. Todo el estilo está en `src/estilos.css`.

| Carpeta | Qué contiene |
|---|---|
| `src/api` | Tipos, cliente HTTP, sesión, consultas y canal en vivo |
| `src/ui` | Piezas compartidas: tarjetas, afiches, diálogos, listas |
| `src/paginas` | Una pantalla por archivo |

Conserva el pájaro, el rosado `#F40050` y el tema oscuro de RedU, y agrega un tema claro. Los eventos sin foto reciben un
afiche generado con las formas del logo.

## Qué cambió respecto al original

**Seguridad**
- Cada persona edita solo su propio perfil. Antes, cualquiera con sesión podía cambiar el de otra.
- Una directiva gestiona solo su club. Antes podía nombrar directiva en cualquiera.
- Nadie puede marcar como leídas notificaciones ajenas.
- El administrador no tiene contraseña por defecto y la app no arranca sin un secreto JWT de 32 caracteres o más.
- Las reglas de correo y contraseña se validan en el servidor, no solo en el navegador.
- El texto de las publicaciones ya no se inserta como HTML, lo que permitía ejecutar código ajeno.

**Errores corregidos**
- Dejar la directiva ya no convierte a un profesor en alumno.
- Dejar de seguir un club ya no puede borrar otro cargo.
- Las fechas de los eventos usan la hora de Lima, sin desfases.

**Estructura**
- El esquema se define con migraciones de Flyway.
- El listado y el calendario ya no hacen una consulta por cada publicación.
- El chat pasó de Supabase a la misma base de datos, con entrega en vivo.
- Todos los errores tienen el mismo formato (`application/problem+json`).

**Añadido:** búsqueda sin distinguir tildes, filtro por etiquetas, eliminar clubes y fecha de cierre de proyectos.

**Aprobación de proyectos:** el README original la mencionaba, pero el código nunca la tuvo. Ahora un proyecto nuevo solo
lo ven su autor y la administración hasta que se aprueba. Un rechazo lleva un motivo, y al corregirlo vuelve a la cola.
Cambiar el texto, las etiquetas o la imagen de un proyecto aprobado también lo devuelve a revisión.

## Despliegue

`render.yaml` crea la aplicación y su base de datos en [Render](https://render.com) con planes gratuitos. Cada push a `main`
la actualiza. Límites de ese plan:

- La app se duerme tras 15 minutos sin visitas y tarda en despertar.
- La base de datos gratuita caduca a los 30 días. Para conservar los datos hay que pasarla a un plan de pago.
- Render bloquea el envío de correo por SMTP en el plan gratuito.

La contraseña del administrador se genera sola y está en Render, en las variables de entorno del servicio (`ADMIN_CONTRASENA`).

## Configuración

| Variable | Para qué sirve |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexión a PostgreSQL |
| `JWT_SECRETO` | Firma de las sesiones. Obligatoria, 32 caracteres o más |
| `ADMIN_EMAIL`, `ADMIN_CONTRASENA` | Crea el primer administrador |
| `REGISTRO_DOMINIOS` | Dominios de correo admitidos. Por defecto, `utec.edu.pe` |
| `CLOUDINARY_URL` | Guarda las fotos en Cloudinary en vez de PostgreSQL |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | Activa el correo de bienvenida |
| `CORS_ORIGENES` | Solo si el frontend vive en otro dominio |
| `REDU_DEMO` | `true` carga los datos de ejemplo en una base vacía |

## Licencia

MIT, igual que el proyecto original. Ver [LICENSE](LICENSE).
