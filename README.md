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
│   ├── model/        Usuario, Funcionario, Documento, RegistroAcceso, Sesion
│   ├── network/      ApiService, RetrofitClient, FakeApiService (backend simulado)
│   └── repository/   Auth, Funcionario, Documento, Auditoria + RepositoryProvider
├── ui/
│   ├── Navigation.kt
│   ├── components/   componentes reutilizables e ImagenDocumento
│   ├── screens/      welcome, login, home, funcionarios, documento, pendientes,
│   │                 auditoria, cuenta, ScannerScreen.kt
│   └── theme/
└── viewmodel/        un ViewModel por pantalla o flujo + Validaciones
```

## Persistencia
- **Documentos y auditoría:** se guardan en Room/SQLite y sobreviven al cierre de la app y de la sesión.
  CRUD en `DocumentoDao`; las pantallas observan los datos con `Flow`.
- **Funcionarios:** vienen de la API y se copian a Room. Sin conexión se muestra lo guardado, con un aviso.
- **Inicio de sesión:** requiere conexión. El token vive solo en memoria.

## Recurso nativo: cámara
Pide el permiso `CAMERA` en tiempo de ejecución; si se rechaza, explica la consecuencia y ofrece alternativas.
La foto queda en el almacenamiento privado de la app y se muestra en el formulario y en el detalle del documento.

## Limitaciones conocidas del MVP
- La base local no está cifrada; en producción debería cifrarse (por ejemplo, con SQLCipher).
- Los documentos no se sincronizan con SharePoint: esa integración es la siguiente etapa.
- De los archivos elegidos con el selector solo se guarda el nombre; la vista previa existe para fotos de la cámara.

## Pruebas
`ValidacionesTest` y `PermisosTest`: casos válidos, inválidos y límite. Ejecutar con `gradlew testDebugUnitTest`.

Para conectar un backend real: en `app/build.gradle.kts` cambiar `API_BASE_URL` y poner `USE_FAKE_API` en `false`.
