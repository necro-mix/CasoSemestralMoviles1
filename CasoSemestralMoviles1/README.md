# Corpaliv - Fundación Salud y Vida

Aplicación móvil Android/Jetpack Compose para registrar donaciones, voluntariado y colaboraciones médicas.

## Integrantes

- Completar nombres y usuarios de GitHub de los integrantes.

## Funcionalidades

- Inicio de sesión, registro y recuperación de contraseña.
- Cinco roles con privilegios distintos (ver tabla).
- Edición de perfil: nombre, apellido, correo y foto.
- Catálogo de aportes, programas de salud e historias de éxito.
- Registro de interés con validaciones, CRUD administrativo y retroalimentación visual.
- Persistencia local con DataStore y sesión local con SharedPreferences.
- Cámara y galería para actualizar la foto de perfil.
- Consumo del backend propio (Django REST) y de la API pública ExchangeRate-API, que muestra cada aporte en dólares y euros.
- Animaciones de navegación con `AnimatedContent`.
- Pruebas unitarias con JUnit y MockK.

## Roles y privilegios

| Rol | Formulario Donar | Pestaña Gestión |
|---|---|---|
| Invitado | Donaciones y voluntariado | Sin acceso |
| Donante / empresa | Todo, incluidas alianzas | Sin acceso |
| Voluntario | Donaciones y voluntariado | Solo consulta postulaciones de voluntariado, sin datos de contacto |
| Profesional médico | Donaciones y voluntariado | Ve solicitudes de salud y las marca como contactadas |
| Equipo de vinculación | Todo, incluidas alianzas | Ve todo, marca y elimina |

Los privilegios están en `data/AccessProfile.kt`. El backend debe aplicar los mismos permisos.

## Arquitectura

- `ui/`: pantallas Compose y `CorpalivViewModel` (estado con `StateFlow`).
- `repository/`: acceso a datos. `BaseRepository` concentra el manejo de excepciones y `CatalogRepository` define la carga común; cada repositorio concreto redefine el origen y la conversión de sus datos.
- `data/`: modelos, privilegios por rol y persistencia local.
- `network/`: Retrofit y DTOs.

## Endpoints móviles

### Microservicios propios

- `GET /api/v1/productos/`
- `GET /api/v1/programas/`
- `GET /api/v1/historias-exito/`
- `GET|POST /api/v1/registros-interes/`
- `PATCH|DELETE /api/v1/registros-interes/{id}/`
- `POST /api/v1/auth/registro/`
- `POST /api/v1/auth/token/`
- `GET|PATCH /api/v1/auth/yo/`
- `POST /api/v1/auth/password-reset/`

## Backend

- COMPLETAR: carpeta del código fuente dentro de este repositorio y pasos para ejecutarlo.

### API externa pública

- `GET https://open.er-api.com/v6/latest/CLP` (sin clave; requiere mostrar el enlace "Rates By Exchange Rate API")

## Ejecutar

1. Abrir la carpeta raíz en Android Studio.
2. Configurar `ANDROID_SDK_ROOT` o `sdk.dir` en `local.properties`.
3. Sincronizar Gradle.
4. Ejecutar `app` en un emulador o dispositivo con API 24 o superior.
5. Configurar la URL pública del backend en `ApiConfig.baseUrl` si cambia.

## APK firmado

El APK existente se encuentra en `app/release/app-release.apk`.

Para generar una firma nueva:

```powershell
keytool -genkeypair -v -keystore corpaliv-release.jks -alias corpaliv -keyalg RSA -keysize 2048 -validity 10000
```

Crear `keystore.properties` en la raíz con los datos locales:

```properties
storeFile=corpaliv-release.jks
storePassword=TU_PASSWORD
keyAlias=corpaliv
keyPassword=TU_PASSWORD
```

No subir las contraseñas ni el archivo `.jks` público. Excluir ambos en `.gitignore`.
Comando: `.\gradlew.bat assembleRelease`.
