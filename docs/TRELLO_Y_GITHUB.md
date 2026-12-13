# Trabajo en equipo: Trello y GitHub — Equipo 5

Organización del desarrollo colaborativo entre **Benjamín Rojas** y **Diego Sanzana** para la Evaluación Final Transversal de **Cappucare (DSY1105)**.

## Tablero de Trello

- **Tablero público:** https://trello.com/b/6I96ISIN/equipo-5-cappucare
- **Captura de respaldo:** `docs/capturas/trello.png`
- **Columnas utilizadas:** `Por hacer` → `En progreso` → `Hecho`

### Distribución de tareas del equipo

| Tarea / Módulo | Responsable |
|---|---|
| Arquitectura MVVM, navegación y diseño Material 3 | Diego Sanzana |
| CRUD de insumos médicos y validaciones en ViewModel | Diego Sanzana |
| Recursos nativos: Cámara, Galería y Escáner ML Kit | Diego Sanzana |
| Pruebas unitarias (JUnit + MockK, cobertura ≥ 80 %) | Diego Sanzana |
| Microservicios Spring Boot (`usuarios`, `productos`, `movimientos`) | Benjamín Rojas |
| Caché local con Room y modo sin conexión | Benjamín Rojas |
| Autenticación por roles, recuperar contraseña y perfil | Benjamín Rojas |
| API externa (`mindicador.cl` + respaldo) y notificaciones locales | Benjamín Rojas |
| Firma digital (`.jks`) y generación de APK release v2.0 | Benjamín Rojas |
| Documentación, entrega en GitHub/AVA y video grupal | Ambos |

## Flujo de GitHub

- **Repositorio público:** https://github.com/DIEGHOT/Appcappucare
- **Estructura integrada:** aplicación Android en `app/` y microservicios Spring Boot en `backend/`.
- **Identidad de commits:** cada integrante registra sus avances con su propia cuenta (`git shortlog -sn`) y `.mailmap` unifica los alias históricos.
- **Control de entrega:** el repositorio se congela antes de la fecha límite establecida en AVA.