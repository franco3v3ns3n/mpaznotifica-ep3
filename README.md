# MPAZ Notifica

Aplicación móvil Android (Kotlin, Jetpack Compose, Material Design 3, MVVM, Room) para la Escuela Escritora Marcela Paz (San Bernardo): reemplaza el flujo analógico de comunicaciones escolares por emisión, segmentación y trazabilidad de comunicados hacia apoderados, con permisos de emisión diferenciados por perfil.

Es un MVP académico. La entrega EP3 funciona exclusivamente en **modo local** con Room y despacho simulado. La integración con la API REST está aplazada y sus puntos pendientes se conservan como `TODO(E3-n)`. Toda la información es **100 % ficticia** (RNF-04). Los apoderados son destinatarios finales y no operan la app.

## Integrantes y contribuciones

| Cuenta registrada en Git | Contribuciones verificables en el historial |
|---|---|
| @franco3v3ns3n | Incorporación de la base E3, correcciones de compilación, estabilización del modo local y protección de la configuración de firma, configuración de JaCoCo y pruebas del repositorio local y Room. |

El historial disponible registra una sola cuenta de autoría para estos cambios.

## Perfiles y usuarios de prueba

| Perfil | Usuario | Clave | Puede emitir |
|---|---|---|---|
| Inspectoría General (emisor principal) | `inspectoria@mpaznotifica.cl` | `inspectoria123` | Todos los tipos y los cuatro alcances. Configura el canal preferente de los apoderados. |
| Profesor/a Jefe 4° Básico A | `profesor.4basicoA@mpaznotifica.cl` | `profesor123` | Tipos pedagógica, citación y salida pedagógica, solo hacia su curso o un apoderado de su curso. |
| Profesor/a Jefe 2° Básico A | `profesor.2basicoA@mpaznotifica.cl` | `profesor123` | Igual que el anterior, para 2° Básico A. |

Las credenciales de la tabla son ficticias. La aplicación almacena el SHA-256 de `sal de demo + clave` (`domain/Credenciales.kt`). La sal es fija y solo sirve para fines didácticos.

## Requerimientos

| Código | Requerimiento | Estado en la entrega | Dónde |
|---|---|---|---|
| RF-01 | Inicio de sesión diferenciado por perfil | Local: implementado. API: TODO E3-8 | `ui/screen/LoginScreen.kt`, `MpazNotificaViewModel.iniciarSesion`, `domain/Credenciales.kt` |
| RF-02 | Opciones de emisión según perfil | Implementado | `ReglasComunicado.tiposPermitidos` y `alcancesPermitidos` |
| RF-03 | Redactar con asunto, cuerpo, tipo y PDF opcional | Implementado | `RedactarComunicadoScreen.kt`, `nativo/ArchivosPdf.kt`, `ReglasComunicado.validar` y `errorAdjunto` |
| RF-04 | Cuatro alcances de destinatarios | Implementado | `ReglasComunicado.destinosPara` y `resolverApoderados` |
| RF-05 | Inspectoría emite a los cuatro alcances | Implementado | `ReglasComunicado.alcancesPermitidos` |
| RF-06 | Profesor/a Jefe solo a su curso | Implementado. Profesor/a Jefe emite a su curso o a uno de sus apoderados | `ReglasComunicado.alcancesPermitidos`, `validar` |
| RF-07 | Simulación de despacho por canal con servicios mock | Local: implementado. API: aplazada | `data/remote/ServiciosMock.kt`, `Despachador.kt`, `MensajeriaApi.kt` |
| RF-08 | Estado despachado/fallido por destinatario | Implementado | `EnvioDestinatario`, `Despachador`, `DetalleComunicadoScreen.kt` |
| RF-09 | Bitácora de comunicados para perfiles emisores | Local: implementado. API: TODO E3-6 | `HistorialScreen.kt`, `MpazRepository` |
| RF-10 | Filtros por fecha, tipo y emisor | Implementado | `domain/ReglasHistorial.kt`, `HistorialScreen.kt` |
| RF-11 | Registro automático de autor, fecha/hora, contenido, destinatarios y canal | Local: implementado. API: TODO E3-7a | `Comunicacion` + `EnvioDestinatario`, `MpazRepository.registrarEnvio` |
| RF-12 | Autorización con firma legal: solo informativa | Implementado | Casilla de firma física en `RedactarComunicadoScreen`; fuerza correo y agrega el aviso (`ReglasComunicado.canalDe`, `cuerpoFinal`). No se capturan firmas. |
| RF-13 | Canal preferente del apoderado, editable solo por Inspectoría | Local: implementado. API: TODO E3-7b | `ui/screen/apoderados/ApoderadosScreen.kt`, `ReglasComunicado.puedeConfigurarCanal`, `ValidadorContacto.canalesDisponibles` |
| RN-01 | Profesor/a Jefe sin colegio completo ni otro curso | Implementado en modo local | `ReglasComunicado.validar` |
| RN-02 | Registro inmutable | Implementado | DAOs sin `@Update`/`@Delete` de uso y triggers SQLite (`data/local/AppDatabase.kt`) |
| RNF-01 | Material 3, alertas de confirmación, navegación clara | Implementado | `ui/`, `navigation/AppNavigation.kt` |
| RNF-02 | Wi-Fi o datos móviles; sin modo offline exigido | La entrega usa la base del dispositivo y funciona sin conexión. Modo servidor aplazado | `MpazRepository`, `RoomCache`, `SelectorFuente`, `FuenteLocal` |
| RNF-03 | Sin cámara, micrófono, GPS ni biometría | Cumplido | `AndroidManifest.xml` (INTERNET, ACCESS_NETWORK_STATE, POST_NOTIFICATIONS, VIBRATE) |
| RNF-04 | Datos ficticios | Cumplido | `data/MockData.kt` |

**RF-13 (requerimiento del caso para esta entrega).** El apoderado tiene un canal de contacto preferente (Correo electrónico, SMS o WhatsApp). Solo Inspectoría General puede cambiarlo, y solo hacia un canal para el que el apoderado tenga un dato de contacto válido; el Profesor/a Jefe puede ver el canal pero no cambiarlo. El canal elegido se usa en los despachos posteriores (salvo las autorizaciones con firma física, que van siempre por correo, RF-12).

### Supuestos pendientes de confirmar con la institución

- Un apoderado puede tener más de un pupilo (AP1 tiene dos).
- Talleres como entidad propia con pupilos inscritos; el Profesor/a Jefe no emite hacia talleres.
- Sin estado interno de "firma pendiente": la app solo informa.
- Un único intento de despacho por destinatario, sin reintentos; adjunto PDF de hasta 5 MB.
- El contrato REST (`ApiService`, `MensajeriaApi`, DTO) es propio mientras no exista el formato oficial del backend de la institución.
- El PDF adjunto queda guardado en el dispositivo.

## Recursos nativos

- **Selector de archivos del sistema (SAF)** para el PDF adjunto, con copia a `filesDir/adjuntos`.
- **Notificación local** al finalizar un envío, con solicitud del permiso `POST_NOTIFICATIONS` (Android 13+); al tocarla se abre la app.
- **Vibración** al confirmar el resultado del envío.

## Arquitectura

```
app/src/main/java/com/mpaznotifica/app
├── model/        Entidades de dominio y formularios (Kotlin puro)
├── domain/       Reglas de negocio puras, testeables en JVM (ReglasComunicado, ReglasHistorial,
│                 ValidadorContacto, Credenciales, Fechas, DatosReferencia)
├── data/
│   ├── local/    Room: entidades, DAOs, mapeos, AppDatabase (base local y caché de la API)
│   ├── remote/   Contrato y capa remota:
│   │               Dtos, ApiService, MensajeriaApi, ApiResult, SesionApi, Despachador   (completos)
│   │               ApiClient, ManejadorErrores, Mapeadores, FuenteRemota,
│   │               UrlServidor, ConfiguracionServidor                                   (TODO E3-n)
│   ├── repository/ SelectorFuente (elige la fuente según la preferencia de modo), FuenteLocal (solo Room),
│   │               FuenteServidor + MpazRepository (modo servidor: TODO E3-6 a E3-8),
│   │               CacheLocal / AlmacenLocal / RoomCache (completas), PreferenciaModo (local / servidor)
│   └── MockData.kt  Base sintética inicial
├── nativo/       Archivos PDF (SAF), notificación local, vibración, estado de red
├── viewmodel/    MpazNotificaViewModel (StateFlow; el modo local / servidor se lee en cada operación)
├── navigation/   Grafo único de navegación con control de sesión
└── ui/           Tema, componentes comunes (incl. diálogo "Servidor") y pantallas (Compose)
```

Flujo en modo local: pantalla (Compose) → `MpazNotificaViewModel` (StateFlow) → `SelectorFuente` → `FuenteLocal` → Room (base local, reglas del dominio) / `Despachador` → `MensajeriaSimulada`.

La estructura remota queda preparada para una integración futura. Room mantiene bases independientes para el modo local y la caché prevista del servidor.

Las reglas de negocio en `domain/` se prueban en JVM. Las pruebas de persistencia usan Room y SQLite con Robolectric y bases de prueba aisladas.

## Cómo ejecutar

1. Abrir el proyecto en Android Studio con Android SDK 35 y JDK 21 para Gradle. El código apunta a JVM 11.
2. Mantener `HABILITAR_MODO_SERVIDOR=false` en `gradle.properties`. La compilación de entrega arranca en modo local incluso si el dispositivo conserva una preferencia antigua de servidor.
3. Sincronizar Gradle y ejecutar el módulo `app` en un dispositivo o emulador con Android 7.0 (API 24) o superior. Para compilar el APK Debug desde PowerShell, ejecutar `.\gradlew.bat :app:assembleDebug --console=plain`.
4. Ingresar con un usuario de prueba. Room carga los datos ficticios en el primer arranque.

La opción **Restablecer datos locales** borra los registros creados en el dispositivo y repone los datos de ejemplo.

### Modo servidor aplazado

Por instrucción del profesor, la integración REST y el backend se aplazaron por falta de ambiente. Quedan pendientes la configuración y la prueba de conexión, el cliente y la autenticación REST, los mapeos, la sincronización y las escrituras remotas, el despacho por API y sus pruebas. El selector y la configuración del servidor quedan deshabilitados en la entrega EP3.

## Mapa de TODO de la Experiencia 3

Buscar todos los huecos con `grep -rn "TODO(E3" app/src` (en Android Studio: búsqueda global de `TODO(E3`). Cada TODO indica qué hacer, en qué archivo y el criterio de aceptación.

| TODO | Archivo | Qué |
|---|---|---|
| E3-1a a E3-1d | `data/remote/ApiClient.kt` | Interceptor de token, `OkHttpClient` (timeouts), `Retrofit` con Gson, `api()` y `mensajeria()` |
| E3-2 | `data/remote/ManejadorErrores.kt` | `llamar`: envolver una llamada en `ApiResult` |
| E3-3a, E3-3b | `data/remote/ManejadorErrores.kt` | Excepciones y códigos HTTP (400/401/403/404/405/409/422/5xx) a errores en español |
| E3-4a a E3-4j | `data/remote/Mapeadores.kt` | DTO ↔ modelo, rechazando respuestas incompletas |
| E3-5a a E3-5f | `data/remote/FuenteRemota.kt` | Una función por endpoint usado por la app |
| E3-6 | `data/repository/MpazRepository.kt` | `sincronizar`: API → Room, todo o nada, sin red conserva la caché |
| E3-7a, E3-7b | `data/repository/MpazRepository.kt` | Escrituras API primero (comunicado y canal preferente) |
| E3-8a, E3-8b | `data/repository/MpazRepository.kt` | Login y logout contra `/auth/login` y `/auth/logout` |
| E3-9a | `data/remote/UrlServidor.kt` | Validación de la dirección del servidor |
| E3-9b | `data/remote/ConfiguracionServidor.kt` | Dirección activa, guardar y restaurar |
| E3-9c | `data/remote/ApiClient.kt` | `probarConexion` (`GET /health`) |
| E3-P4 | `src/test` y `src/androidTest` | Pruebas esqueleto con `@Ignore("E3: completar")` y la lista de casos |

## Cómo correr las pruebas

```powershell
.\gradlew.bat :app:testDebugUnitTest --console=plain
```

Pruebas JVM (JUnit 4, Robolectric, `kotlinx-coroutines-test`, MockWebServer y MockK) en `app/src/test`:

- Completas (reglas de negocio, no se modifican): selector de modo local/servidor y flujos locales (`app/src/test/.../modo/`), credenciales, reglas de emisión por perfil, validación, adjuntos, firma física, canal preferente, historial y filtros, fechas, despacho simulado e integridad de la base sintética.
- Esqueletos de la capa remota en `app/src/test/.../remote/` (`CapaRemotaTest`, `MapeadoresYServidorTest`, `RepositorioRemotoTest`): están con `@Ignore("E3: completar")` y llevan comentada la lista de casos que deben cubrir.

Prueba de interfaz (Compose UI Test) en `app/src/androidTest` (`LoginUiTest`): `./gradlew connectedDebugAndroidTest` con un emulador o dispositivo conectado.

**Resultado verificado:** 117 pruebas JVM aprobadas, 0 fallidas y 43 ignoradas de la capa remota aplazada. Informe HTML en `app/build/reports/tests/testDebugUnitTest/index.html` y XML en `app/build/test-results/testDebugUnitTest/`.

### Cobertura unitaria local

Desde la raíz del repositorio, ejecutar con JDK 21:

```powershell
.\gradlew.bat :app:coberturaDebugUnitTest --console=plain
```

**Cobertura verificada del Repository local con persistencia: 88,11 % de líneas** (326 de 370) y **91,30 % de ramas** (84 de 92). El resultado de líneas supera el mínimo del 80 % para el Repository. Se calcula sobre los paquetes `data/repository` y `data/local` incluidos en el informe, según las exclusiones descritas abajo.

JaCoCo 0.8.13 genera `app/build/reports/jacoco/coberturaDebugUnitTest/html/index.html` y `app/build/reports/jacoco/coberturaDebugUnitTest/cobertura.xml`. La tarea ejecuta `testDebugUnitTest` cuando corresponde. Gradle guarda los informes en `app/build/`, fuera de Git.

- El alcance incluye `viewmodel`, `domain`, `model`, `data/repository`, `data/local` y el despachador y
  los servicios de mensajería simulada. Las clases locales sin pruebas, como el ViewModel,
  permanecen en el denominador. Las preferencias y Room se incluyen en la medición. Las clases mixtas se cuentan completas.
- La ruta de servidor aplazada queda fuera. Incluye `FuenteServidor`, `MpazRepository` (que opera
  sobre la caché de servidor), `EstudianteRemoto`, `ReferenciaRemota`, `PruebaServidor` y el resto de
  `data/remote` (clientes, contratos, DTO y adaptadores HTTP).
- El informe de lógica excluye pantallas, navegación, arranque y utilidades nativas, así como los
  datos de demostración de `MockData` y el código generado de Room y Android.
- La cobertura proviene de la suite JVM. La verificación del APK en el teléfono queda fuera de esta medición.

## Cómo generar el APK firmado

El proyecto no incluye llaves. El build `release` funciona sin firma (APK sin firmar); si se definen estas cuatro propiedades, se firma automáticamente:

| Propiedad | Contenido |
|---|---|
| `MPAZ_STORE_FILE` | Ruta absoluta al keystore (`.jks`) |
| `MPAZ_STORE_PASSWORD` | Clave del keystore |
| `MPAZ_KEY_ALIAS` | Alias de la llave |
| `MPAZ_KEY_PASSWORD` | Clave de la llave |

Gradle busca las propiedades en `keystore.properties` en la raíz del proyecto, en las propiedades de Gradle (por ejemplo, `~/.gradle/gradle.properties`) y en las variables de entorno, en ese orden. Copia `keystore.properties.example` a `keystore.properties` y completa los valores localmente. Guarda la llave fuera del repositorio y mantén `keystore.properties` y las contraseñas fuera de Git y del paquete de entrega.

Para generar un Release firmado en el futuro, configura las cuatro propiedades apuntando a la llave de evaluación y ejecuta desde PowerShell:

```powershell
.\gradlew.bat :app:assembleRelease --console=plain
apksigner verify --verbose --print-certs app\build\outputs\apk\release\app-release.apk
```

Usa `apksigner` de Android SDK Build-Tools. El APK entregable se verificó correctamente con **APK Signature Scheme v2** y un certificado RSA de 2048 bits. Huella SHA-256 pública del certificado:

```
f39752f0e950037b40d792ef0d4d1085f13c8236241dc3f776ad145f9b8380f0
```

## Archivos de entrega

La carpeta local `%USERPROFILE%\Documents\MPAZ-EP3-Entrega` queda fuera del repositorio público. Contiene:

| Archivo | Contenido |
|---|---|
| `MPAZ-Notifica-EP3-release.apk` | APK Release firmado. Instalado y probado en un Samsung SM-A236M con Android 14 (API 34), con login, permisos por perfil, despacho simulado, historial y persistencia Room. |
| `mpaz-evaluacion.jks` | Copia de la llave exclusiva de evaluación. Solo para el canal privado que indique el profesor, si la actividad de AVA la solicita. |

La llave original se conserva en `%USERPROFILE%\Documents\LlavesAndroid\mpaz-evaluacion.jks`. El APK de entrega tiene este SHA-256:

```
ABAF0CCA9C7585C9E9A002B5A18F16800B3867E720DFAE8912F6E10102C7E24F
```
