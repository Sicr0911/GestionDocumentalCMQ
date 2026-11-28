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
│   ├── network/      ApiService, FeriadosApiService, RetrofitClient, FakeApiService (backend simulado)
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
feriados), útil para fijar fechas de entrega de documentos. El login y los funcionarios siguen usando el backend
simulado (`USE_FAKE_API = true`) hasta que exista el backend institucional.

## Persistencia
- **Documentos y auditoría:** se guardan en Room/SQLite y sobreviven al cierre de la app y de la sesión.
  CRUD en `DocumentoDao`; las pantallas observan los datos con `Flow`.
- **Funcionarios:** vienen de la API y se copian a Room. Sin conexión se muestra lo guardado, con un aviso.
- **Inicio de sesión:** requiere conexión. El token vive solo en memoria.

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
Los avisos se calculan al iniciar sesión (no hay revisión en segundo plano).

## Seguridad de la sesión
- **Cierre por inactividad:** tras 5 minutos sin tocar la pantalla la sesión se cierra, queda en la auditoría y el
  login explica el motivo.
- **Sin capturas de pantalla** (`FLAG_SECURE`) en funcionarios, expediente, documento, pendientes y auditoría.
- Bloqueo tras 5 intentos fallidos y token solo en memoria.

## Limitaciones conocidas del MVP
- La base local no está cifrada; en producción debería cifrarse (por ejemplo, con SQLCipher).
- Los documentos no se sincronizan con SharePoint: esa integración es la siguiente etapa.
- Los documentos de demostración precargados no tienen archivo real en el teléfono.

## Pruebas
Ejecutar con `gradlew testDebugUnitTest` (81 pruebas locales, sin emulador).

| Clase | Qué prueba |
|---|---|
| `ValidacionesTest` | Reglas del formulario: casos válidos, inválidos y límite |
| `PermisosTest` | Qué puede hacer cada perfil |
| `PlazosTest` | Días hábiles, feriados, fines de semana y validación del plazo (1 a 60) |
| `FeriadoRepositoryTest` | **Mockito**: simula `FeriadosApiService` para probar éxito, sin conexión y error 404 sin usar Internet |
| `AvisosTest` | Avisos de rechazados, vencidos y por vencer (bordes de 0 y 30 días), orden por urgencia y pendientes |
| `TiposArchivoTest` | Tipo MIME, vista previa y tamaño máximo (borde exacto de 10 MB) |
| `InactividadTest` | Regla de 5 minutos (bordes) y **Mockito** sobre `AuthRepository`: cierre y registro en auditoría |

## Versión release firmada
1. Crear/seleccionar el keystore **fuera del repositorio** (Build → Generate Signed Bundle / APK → APK → release),
   o crear `keystore.properties` en la raíz con `storeFile`, `storePassword`, `keyAlias` y `keyPassword`.
2. `gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk`.
3. Verificar firma: `apksigner verify --print-certs app-release.apk`.
4. Instalar: `adb install app-release.apk` (si hay una versión debug instalada, desinstalarla antes: la firma es distinta).

`*.jks`, `*.keystore`, `keystore.properties` y los APK están en `.gitignore`: **no se suben a GitHub**.
Versión actual: `versionCode 2`, `versionName 1.1`. Evidencia de la entrega en [docs/EVIDENCIA_EA3.md](docs/EVIDENCIA_EA3.md).

Para conectar un backend real: en `app/build.gradle.kts` cambiar `API_BASE_URL` y poner `USE_FAKE_API` en `false`.
