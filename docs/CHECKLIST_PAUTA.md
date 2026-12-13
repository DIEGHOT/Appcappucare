# Checklist EFT DSY1105 (encargo 20 % + defensa 80 %)

Basado en los documentos oficiales: «EFT Encargo» y «EFT Presentación».

## A. Encargo (20 %) — entrega grupal

| Indicador | % | Evidencia en el proyecto | Estado |
|---|---|---|---|
| IE1.3.1 POO (clases, herencia, polimorfismo) | 10 | `model/Rol.kt` (enum con propiedades abstractas sobrescritas por rol), `AppError` (jerarquía sellada), `DataState` | Listo |
| IE2.3.1 Modularidad + persistencia local | 10 | MVVM por paquetes; Room en `data/local` (`AppDatabase`, DAOs, entidades) | Listo |
| IE2.3.2 GitHub y Trello | 10 | Commits distribuidos en GitHub (`DIEGHOT/Appcappucare`); tablero Trello público del Equipo 5 | Listo |
| IE2.4.1 Dos recursos nativos | 15 | Cámara (CameraX + ML Kit, escáner), galería/foto del insumo y notificaciones locales | Listo |
| IE3.1.1 App completa sin errores | 15 | Login, registro, recuperar contraseña, perfil, inventario, formulario, movimiento, historial, mercado | Listo |
| IE3.1.2 Microservicios con BD | 20 | `usuarios` (8083), `productos` (8081), `movimientos` (8082), H2 | Listo |
| IE3.1.3 API externa | 5 | mindicador.cl + respaldo open.er-api.com (Retrofit) | Listo |
| IE3.2.1 Pruebas unitarias ≥ 80 % | 10 | `app/src/test/...` (JUnit + MockK: `model` 93 %, `viewmodel` 92 %, `repository` 84 %) | Listo |
| IE3.3.1 APK firmado | 5 | `keystore/cappucare-release.jks`, `keystore.properties`, `release/Cappucare-v2.0-release.apk` | Listo |

### Entregables obligatorios
- [x] GitHub **público**: código de app + microservicios, README completo, APK firmado y `.jks`
- [x] README con: nombre, integrantes, funcionalidades, endpoints (propios y externos), cómo ejecutar, APK y ubicación del .jks, evidencia de commits por persona
- [x] AVA paso 1: **un** integrante sube el proyecto comprimido en ZIP (app + microservicios)
- [x] AVA paso 2: **cada** integrante completa el formulario individual (nombre completo, N.º de equipo = 5, nombre del proyecto = Cappucare)
- [x] Video MP4 breve grupal con la presentación; **cada integrante relata una parte**
- [x] Sin commits al repositorio después de la fecha límite

## B. Defensa individual (80 %) — 15 min máx., presencial

| Tema | % | Qué mostrar |
|---|---|---|
| Excepciones (try-catch + mensaje en UI) | 4 | `llamarRed` en el repositorio, `AppError`, mensajes en pantalla |
| Persistencia local en vivo | 5 | Room: insertar/actualizar/recuperar; DAO y entidades |
| Arquitectura MVVM + herramientas | 5 | Carpetas, ViewModel/Repository/Screens/Model, GitHub y Trello |
| Recursos nativos: explicación | 5 | Permisos CAMERA y POST_NOTIFICATIONS, flujo |
| Recurso nativo en vivo | 5 | Escanear o tomar foto y mostrarla con bordes/redondeo |
| Diseño visual y navegación | 5 | Material 3, colores, jerarquía, formularios validados |
| Backend (entidades, controladores, rutas) | 7 | Los 3 microservicios y su consumo desde la app |
| Nuevo formulario/componente con validaciones | 12 | Se pide **en vivo** |
| Modificación en tiempo real (app + microservicio/BD) | 20 | Se pide **en vivo** |
| Rol de las pruebas unitarias | 5 | Seguridad, estabilidad, confiabilidad |
| Ejecutar una prueba unitaria en vivo | 15 | Qué se prueba, qué se mockea, qué se espera |
| Explicar generación del APK firmado | 5 | .jks, `signingConfigs`, `assembleRelease` |
| Participación en GitHub y Trello | 7 | Commits propios, tarjetas propias |