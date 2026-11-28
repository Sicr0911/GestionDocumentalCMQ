# Evidencia EA3 y Semana 15: CMQ Docs

> **Documento completo con capturas:** [Evidencia_CMQDocs_EA3.docx](Evidencia_CMQDocs_EA3.docx). Este archivo
> resume la versión 1.0. Las mejoras de la versión 1.1 (notificaciones, archivos adjuntos, cierre por inactividad
> y bloqueo de capturas) y sus capturas están en el Word y en [evidencia/v1.1/](evidencia/v1.1/).

Proyecto DSY1105, Gestión documental móvil para la Corporación Municipal de Quilpué, Área Salud. Todos los datos son ficticios.
Fecha de verificación: 28/11/2026, emulador Pixel 8 con Android 17.

## Resumen

| Requisito de la guía | Estado | Evidencia |
|---|---|---|
| Endpoint GET real con Retrofit + JSON + data class | ✅ | §1, capturas 04 y 05 |
| Repository → ViewModel → StateFlow → Compose | ✅ | §1 |
| Estados Cargando / Datos / Error y Reintentar | ✅ | capturas 07 y 08 |
| Pruebas JUnit: casos válido, inválido y de borde | ✅ | §2, 51 pruebas en verde |
| Prueba que falló, su causa y su corrección | ✅ | §3 |
| Mockito: dependencia simulada sin usar red | ✅ | §2 (`FeriadoRepositoryTest`) |
| APK release firmado | ✅ | §4 |
| APK instalado y abierto desde el launcher (no desde Run) | ✅ | §5, capturas 01 a 13 |
| Keystore y contraseñas fuera de GitHub | ✅ | §6 |
| Commits descriptivos | ✅ | §7 |

---

## 1. Integración REST real: Feriados y plazos

Cuando se carga un documento, el área de RRHH necesita calcular plazos de entrega en días hábiles. Para eso la app consulta los
feriados de Chile en una API pública real y descuenta sábados, domingos y feriados.

| Elemento | Valor |
|---|---|
| Base URL | `https://date.nager.at/api/v3/` (HTTPS, sin clave) |
| Endpoint | `@GET("PublicHolidays/{anio}/{pais}")` → `GET /PublicHolidays/2026/CL` |
| JSON real | `{"date":"2026-01-01","localName":"Año Nuevo","global":true, ...}` |
| data class | [`Feriado`](../app/src/main/java/cl/duoc/cmqdocs/data/model/Feriado.kt) |
| ApiService | [`FeriadosApiService`](../app/src/main/java/cl/duoc/cmqdocs/data/network/FeriadosApiService.kt) |
| Retrofit | [`RetrofitClient.feriadosApi`](../app/src/main/java/cl/duoc/cmqdocs/data/network/RetrofitClient.kt) con `GsonConverterFactory` |
| Repository | [`FeriadoRepository`](../app/src/main/java/cl/duoc/cmqdocs/data/repository/FeriadoRepository.kt): filtra los feriados nacionales, los ordena y convierte los errores en `Result` |
| ViewModel + StateFlow | [`FeriadosViewModel`](../app/src/main/java/cl/duoc/cmqdocs/viewmodel/FeriadosViewModel.kt) con `FeriadosUiState(cargando, feriados, error)` |
| Compose | [`FeriadosScreen`](../app/src/main/java/cl/duoc/cmqdocs/ui/screens/feriados/FeriadosScreen.kt) con `collectAsStateWithLifecycle` y un `when` para cargando, error y datos |

Recorrido completo: `FeriadosScreen` → `FeriadosViewModel.cargar()` emite `cargando=true` → `FeriadoRepository` → Retrofit hace
`GET /PublicHolidays/2026/CL` → Gson convierte el JSON a `List<Feriado>` → el ViewModel emite los datos → Compose se recompone.

El login y los funcionarios siguen usando el backend simulado (`USE_FAKE_API = true`), porque el backend institucional todavía no existe.

## 2. Pruebas unitarias

Comando: `gradlew testDebugUnitTest`. Resultado: **BUILD SUCCESSFUL, 51 pruebas y 0 fallas.** El reporte HTML está en [evidencia/reporte-pruebas/index.html](evidencia/reporte-pruebas/index.html).

| Clase | Pruebas | Fallas | Qué cubre |
|---|---|---|---|
| `ValidacionesTest` | 24 | 0 | Correo, contraseña, título, archivo, fecha y motivo (válido, inválido y límite) |
| `PermisosTest` | 7 | 0 | Acciones permitidas para cada perfil |
| `PlazosTest` | 17 | 0 | Día hábil, salto de fin de semana, salto de feriado, Fiestas Patrias y plazo 0 (borde); campo de días entre 1 y 60 |
| `FeriadoRepositoryTest` (Mockito) | 3 | 0 | Respuesta exitosa (filtra y ordena), sin Internet (`IOException` → `SinConexionException`) y error 404 con un mensaje claro |

**Mockito:** `mock<FeriadosApiService>()` junto con `whenever(...).thenReturn(...)` y `thenAnswer { throw IOException() }` reemplazan
la API real, así que la prueba no depende de Internet y siempre da el mismo resultado. Se verifica la llamada con `verify(api, times(1))`.

## 3. Prueba que falló y su corrección

Se introdujo intencionalmente un error realista en `Plazos.esDiaHabil`: se quitó la condición `fecha !in feriados`.
Así la regla solo descontaba fines de semana.

```
PlazosTest > plazoSaltaFiestasPatrias FAILED
    expected:<2026-09-21> but was:<2026-09-18>
PlazosTest > plazoSaltaFeriado FAILED
    expected:<2026-12-09> but was:<2026-12-08>
PlazosTest > feriadoEnDiaDeSemanaNoEsHabil FAILED
Tests: 17, fallas: 3
```

**Causa:** sin la revisión de feriados, el 18/09 y el 08/12 contaban como días hábiles.
**Corrección:** se restauró `fecha !in feriados` y se ejecutó de nuevo la suite completa: 51 de 51 pruebas en verde.

## 4. APK release firmado

| Dato | Valor |
|---|---|
| Comando | `gradlew assembleRelease` (firma con `signingConfigs.release`) |
| Archivo | `app/build/outputs/apk/release/app-release.apk` (7,6 MB) |
| Versión | `versionCode 1`, `versionName 1.0`, `applicationId cl.duoc.cmqdocs` |
| Verificación | `apksigner verify --print-certs`: **Verifies**, esquema v2, 1 firmante |
| Certificado | `CN=CMQ Docs, OU=DSY1105, O=Duoc UC (proyecto academico), L=Quilpue, C=CL` |
| SHA-256 del certificado | `f925c52fe1a0d3a816675acbe6320e222ef0149c880ff9db50e18819565c70db` |
| SHA-256 del APK | `1AF5E5C4500FB18613EA158CBB7E36CD418CAF9CCA7A2F16B179E28918FEF883` |
| Minificación | `isMinifyEnabled = false`, para no agregar R8 a última hora (la guía lo recomienda) |

El APK no es `app-debug.apk` ni `app-release-unsigned.apk`. Lo firma una clave de release propia, no la de depuración.

## 5. Instalación y pruebas de la release

Primero se desinstaló la versión debug, que tiene otra firma. Después se instaló con `adb install app-release.apk`, que devolvió `Success`
([instalacion-adb.txt](evidencia/instalacion-adb.txt)). En `dumpsys package` el paquete aparece con `versionName=1.0` y sin el flag `DEBUGGABLE`.
La app se abrió desde el launcher. Durante todas las pruebas, `logcat -b crash` registró **0 caídas**.

| # | Prueba | Resultado | Captura |
|---|---|---|---|
| 01 | Abrir desde el launcher | Inicia sin Android Studio | [01](evidencia/01-inicio-launcher.png) |
| 02 | Login con correo "rrhh" y contraseña de 3 caracteres | Errores visibles en ambos campos | [02](evidencia/02-login-validacion.png) |
| 03 | Login válido (perfil RRHH) | Menú principal según el perfil | [03](evidencia/03-home.png) |
| 04 | Feriados desde la API real | Datos 2026 recibidos; plazo de 5 días hábiles desde el sáb 28/11 → vie 04/12 | [04](evidencia/04-feriados-datos-api.png) |
| 05 | Plazo de 7 días hábiles | Salta el feriado del 08/12 → mié 09/12 | [05](evidencia/05-plazo-salta-feriado.png) |
| 06 | Plazo "0" | "Usa un plazo entre 1 y 60 días hábiles" | [06](evidencia/06-plazo-invalido.png) |
| 07 | Modo avión + Recargar | Estado de error "Sin conexión…" y botón Reintentar, sin cierre de la app | [07](evidencia/07-sin-internet-error.png) |
| 08 | Red restaurada + Reintentar | Los datos vuelven a cargar | [08](evidencia/08-reintentar-con-internet.png) |
| 09 | Funcionarios | Listado con búsqueda | [09](evidencia/09-funcionarios.png) |
| 10 | Cámara, primera vez | Se pide el permiso `CAMERA` en tiempo de ejecución | [10](evidencia/10-permiso-camara.png) |
| 11 | Foto tomada | Vista previa en la app | [11](evidencia/11-foto-capturada.png) |
| 12 | Guardar documento con foto | Detalle con estado "Pendiente de validación" | [12](evidencia/12-documento-guardado.png) |
| 13 | Force-stop, reabrir y volver a iniciar sesión | El documento sigue en Pendientes (persistencia en Room) | [13](evidencia/13-persistencia-tras-reabrir.png) |

## 6. Seguridad de la firma

- El keystore está **fuera del repositorio**, en una carpeta privada del equipo. Debe respaldarse junto con sus credenciales, porque sin él no se puede publicar una actualización de la app.
- Las credenciales se leen desde `keystore.properties`, un archivo local que **está en `.gitignore`**. `build.gradle.kts` no tiene ninguna contraseña escrita.
- `.gitignore` excluye `*.jks`, `*.keystore`, `keystore.properties`, `*.apk` y `*.aab`.
- `git ls-files | grep -Ei 'jks|keystore|\.apk'` no devuelve resultados: en el repositorio no hay secretos ni artefactos.

## 7. Commits de esta etapa

```
Integra endpoint GET de feriados con Retrofit y calculo de plazos
Agrega pruebas de plazos y prueba del Repository con Mockito
Configura firma release y documenta la generacion del APK
Agrega evidencia de pruebas y release (EA3 / Semana 15)
```
