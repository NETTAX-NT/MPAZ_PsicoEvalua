# MPAZ PsicoEvalúa

App Android (Kotlin + Jetpack Compose) para que un psicólogo asigne evaluaciones a alumnos y analice sus resultados.
Los datos viven en un **MySQL externo** (administrable con MySQL Workbench).

```
App Android  ──HTTPS/JSON──▶  API (carpeta backend/, Node.js)  ──▶  MySQL externo
```

> **¿Por qué hay una API en medio?** Una app Android no debe conectarse directo a MySQL: tendría que llevar
> el usuario y la contraseña de la base dentro del APK (cualquiera podría extraerlos) y MySQL quedaría expuesto a
> internet. La API guarda las credenciales en el servidor, valida permisos y es la única que toca la base.

## Qué cubre cada requisito

| Requisito | Dónde está |
|---|---|
| Navegación segura | `ui/navigation/AppNavigation.kt`: guardia global por rol (`psicologo/…` solo psicólogo, `alumno/…` solo alumno), sesión que se cierra al volver al inicio o vencer, botón atrás bloqueado para el alumno. En la API: JWT + verificación de rol + usuario activo en cada petición. |
| Perfil de alumno y psicólogo | Psicólogo: `PerfilPsicologoScreen` (editar datos, cambiar contraseña). Alumno: `PerfilAlumnoScreen` (sus datos y su actividad). Gestión de alumnos: `AlumnosScreen`. |
| Psicólogo crea y modifica materiales | `MaterialesScreen` y `MaterialEditorScreen` (crear, editar datos, agregar/editar/eliminar preguntas, duplicar, eliminar). Un material ya aplicado queda protegido para no alterar resultados históricos. |
| Psicólogo asigna evaluación y genera código | `CatalogoScreen` → `NuevaAplicacionScreen` (código de 6 dígitos, de un solo uso, con vencimiento). Se puede regenerar desde el detalle. |
| Psicólogo ve y analiza resultados | `ResultadosScreen`: totales, promedio/mín/máx por material, distribución de respuestas por pregunta, resultado de cada alumno vs. promedio del grupo. `DetalleAplicacionScreen`: respuestas y observación. |
| Alumno ingresa con el código de su usuario | `CodigoEstudianteScreen`: usuario + código. El código solo vale para el alumno al que se asignó. |
| Alumno completa y registra respuestas | `PruebaScreen` → `POST /api/alumno/respuestas` (el servidor valida y calcula el puntaje; el alumno no ve resultados). |
| Conexión a MySQL externo | `backend/` (API) + `backend/database/*.sql`. |

## 1. Base de datos (MySQL Workbench)

1. Abre MySQL Workbench y conéctate a tu servidor MySQL externo.
2. `File ▸ Open SQL Script…` → `backend/database/schema.sql` → ejecuta todo (⚡).
3. Abre y ejecuta `backend/database/seed.sql` (datos de demostración).
4. (Recomendado) Ejecuta `backend/database/usuario_api.sql` para crear un usuario limitado para la API, tras cambiar su contraseña.

Cuenta demo: `psicologo` / `Psico2026!`. Alumnos demo: `EST-001`, `EST-002`, `EST-003` (entran con un código que genera el psicólogo).

## 2. API

```bash
cd backend
npm install
cp .env.example .env     # completa DB_HOST, DB_USER, DB_PASSWORD, JWT_SECRET...
npm start                # http://localhost:3000   (comprueba: /api/salud)
```

Prueba automática de extremo a extremo (47 comprobaciones): con la API y la base corriendo, `npm test`.
Para producción publícala detrás de HTTPS (Render, Railway, un VPS con nginx, etc.).

## 3. App Android

1. Abre la carpeta en Android Studio y sincroniza Gradle.
2. Edita `app/src/main/java/com/example/mpazpsicoevalua/data/remote/Config.kt` con la dirección de tu API:
   - Emulador: `http://10.0.2.2:3000` (ya viene así)
   - Celular físico en la misma WiFi: `http://IP-DE-TU-PC:3000`
   - Producción: `https://tu-dominio.com`
3. Ejecuta la app. Los builds *release* solo permiten HTTPS; los *debug* permiten HTTP para desarrollo
   (`app/src/debug/res/xml/network_security_config.xml`).

## Notas

- Se eliminó Room (base local) y el hash de contraseñas en la app: ahora todo se guarda en MySQL y las contraseñas se cifran con bcrypt en el servidor.
- Los puntajes son valores de apoyo de demostración, no diagnósticos.
