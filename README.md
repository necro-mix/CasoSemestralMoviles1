# Corpaliv - Fundación Salud & Vida

Aplicación Android en Kotlin + Jetpack Compose para gestionar donaciones médicas,
voluntariado, programas sanitarios y solicitudes de colaboración.

## Integrantes

- `[Nombre integrante 1]`
- `[Nombre integrante 2]`

Completar antes de entregar. El repositorio debe conservar commits individuales
para evidenciar la participación de ambos integrantes.

## Funcionalidades

- Inicio, catálogo de causas, historias, formulario de colaboración y panel admin.
- Cuatro roles: invitado, donante, voluntario y administrador.
- Registro, inicio de sesión, recuperación de contraseña y edición de perfil.
- Validaciones desacopladas con retroalimentación visual.
- Persistencia local con Room para caché de solicitudes.
- Cámara y galería con permisos runtime y almacenamiento interno de la foto.
- Backend propio Django mediante Retrofit.
- API pública REST Countries mediante un cliente Retrofit separado.
- Animaciones de navegación y estados de carga.
- Pruebas unitarias de validadores, roles y repositorio local.
- APK release firmado con R8/minificación.

## Arquitectura

```text
ui/
  CorpalivViewModel.kt
  screens/
  components/
domain/
  FormValidator.kt
  AppOutcome.kt
  UserRoleMapper.kt
data/
  CorpalivData.kt
  RegistrationRepository.kt
  local/
network/
  DjangoApi.kt
  ExternalApi.kt
```

La UI consume `StateFlow` del ViewModel. El ViewModel coordina repositorios y
servicios. Room mantiene la caché local. Django gestiona datos remotos y
autenticación. REST Countries es una integración externa independiente y no
interfiere con los datos propios.

## Endpoints

Backend Django configurado en `BuildConfig.DJANGO_BASE_URL`:

- `GET/POST /api/v1/productos/`
- `GET/POST/PUT/DELETE /api/v1/programas/`
- `GET/POST/PUT/DELETE /api/v1/historias-exito/`
- `GET/POST/PATCH/DELETE /api/v1/registros-interes/`
- `POST /api/v1/auth/registro/`
- `POST /api/v1/auth/token/`
- `GET/PATCH /api/v1/auth/yo/`
- `POST /api/v1/auth/password-reset/`

API externa:

- `GET https://restcountries.com/v3.1/region/americas?fields=name,capital,population,flags`

## Ejecutar

1. Abrir el repositorio en Android Studio con JDK 21.
2. Configurar `ANDROID_HOME` o `local.properties`.
3. Iniciar el backend Django en una URL accesible desde el emulador/dispositivo.
4. Actualizar `DJANGO_BASE_URL` en `app/build.gradle.kts`.
5. Ejecutar `./gradlew testDebugUnitTest lintDebug assembleDebug`.

Para emulador Android, un servidor local del equipo debe usar una dirección
accesible desde el emulador; `localhost` apunta al propio emulador.

## Pruebas y cobertura

```powershell
./gradlew testDebugUnitTest jacocoTestReport
```

El informe se genera en:

`app/build/reports/jacoco/jacocoTestReport/html/index.html`

La cobertura enfocada en validación, roles y repositorio local supera el 80%
de líneas. El informe debe verificarse antes de la defensa.

## APK firmado

El APK entregado está en:

`app/release/Corpaliv-v1.0-release.apk`

El keystore local está en:

`signing/casosemestral-release.jks`

El keystore y sus contraseñas están excluidos de Git. Para reconstruir:

```powershell
$env:CASOSEMESTRAL_KEYSTORE_PATH="C:\ruta\segura\casosemestral-release.jks"
$env:CASOSEMESTRAL_KEYSTORE_PASSWORD="contraseña-segura"
$env:CASOSEMESTRAL_KEY_ALIAS="casosemestral"
$env:CASOSEMESTRAL_KEY_PASSWORD="contraseña-segura"
./gradlew assembleRelease
```

Verificar:

```powershell
apksigner verify --verbose --print-certs app/release/Corpaliv-v1.0-release.apk
```

## Backend Django

El código fuente Django no estaba presente en el workspace al preparar esta
corrección. Antes de la entrega debe agregarse en `backend/` y documentarse:

- configuración y dependencias;
- migraciones;
- variables de entorno;
- comandos de ejecución;
- datos de prueba;
- URLs reales accesibles desde el dispositivo.

Sin este paso, el requisito de entrega del microservicio propio permanece
pendiente aunque el cliente móvil ya está integrado.

## Evidencia colaborativa

- Revisar commits por integrante: `git log --format="%h %an <%ae> %s"`
- Crear/mostrar ramas y pull requests en GitHub.
- Vincular tareas y responsables en Trello.
- Añadir aquí los enlaces públicos antes de entregar.
