# CMQ Docs — Gestión documental móvil de funcionarios

MVP académico (DSY1105) para la Corporación Municipal de Quilpué, Área Salud.
**Todos los datos son ficticios.** No usar datos reales de funcionarios, credenciales ni tokens.

## Requisitos
- Android Studio con JDK 17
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
├── MainActivity.kt
├── data/
│   ├── dao/          FuncionarioDao, DocumentoDao (consultas Room)
│   ├── database/     AppDatabase y tablas (caché local, solo metadatos)
│   ├── model/        Usuario, Funcionario, Documento, RegistroAcceso, Sesion
│   ├── network/      ApiService, RetrofitClient, FakeApiService (backend simulado)
│   └── repository/   Auth, Funcionario, Documento, Auditoria + RepositoryProvider
├── ui/
│   ├── Navigation.kt
│   ├── components/   componentes reutilizables
│   ├── screens/      welcome, login, home, funcionarios, documento, pendientes,
│   │                 auditoria, cuenta, ScannerScreen.kt
│   └── theme/
└── viewmodel/        un ViewModel por pantalla o flujo + Validaciones
```

## Red o base local
El Repository intenta primero la API. Si responde, guarda los metadatos en Room.
Si no hay conexión, muestra lo guardado con un aviso "Sin conexión".
Cargar, aprobar y rechazar siempre requieren red, porque deben quedar registradas en el servidor.
La base local se vacía al iniciar y al cerrar sesión.
Para probarlo: abre un expediente, activa el modo avión del emulador y vuelve a abrirlo.

## Pruebas
`ValidacionesTest` (23 casos: válido, inválido y límite). Ejecutar con `gradlew testDebugUnitTest`
o con clic derecho sobre la clase en Android Studio > Run.

Para conectar un backend real: en `app/build.gradle.kts` cambiar `API_BASE_URL` y poner `USE_FAKE_API` en `false`.
