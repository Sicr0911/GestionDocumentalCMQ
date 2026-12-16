# CMQ Docs — Gestión documental móvil de funcionarios

MVP académico (DSY1105) para la Corporación Municipal de Quilpué, Área Salud.
**Todos los datos son ficticios.** No usar datos reales de funcionarios, credenciales ni tokens.

## Requisitos
- Android Studio con JDK 17 o 21 (Gradle 8.9 no funciona con Java 25: si lo pregunta, elegir JVM 21)
- Android SDK 35 (minSdk 26)

## Ejecución
1. Abrir la carpeta del proyecto en Android Studio.
2. Esperar la sincronización de Gradle.
3. Seleccionar un emulador o dispositivo.
4. Ejecutar `app`.

## Cuentas de prueba (clave `Demo1234`)
| Correo | Perfil |
|---|---|
| funcionario@demo.test | Funcionario (solo su expediente) |
| administrativo@demo.test | Personal administrativo |
| jefatura@demo.test | Jefatura (solo su centro) |
| rrhh@demo.test | Recursos Humanos |
| ti@demo.test | TI y Ciberseguridad (auditoría) |

Tras 5 intentos fallidos la cuenta se bloquea (se reinicia al cerrar la app).

## Arquitectura (MVVM por capas)
```
cl.duoc.cmqdocs/
├── MainActivity.kt, CMQDocsApp.kt
├── data/
│   ├── dao/          FuncionarioDao, DocumentoDao, AuditoriaDao (consultas Room)
│   ├── database/     AppDatabase, tablas (Entidades) y DatosIniciales
│   ├── model/        Usuario, Funcionario, Documento, RegistroAcceso, Sesion, Feriado
│   ├── network/      ApiService, BackendApiService, FeriadosApiService, RetrofitClient, FakeApiService (simulado, opcional)
│   └── repository/   Auth, Funcionario, Documento, Auditoria, Feriado + RepositoryProvider
├── ui/
│   ├── Navigation.kt
│   ├── components/   componentes reutilizables e ImagenDocumento
│   ├── screens/      welcome, login, home, funcionarios, documento, pendientes,
│   │                 auditoria, cuenta, feriados, ScannerScreen.kt
│   └── theme/
└── viewmodel/        un ViewModel por pantalla o flujo + Validaciones y Plazos
```

## Integración REST real: Feriados y plazos
La pantalla **Feriados y plazos** (menú principal, todos los perfiles) consume una API pública real por HTTPS:

| | |
|---|---|
| Base URL | `https://date.nager.at/api/v3/` |
| Endpoint | `GET PublicHolidays/{anio}/CL` |
| data class | `Feriado(date, localName, global)` |
| Flujo | `FeriadosScreen` → `FeriadosViewModel` (StateFlow) → `FeriadoRepository` → `FeriadosApiService` (Retrofit + Gson) |
| Estados | Cargando / Datos / Error con botón **Reintentar** |

Con los feriados recibidos, la app calcula el vencimiento de un plazo en días hábiles (sin sábados, domingos ni
feriados), útil para fijar fechas de entrega de documentos.

## Backend (Spring Boot)
Los datos vienen del backend [cmqdocs-backend](https://github.com/TomasZamora10/cmqdocs-backend)
(Java 17 + Spring Boot, H2). Todas las rutas protegidas llevan el header `Authorization: Bearer <token>`.

| Interfaz Retrofit | Endpoints |
|---|---|
| `ApiService` | `POST auth/login`, `POST auth/logout?motivo=`, `GET funcionarios`, `GET funcionarios/{id}` |
| `BackendApiService` | `GET/POST funcionarios/{id}/documentos` (carga multipart), `GET documentos/pendientes`, `GET/PUT/DELETE documentos/{id}`, `POST documentos/{id}/aprobar`, `POST documentos/{id}/rechazar`, `GET/POST documentos/{id}/archivo`, `POST documentos/{id}/apertura`, `GET auditoria?soloIncidentes=` |

Flujo de un documento: `Pantalla` → `ViewModel` → `DocumentoRepository` → `BackendApiService` (Retrofit) → API.
Lo que responde el servidor se guarda en Room y la pantalla, que observa Room con `Flow`, se actualiza sola.
- **Cargar / editar:** se envía el archivo real (multipart). El servidor valida duplicados, tamaño y que el contenido
  corresponda al formato (un `.exe` renombrado a `.pdf` se rechaza).
- **Abrir:** si el archivo no está en el teléfono, se descarga del servidor a la carpeta privada de la app. Cada
  apertura se avisa al servidor para que quede en su auditoría, aunque se abra la copia ya descargada.
- **Sesión rechazada:** si el servidor responde 401 a una solicitud con token (sesión vencida o datos reiniciados),
  `TokenRechazadoInterceptor` cierra la sesión del teléfono, borra la copia local y vuelve al login con un aviso.
- **Sincronización:** al abrir el inicio y la bandeja se piden el expediente propio y los pendientes; un expediente
  completo solo se pide al abrirlo (en el servidor cada consulta de expediente queda auditada).
- **Sin conexión:** se muestran los datos guardados en Room; cargar, editar, validar o eliminar muestra un error y no
  cambia nada, para que el teléfono nunca quede distinto al servidor.
- **Auditoría (perfil TI):** muestra el registro del servidor, que incluye todos los dispositivos. Se pide por
  páginas de 50 registros; el botón **Cargar más** trae la siguiente. **Solo incidentes** lo filtra el servidor,
  por lo que su total considera todo el registro y no solo lo ya cargado.
- **Deslizar para actualizar:** en el inicio, el expediente y la bandeja de pendientes, deslizar hacia abajo vuelve
  a consultar el servidor. Si no responde, aparece el aviso "Sin conexión" y se muestra lo guardado.

Cómo ejecutarlo:
1. Levantar el backend: abrir `cmqdocs-backend` en IntelliJ y ejecutar **CmqDocsBackend**, o `mvn spring-boot:run`.
   Comprobar en el navegador: <http://localhost:8080/api/salud>.
2. Ejecutar la app en el emulador: usa `http://10.0.2.2:8080/api/` (el `localhost` del PC visto desde el emulador).
3. Opcional, en `local.properties` (no se sube a Git):
   - `cmq.apiUrl=http://192.168.1.20:8080/api/` → teléfono físico en la misma Wi-Fi (IP del PC).
   - `cmq.usarApiFalsa=true` → sin servidor: login y funcionarios simulados (`FakeApiService`) y documentos solo en Room.
   - Si el puerto 8080 está ocupado (por ejemplo por Docker), levantar el backend en otro puerto
     (`mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`) y usar
     `cmq.apiUrl=http://10.0.2.2:8081/api/`.

Android solo permite HTTPS: la tarea `GenerarConfigRed` (`app/build.gradle.kts`) genera `network_security_config.xml`
permitiendo HTTP solo hacia `10.0.2.2`, `localhost` y el servidor de `cmq.apiUrl`, tanto en debug como en el APK
release firmado. Los errores del backend llegan como `{"codigo","mensaje"}` y la app
muestra ese `mensaje` (por ejemplo "Correo o contraseña incorrectos" o la cuenta bloqueada, 423).

## Persistencia
- **Documentos:** con backend, Room guarda una copia de lo que respondió el servidor (para verlos sin conexión).
  Sin backend (`cmq.usarApiFalsa=true`) se crean y modifican solo en Room. CRUD en `DocumentoDao`; las pantallas
  observan los datos con `Flow`.
- **Auditoría local:** cada acción también queda en Room/SQLite (registro de este teléfono).
- **Funcionarios:** vienen de la API y se copian a Room. Sin conexión se muestra lo guardado, con un aviso.
- **Inicio de sesión:** requiere conexión. El token vive solo en memoria.
- **Cierre de sesión:** con backend se borran de Room los documentos, los funcionarios y los archivos descargados,
  para que el siguiente usuario del teléfono no vea datos ajenos. La auditoría local se conserva.

## Recurso nativo: cámara
Pide el permiso `CAMERA` en tiempo de ejecución; si se rechaza, explica la consecuencia y ofrece alternativas.
La foto queda en el almacenamiento privado de la app y se muestra en el formulario y en el detalle del documento.

## Archivos adjuntos
Los PDF, JPG y PNG elegidos con el selector se validan (formato y máximo 10 MB) y se copian al almacenamiento
privado de la app (`filesDir/archivos`). Desde el detalle, **Abrir archivo** los abre con el visor del teléfono
mediante `FileProvider` (permiso de solo lectura temporal). Cada apertura queda en la auditoría como
"Apertura / descarga de archivo".

## Avisos y notificaciones
El inicio muestra los avisos del usuario: documentos **rechazados**, **vencidos**, **por vencer** (30 días) y,
para quien valida, **pendientes de validación**. También se envían como notificación del sistema; en Android 13+
se pide el permiso `POST_NOTIFICATIONS` en tiempo de ejecución. Con la pantalla bloqueada, el contenido queda oculto.
**Revisión en segundo plano:** `RevisionAvisosWorker` (WorkManager) revisa los avisos cada 12 horas aunque la app
esté cerrada, usando la copia guardada en Room (no llama al servidor: el token no se guarda en el teléfono). Así
avisa, por ejemplo, el día en que un documento vence. Cada aviso se notifica una sola vez. Al iniciar sesión se
guarda solo el id del funcionario y si valida documentos; al cerrar sesión se borra.

## Seguridad de la sesión
- **Cierre por inactividad:** tras 5 minutos sin tocar la pantalla la sesión se cierra, queda en la auditoría y el
  login explica el motivo. La sesión y la copia local se borran antes de avisar al servidor.
- **Sin capturas de pantalla** (`FLAG_SECURE`) en funcionarios, expediente, documento, carga y digitalización,
  pendientes y auditoría. Se mantiene al navegar entre ellas.
- Bloqueo tras 5 intentos fallidos y token solo en memoria.

## Limitaciones conocidas del MVP
- La base local no está cifrada; en producción debería cifrarse (por ejemplo, con SQLCipher).
- Los documentos no se sincronizan con SharePoint: esa integración es la siguiente etapa.
- Sin backend (`cmq.usarApiFalsa=true`) los documentos de demostración no tienen archivo. Con backend sí: los
  genera el servidor (contenido ficticio).

## Pruebas
Ejecutar con `gradlew testDebugUnitTest` (116 pruebas locales, sin emulador).

| Clase | Qué prueba |
|---|---|
| `ValidacionesTest` | Reglas del formulario: casos válidos, inválidos y límite |
| `PermisosTest` | Qué puede hacer cada perfil |
| `PlazosTest` | Días hábiles, feriados, fines de semana y validación del plazo (1 a 60) |
| `FeriadoRepositoryTest` | **Mockito**: simula `FeriadosApiService` para probar éxito, sin conexión y error 404 sin usar Internet |
| `AvisosTest` | Avisos de rechazados, vencidos y por vencer (bordes de 0 y 30 días), orden por urgencia y pendientes |
| `TiposArchivoTest` | Tipo MIME, vista previa y tamaño máximo (borde exacto de 10 MB) |
| `InactividadTest` | Regla de 5 minutos (bordes) y **Mockito** sobre `AuthRepository`: cierre y registro en auditoría |
| `MensajeErrorTest` | Mensaje que ve el usuario ante un error HTTP del backend (401, 423, 404, cuerpo no JSON) |
| `DocumentoBackendTest` | **Mockito** sobre el servidor y Room: aprobar guarda la respuesta del servidor; sin red o con 403 Room no cambia; la sincronización no recorre expedientes; conservación del archivo local; si la sesión vence a mitad de una acción se informa el error |
| `CierreSesionTest` | Al cerrar sesión (también por inactividad o sin red) se borra la copia local, antes de avisar al servidor y aunque se salga de la app; si el servidor rechaza el token se cierra e informa; al iniciar se guarda el perfil de avisos |
| `TokenRechazadoInterceptorTest` | Solo un 401 a una solicitud con token cierra la sesión (no el login con clave incorrecta ni un 403) |
| `AuditoriaPaginacionTest` | **Mockito**: la auditoría del servidor se pide de a 50, indica si quedan más páginas y filtra los incidentes |
| `ListaRegistrosTest` | "Cargar más" agrega la página siguiente sin repetir registros |

**Pruebas de interfaz** (Compose, en el emulador): `gradlew connectedDebugAndroidTest` (8 pruebas).

| Clase | Qué prueba |
|---|---|
| `LoginScreenTest` | Errores con campos vacíos y correo mal escrito, mostrar/ocultar contraseña, clave incorrecta e ingreso correcto (API simulada y Room en memoria) |
| `ComponentesTest` | Aviso sin conexión, estado del documento con texto y botón deshabilitado |

## Versión release firmada
1. Crear/seleccionar el keystore **fuera del repositorio** (Build → Generate Signed Bundle / APK → APK → release),
   o crear `keystore.properties` en la raíz con `storeFile`, `storePassword`, `keyAlias` y `keyPassword`.
2. `gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk`. La versión release usa **R8**
   (`isMinifyEnabled` y `isShrinkResources`): el APK baja de 7,7 MB a 1,6 MB. Las clases que Gson lee por
   reflexión se conservan en `app/proguard-rules.pro`.
3. Verificar firma: `apksigner verify --print-certs app-release.apk`.
4. Instalar: `adb install app-release.apk` (si hay una versión debug instalada, desinstalarla antes: la firma es distinta).

`*.jks`, `*.keystore`, `keystore.properties` y los APK están en `.gitignore`: **no se suben a GitHub**.
Versión actual: `versionCode 4`, `versionName 1.3` (mejoras finales: avisos en segundo plano, R8, pruebas de interfaz). La evidencia de la EA3 (v1.1) está en [docs/EVIDENCIA_EA3.md](docs/EVIDENCIA_EA3.md).

