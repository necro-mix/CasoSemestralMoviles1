# Guía rápida de defensa (15 minutos)

## 0-2 min: ejecución

1. Abrir Android Studio.
2. Ejecutar `testDebugUnitTest`.
3. Ejecutar la app en emulador o dispositivo.
4. Mostrar el backend Django activo y sus rutas.

Mensaje clave: "La app usa MVVM, Room, Retrofit para Django y un cliente
Retrofit separado para REST Countries."

## 2-4 min: arquitectura

- `MainActivity`: composición de navegación y acceso al ViewModel.
- `CorpalivViewModel`: estado, casos de uso y coordinación.
- `RegistrationRepository`: persistencia local.
- `DjangoApi`: contrato del backend propio.
- `ExternalApi`: API pública externa.
- `domain`: validación, roles y resultados polimórficos.

## 4-6 min: formularios y validación

Mostrar el formulario de colaboración:

- nombre;
- correo;
- teléfono;
- mensaje;
- consentimiento de contacto.

Ingresar datos erróneos y explicar que la lógica está en `FormValidator`, no
en el Composable. Mostrar los mensajes y colores de error.

## 6-8 min: estado, UI y animaciones

Explicar `StateFlow`, `collectAsState`, `when` y `AnimatedContent`. Mostrar
cómo cambia la pantalla al navegar y cómo se muestran carga/error.

## 8-10 min: persistencia y recursos nativos

- Mostrar entidad, DAO y base Room.
- Mostrar caché de registros.
- Tomar una foto con cámara o elegir una imagen de galería.
- Explicar permiso CAMERA y almacenamiento local.

## 10-12 min: backend y API externa

- Mostrar entidades/controladores/rutas Django.
- Crear, listar, actualizar y eliminar una solicitud desde la app.
- Mostrar REST Countries en Inicio y explicar que es independiente del backend.

## 12-14 min: pruebas y APK

- Ejecutar `./gradlew testDebugUnitTest`.
- Explicar una prueba de `FormValidator`.
- Mostrar el reporte JaCoCo.
- Mostrar `Corpaliv-v1.0-release.apk`.
- Ejecutar `apksigner verify --verbose --print-certs`.

## 14-15 min: colaboración y cierre

- Mostrar commits individuales y ramas.
- Mostrar Trello.
- Explicar responsabilidades del equipo.
- Responder preguntas.

## Modificación en vivo recomendada

Agregar una validación de longitud mínima al campo organización:

1. Añadir el error en `InterestFormErrors`.
2. Validarlo en `FormValidator`.
3. Mostrar el error en `ContactoScreen`.
4. Ejecutar la prueba correspondiente.
5. Compilar y ejecutar.

No usar IA ni material externo durante la defensa.
