# 💊 Cappucare — Control inteligente y oportuno de existencias

> Aplicación móvil Android (Kotlin + Jetpack Compose) conectada a **microservicios Spring Boot** para controlar las existencias de insumos médicos de Cappucare y mantener la trazabilidad de sus ingresos y ventas.

---

## 1. Nombre del proyecto

**Cappucare** (`cl.duoc.cappucare`) · Evaluación Final Transversal (EFT) · DSY1105 · Equipo grupo 5

## 2. Integrantes

| Nombre | Rol |
|---|---|
| **Benjamín Rojas** | Desarrollador |
| **Diego Sanzana** | Desarrollador |

| | |
|---|---|
| **Asignatura** | DESARROLLO DE APLICACIONES MÓVILES_004D (DSY1105) |
| **Repositorio** | https://github.com/DIEGHOT/Appcappucare |
| **Tablero Trello** | https://trello.com/b/6I96ISIN/equipo-5-cappucare |
| **Caso** | Control inteligente y oportuno de existencias — Cappucare (venta de productos e insumos médicos) |

---

## 📌 Contexto del negocio

Cappucare vende productos e insumos médicos. La información de sus existencias puede quedar dispersa o desactualizada, lo que produce diferencias entre lo registrado y lo disponible, omisiones en entradas o ventas y falta de stock de insumos que se agotan sin aviso.

| Necesidad del caso | Cómo la resuelve la aplicación |
|---|---|
| Conocer la disponibilidad real | Inventario sincronizado con el servidor, con ubicación en bodega, estado y foto de cada insumo |
| Reducir diferencias entre lo registrado y lo disponible | Cada ingreso, venta o merma ajusta el stock en el servidor y deja un registro inmutable |
| Historial comprensible de entradas y salidas | Historial con tipo, cantidad, motivo, responsable, fecha y saldo resultante |
| Identificar a tiempo qué hay que comprar | Alertas visuales y **notificación del sistema** cuando el stock llega al nivel mínimo |
| Facilitar el registro de ventas | Formulario de movimiento que valida que no se venda más de lo que hay |
| Identificar productos con cámara | Escáner de códigos de barras / QR y foto del insumo |
| Apoyar decisiones de compra | Indicadores económicos (dólar, euro, UF) desde una API externa |

---

## 3. Funcionalidades

- **Registro de cuenta:** desde el login, «¿No tienes cuenta? Regístrate» pide nombre, RUT (ficticio, solo se valida el formato), correo, usuario y contraseña con confirmación. Se elige el perfil (rol) de la cuenta —por defecto Administrador— y se entra directo a la app. Usuario, correo y RUT no pueden repetirse (error 409).
- **Inicio de sesión:** pantalla de login contra `usuarios-service` (contraseñas con BCrypt). El perfil de quien entra (Administrador, Bodeguero, Vendedor o Auditor) aparece en la barra superior, define qué puede hacer en la app (ver «Roles y privilegios») y se puede cerrar sesión desde el ícono ⏻. La pantalla de login indica si el servidor está encendido.
- **Recuperar contraseña:** «¿Olvidaste tu contraseña?» pide el correo, entrega un código de 6 dígitos (simulado en pantalla porque el prototipo no envía correos; vence en 10 minutos y se usa una sola vez) y permite elegir una contraseña nueva.
- **Mi perfil:** el ícono de persona de la barra superior abre la modificación de perfil: nombre, correo y cambio opcional de contraseña (pide la actual). El usuario y el rol se muestran pero no se editan.
- **Roles y privilegios diferenciados:** 4 perfiles con permisos distintos, aplicados en la interfaz.
- **Inventario:** listado en tarjetas, búsqueda por nombre/código/categoría, filtro de stock crítico, banner de alertas, sincronización manual, crear, editar y eliminar insumos.
- **Formulario de insumo:** código (escaneable), nombre, descripción, categoría, stock actual, nivel mínimo, unidad de medida, ubicación en bodega y foto (cámara o galería). El **estado** del producto (Disponible / Stock bajo / Agotado) se calcula según sus existencias.
- **Movimientos:** ingreso por recepción, salida por venta y salida por merma, con perfil responsable (Bodeguero, Vendedor, Administrador) y fecha automática.
- **Historial:** trazabilidad completa; se conserva aunque el insumo se elimine.
- **Mercado (API externa):** valor del dólar, euro y UF como referencia para estimar el costo de reposición de insumos importados.
- **Notificaciones locales** de stock crítico.
- **Modo sin conexión:** la app muestra los últimos datos guardados en el dispositivo (Room) y avisa si no puede conectar con los microservicios.
- **Diseño adaptable:** barra inferior (teléfono), drawer modal (tablet pequeña) y drawer permanente (tablet grande).
- **Animaciones:** transiciones entre pantallas, `Crossfade`, `AnimatedVisibility`, botón con rebote y progreso, alertas pulsantes.
- **Validaciones** 100 % en el ViewModel (campos vacíos, números positivos, stock suficiente) y también en el servidor.

---

## 🏗️ Arquitectura

```
                       ┌─────────────────────────────┐
  App Android          │  productos-service  :8081   │──► H2 (productosdb)
  Compose + MVVM  ───► │  CRUD de insumos            │
  Retrofit             └──────────────▲──────────────┘
  Room (caché)                        │ ajusta stock
        │              ┌──────────────┴──────────────┐
        └───────────►  │  movimientos-service :8082  │──► H2 (movimientosdb)
        │              │  ingresos / ventas / mermas │
        │              └─────────────────────────────┘
        │              ┌─────────────────────────────┐
        ├───────────►  │  usuarios-service    :8083  │──► H2 (usuariosdb)
        │              │  login / sesión (BCrypt)    │
        │              └─────────────────────────────┘
        └───────────►  API externa  https://mindicador.cl/api
```

- **Fuente de verdad:** los microservicios. Room guarda una copia local: la UI siempre lee de Room, y toda escritura va primero al servidor.
- **Consistencia:** `movimientos-service` primero ajusta el stock en `productos-service` (que rechaza el movimiento con `409` si dejaría el stock negativo) y luego guarda el movimiento; si el guardado falla, revierte el ajuste.
- **Historial inmutable:** los movimientos no se editan ni se borran (trazabilidad); solo se crean y se consultan.

### Roles y privilegios

| Rol | Insumos | Movimientos que puede registrar | Historial y Mercado |
|---|---|---|---|
| **Administrador** | Crear, editar y eliminar | Ingresos, ventas y mermas | Sí |
| **Bodeguero** | Crear y editar (no eliminar) | Ingresos y mermas | Sí |
| **Vendedor** | Solo consultar | Ventas | Sí |
| **Auditor** | Solo consultar | Ninguno (la pestaña muestra «Sin permiso») | Sí |

Los permisos están en la clase `Rol` (`model/Rol.kt`): cada rol sobrescribe las propiedades abstractas `puedeEditarInsumos`, `puedeEliminarInsumos` y `tiposPermitidos` (**polimorfismo**). Un perfil desconocido recibe el rol de menor privilegio (Auditor). Esto es control en la interfaz del prototipo; en producción el servidor también debería validar el rol en cada endpoint.

### Almacenamiento local y externo

| | Dónde | Qué guarda | Por qué |
|---|---|---|---|
| **Local** | Room (SQLite del teléfono) | Copia de insumos y movimientos | Mostrar datos al instante y sin conexión |
| **Externo** | H2 de cada microservicio | Insumos, movimientos y usuarios (fuente de verdad) | Datos compartidos entre dispositivos y reglas de negocio centralizadas |

### Programación orientada a objetos

- **Herencia:** `AppError` es una clase sellada de la que heredan `StockInsuficiente`, `Conflicto`, `SinConexion`, etc.; en el backend, las excepciones propias heredan de `RuntimeException`.
- **Polimorfismo:** cada valor de `Rol` sobrescribe sus permisos; `PasswordEncoder` (interfaz) se usa con la implementación `BCryptPasswordEncoder`.
- **Manejo de excepciones:** los errores de red se traducen a `AppError` y los microservicios los convierten en JSON con `GlobalExceptionHandler`.

### Estructura del repositorio

```
Appcappucare-master/
├── app/                         # App Android
│   └── src/main/java/cl/duoc/cappucare/
│       ├── model/  data/local/  data/remote/  repository/  viewmodel/
│       ├── navigation/  notification/  ui/{screens,components,utils,theme}/
│   └── src/test/                # Pruebas unitarias (JUnit + MockK)
├── backend/
│   ├── productos-service/       # Spring Boot · puerto 8081
│   ├── movimientos-service/     # Spring Boot · puerto 8082
│   └── usuarios-service/        # Spring Boot · puerto 8083 (login)
├── iniciar-backend.bat / .sh    # Levanta los 3 microservicios de una vez
├── detener-backend.bat / .sh    # Los apaga
├── keystore/cappucare-release.jks   # Llave de firma
├── keystore.properties              # Configuración de firma
├── release/                         # APK firmado (se genera con assembleRelease)
└── docs/                            # Trello, GitHub y checklist de la pauta
```

---

## 4. Endpoints utilizados

### 4.0 Microservicio `usuarios-service` — `http://<host>:8083`

| Método | Ruta | Descripción | Respuestas |
|---|---|---|---|
| GET | `/api/auth/estado` | Indica que el servicio está encendido | 200 |
| POST | `/api/auth/registro` | Crea una cuenta (`nombre, rut, correo, usuario, clave, perfil`; el perfil es opcional y por defecto Administrador) y deja la sesión iniciada | 201 · 400 · 409 |
| POST | `/api/auth/login` | Inicia sesión (`{"usuario":"ventas","clave":"ventas123"}`) y entrega perfil + token | 200 · 400 · 401 |
| POST | `/api/auth/recuperar` | Entrega un código de 6 dígitos para el correo indicado (simula el envío) | 200 · 400 · 404 |
| POST | `/api/auth/restablecer` | Cambia la contraseña con el código (`correo, codigo, nuevaClave`) | 204 · 400 |
| PUT | `/api/auth/perfil` | Modifica nombre y correo (y contraseña si se envía `claveActual` + `claveNueva`) del dueño del token | 200 · 400 · 401 · 409 |
| GET | `/api/auth/validar` | Valida el token (`Authorization: Bearer <token>`) | 200 · 401 |
| POST | `/api/auth/logout` | Cierra la sesión (invalida el token) | 204 |

Usuarios de prueba (ficticios): `admin / admin123` (Administrador), `bodega / bodega123` (Bodeguero), `ventas / ventas123` (Vendedor), `auditor / auditor123` (Auditor). Las contraseñas se guardan con BCrypt.

### 4.1 Microservicio `productos-service` — `http://<host>:8081`

| Método | Ruta | Descripción | Respuestas |
|---|---|---|---|
| GET | `/api/productos` | Lista los insumos (orden por nombre) | 200 |
| GET | `/api/productos/{codigo}` | Obtiene un insumo | 200 · 404 |
| POST | `/api/productos` | Crea un insumo | 201 · 400 · 409 (código repetido) |
| PUT | `/api/productos/{codigo}` | Actualiza un insumo | 200 · 400 · 404 |
| DELETE | `/api/productos/{codigo}` | Elimina un insumo | 204 · 404 |
| POST | `/api/productos/{codigo}/ajustar-stock` | Suma o resta unidades (`{"delta": -3}`) | 200 · 404 · 409 (stock insuficiente) |

Ejemplo de cuerpo (POST/PUT):

```json
{
  "codigo": "INS-009",
  "nombre": "Guantes de nitrilo talla L",
  "descripcion": "Caja de 100 guantes sin polvo",
  "categoria": "Equipos de protección",
  "stockActual": 40,
  "stockMinimo": 15,
  "unidadMedida": "Caja",
  "ubicacion": "Pasillo 1 - Estante A",
  "fotoUri": null
}
```

### 4.2 Microservicio `movimientos-service` — `http://<host>:8082`

| Método | Ruta | Descripción | Respuestas |
|---|---|---|---|
| GET | `/api/movimientos` | Historial (más recientes primero). Filtro opcional `?productoCodigo=INS-001` | 200 |
| GET | `/api/movimientos/{id}` | Obtiene un movimiento | 200 · 404 |
| POST | `/api/movimientos` | Registra un movimiento y ajusta el stock | 201 · 400 · 404 · 409 · 503 |

```json
{
  "productoCodigo": "INS-001",
  "tipo": "SALIDA_VENTA",
  "cantidad": 3,
  "motivo": "Venta factura 123",
  "perfilResponsable": "Vendedor"
}
```

`tipo`: `INGRESO`, `SALIDA_VENTA` o `SALIDA_MERMA`. Los errores se devuelven como `{"mensaje": "..."}`.

### 4.3 API externa (Retrofit) — mindicador.cl

| Método | URL | Uso |
|---|---|---|
| GET | `https://mindicador.cl/api` | Valor actual de la **UF**, el **dólar observado** y el **euro**; se muestran en la pestaña *Mercado* |

Si mindicador.cl no responde, la app usa automáticamente una **API de respaldo** (también pública y sin clave) para el dólar y el euro:

| Método | URL | Uso |
|---|---|---|
| GET | `https://open.er-api.com/v6/latest/USD` | Tipos de cambio con base en dólares; la app calcula dólar y euro en pesos chilenos |

Es una API pública y gratuita (sin clave). Se consume con Retrofit y no interfiere con los datos locales ni con los microservicios: si falla, solo la pestaña *Mercado* muestra el error.

---

## 5. Pasos para ejecutar

### Requisitos
- **JDK 17** y **Maven 3.9+** (IntelliJ IDEA los incluye) para los microservicios.
- **Android Studio** Koala (2024.1.1) o superior para la app.
- Conexión a internet (descarga de dependencias y API externa).

### Paso 1 — Levantar los microservicios (un solo clic)

Requisito: **JDK 17 o superior**. **No hace falta instalar Maven**: si no lo tienes, el script lo descarga solo la primera vez en `backend/.maven/`.

- **Windows:** doble clic en `iniciar-backend.bat` (en la raíz del proyecto).
- **macOS / Linux:** `./iniciar-backend.sh`

El script abre **una ventana por servicio** (usuarios `:8083`, productos `:8081`, movimientos `:8082`; no las cierres, se pueden minimizar), espera a que respondan y muestra `LISTO` por cada uno. Si alguno falla, el error se ve en su ventana. La primera vez tarda varios minutos porque Maven descarga las dependencias. Para apagarlos: `detener-backend.bat` / `./detener-backend.sh`.

> Una app Android no puede encender programas en un computador, por eso los microservicios se inician con este script **antes** de abrir la app. Si abres la app con el servidor apagado, la pantalla de login lo avisa y permite reintentar.

Comprobar: abrir <http://localhost:8081/api/productos> en el navegador. Las bases H2 quedan en `backend/*/data/` (persisten entre reinicios) y se pueden revisar en `http://localhost:808X/h2-console` (JDBC URL `jdbc:h2:file:./data/productosdb`, usuario `sa`, sin contraseña).

Manual (equivalente al script): `cd backend/<servicio> && mvn spring-boot:run`.

### Paso 2 — Configurar la dirección del servidor en la app

En `gradle.properties`:

```properties
# Emulador de Android Studio (por defecto)
cappucare.backendHost=10.0.2.2
# Teléfono físico: IP del PC en la misma red Wi-Fi, por ejemplo
# cappucare.backendHost=192.168.1.50
```

Con teléfono físico, permitir los puertos 8081, 8082 y 8083 en el firewall del PC.

### Paso 3 — Ejecutar la app

1. Abrir la carpeta `Appcappucare-master` en Android Studio (JDK 17) y esperar el *Sync* de Gradle.
2. Ejecutar en un emulador o teléfono con Android 11 o superior.
3. Aceptar el permiso de notificaciones.
4. Iniciar sesión (por ejemplo `admin / admin123`).

### Flujo de prueba sugerido
0. **Login y roles:** entrar con `ventas / ventas123` (solo puede vender, no ve «Nuevo insumo») y con `auditor / auditor123` (solo lectura); probar una contraseña incorrecta, «Olvidaste tu contraseña» y «Mi perfil».
1. **Inventario:** deberían aparecer los 8 insumos del catálogo; algunos en rojo (stock crítico).
2. **Nuevo insumo:** crear uno con foto, y verificarlo en <http://localhost:8081/api/productos>.
3. **Movimiento:** vender más unidades de las disponibles → la app muestra el rechazo; luego vender una cantidad válida hasta llegar al mínimo → aparece la **notificación**.
4. **Historial:** revisar el movimiento con su saldo resultante.
5. **Mercado:** ver los indicadores de la API externa.
6. Detener los microservicios y tocar *Sincronizar*: la app avisa y conserva los datos locales.

### Pruebas unitarias y cobertura

```bash
# App (JUnit + MockK + coroutines-test)
./gradlew testDebugUnitTest
./gradlew createDebugUnitTestCoverageReport
# Informe: app/build/reports/coverage/test/debug/index.html  (revisar los paquetes viewmodel, repository y model)

# Microservicios (JUnit + Mockito)
# (si no tienes Maven, usa el que descargó iniciar-backend: backend/.maven/apache-maven-3.9.9/bin/mvn)
cd backend/productos-service   && mvn test
cd backend/movimientos-service && mvn test
cd backend/usuarios-service    && mvn test
```

> Las pruebas de la **app** se ejecutan con Gradle (no necesitan Maven). Maven solo se usa para las pruebas de los microservicios.

Las pruebas de la app cubren los ViewModels (incluido el login), `AuthRepository`, el repositorio (éxito, conflictos 409, 404, errores del servidor y falta de conexión), el manejo de errores, los mapeos, `DataState` y las validaciones de ambos formularios.

---

## 6. APK firmado y llave `.jks`

| Elemento | Ubicación / valor |
|---|---|
| Llave de firma | `keystore/cappucare-release.jks` |
| Configuración | `keystore.properties` + bloque `signingConfigs` en `app/build.gradle.kts` |
| Alias | `cappucare` |
| Algoritmo | RSA 2048 bits · validez 10.000 días |
| Huella SHA-256 del certificado | `1C:68:B8:F4:E9:48:B9:C9:AD:20:ED:15:78:5B:2F:97:1F:62:D6:5D:9E:98:37:BB:7E:58:5E:2A:FA:BC:E0:23` |
| APK firmado | `release/Cappucare-v2.0-release.apk` |

> Las contraseñas están en `keystore.properties` solo porque la pauta exige entregar la llave junto a su configuración. Es una llave **académica**; en un proyecto real no se publica.

### Generar el APK firmado

```bash
./gradlew assembleRelease
# Resultado: app/build/outputs/apk/release/app-release.apk
# y se copia automáticamente a: release/Cappucare-v2.0-release.apk
```

En Android Studio también: *Build → Generate Signed App Bundle / APK → APK*, usando `keystore/cappucare-release.jks`.

### Verificar la firma

```bash
keytool -list -v -keystore keystore/cappucare-release.jks -storepass cappucare2026
apksigner verify --print-certs release/Cappucare-v2.0-release.apk
```

(`apksigner` está en `<Android SDK>/build-tools/<versión>/`.)

---

## 🧰 Tecnologías

| App Android | Backend |
|---|---|
| Kotlin 1.9.24 · Jetpack Compose (BOM 2024.06) · Material 3 | Java 17 · Spring Boot 3.3.5 |
| MVVM · StateFlow · Navigation Compose 2.7.7 | Spring Web · Spring Data JPA · Bean Validation |
| Retrofit 2.11 · OkHttp 4.12 · Gson | H2 (archivo) · MySQL opcional |
| Room 2.6.1 (caché) · Coil · CameraX · ML Kit | JUnit 5 · Mockito |
| JUnit 4 · MockK 1.13 · coroutines-test | |

### Evidencia de firma y tests
![APK firmado](docs/capturas/apk-release.png)
![Certificado JKS](docs/capturas/certificado-jks.png)
![Tests Productos](docs/capturas/test-productos.png)
![Tests Movimientos](docs/capturas/test-movimientos.png)
![Tests Usuarios](docs/capturas/test-usuarios.png)

## 👥 Trabajo en equipo

El plan de tareas y el flujo de trabajo en GitHub y Trello están en [`docs/TRELLO_Y_GITHUB.md`](docs/TRELLO_Y_GITHUB.md). Cada integrante hace commits con su propia identidad de Git (ver `git shortlog -sn`). La correspondencia con las pautas de evaluación (encargo y defensa) está en [`docs/CHECKLIST_PAUTA.md`](docs/CHECKLIST_PAUTA.md).

---

<p align="center"><b>Cappucare</b> · Benjamín Rojas · Diego Sanzana<br/>DESARROLLO DE APLICACIONES MÓVILES_004D · DSY1105</p>

