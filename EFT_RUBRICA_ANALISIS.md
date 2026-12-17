# Análisis de la rúbrica EFT DSY1105

## Estado de preparación

La aplicación móvil está preparada para compilar, probar y ejecutar. El único
elemento externo pendiente es incorporar el código fuente Django al repositorio,
porque no estaba disponible en el workspace.

## Encargo (20% del EFT)

| Indicador | Peso | Estado actual | Evidencia |
|---|---:|---|---|
| POO, herencia y polimorfismo | 10% | Cumplido | Clases de dominio, `sealed interface AppOutcome`, implementaciones `Success/Empty/Error` y función `fold`. |
| Modularidad y persistencia local | 10% | Cumplido | Separación UI/domain/data/network; Room, DAO y repositorio. |
| Colaboración y control de versiones | 10% | Parcial | Git está disponible y los commits existen; faltan enlaces Trello y nombres individuales. |
| Recursos nativos | 15% | Cumplido | Cámara con permiso runtime, galería y archivo local para foto de perfil. |
| App móvil completa | 15% | Cumplido | Pantallas, navegación, formularios, estados y panel administrativo. |
| Microservicios Django | 20% | Parcial | Cliente Retrofit integrado; falta agregar el código fuente Django al repositorio. |
| API externa | 5% | Cumplido | REST Countries consumida por Retrofit separado del backend Django. |
| Pruebas unitarias | 10% | Cumplido | Validación, roles y repositorio; cobertura enfocada superior al 80% de líneas. |
| APK firmado | 5% | Cumplido | Release R8 firmado y verificado con APK Signature Scheme v2. |

## Presentación (80% del EFT)

| Indicador | Peso | Estado actual | Demostración sugerida |
|---|---:|---|---|
| Excepciones | 4% | Cumplido | Mostrar error de red/API y `AppOutcome.Error` con registro de errores. |
| Persistencia local en vivo | 5% | Cumplido | Mostrar Room/DAO, ejecutar carga y explicar caché. |
| Arquitectura y herramientas | 5% | Cumplido | Explicar MVVM, Repository, StateFlow, Room, Git y Trello. |
| Recursos nativos: explicación | 5% | Cumplido | Explicar permiso CAMERA y selección de galería. |
| Recursos nativos: ejecución | 5% | Cumplido | Tomar foto y mostrarla en perfil. |
| Diseño visual y usabilidad | 5% | Cumplido | Material 3, jerarquía, contraste, navegación y estados visuales. |
| Backend Django | 7% | Parcial | Mostrar entidad/controlador/ruta y consumo móvil cuando el backend esté incluido. |
| Nuevo formulario/componente | 12% | Cumplido | Mostrar consentimiento de contacto con validación separada. |
| Modificación funcional en vivo | 20% | Preparado | Cambiar una regla/validación, compilar y ejecutar. |
| Explicación de pruebas | 5% | Cumplido | Explicar qué valida cada prueba y por qué aporta confiabilidad. |
| Ejecución de prueba | 15% | Cumplido | Ejecutar `testDebugUnitTest` y mostrar resultado exitoso. |
| APK firmado | 5% | Cumplido | Mostrar APK y `apksigner verify --verbose --print-certs`. |
| Participación técnica | 7% | Parcial | Evidenciar commits personales y Trello; completar nombres/enlaces. |

## Correcciones realizadas

- Room/DAO/repositorio local.
- Validación desacoplada y feedback visual por campo.
- Cuatro roles y selección de cuenta donante/voluntario.
- Recuperación de contraseña y edición de perfil.
- Cámara con permiso runtime y galería.
- API pública REST Countries independiente de Django.
- Estado de carga/error para API externa.
- Resultado polimórfico `AppOutcome` para manejo explícito de errores.
- Pruebas unitarias reales y reporte JaCoCo.
- Firma release, R8, reglas ProGuard y APK verificado.
- Configuración de URLs mediante `BuildConfig`, sin secretos en Git.
- README y guía de defensa.

## Antes de la defensa

1. Agregar el código Django y ejecutar sus migraciones.
2. Confirmar que el emulador puede alcanzar la URL pública del backend.
3. Completar nombres, enlaces GitHub y Trello.
4. Ejecutar pruebas, lint y APK firmado.
5. Mantener el backend activo durante la demostración.
6. Preparar una modificación sencilla: añadir una validación o campo al formulario.
