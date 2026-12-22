# INDAGA

App Android (Kotlin + Jetpack Compose) con herramientas de investigación
tecnológica para compañeros de la Guardia Civil. Se distribuye como APK
firmado en las [Releases](https://github.com/JSimal/indaga/releases) de este
repositorio y se actualiza sola desde la propia app.

> **El repositorio es público.** No subir nunca la clave de firma, sus
> contraseñas ni datos de casos (tampoco en `directorio.json`).

## Qué hace

- **«¿Qué tienes?» (portada):** pegas un dato y la app reconoce qué es
  (teléfono, IBAN, NIF/NIE/CIF, tarjeta, email, enlace, dominio, IP, wallet
  BTC/ETH/TRON/TON, hash, VIN, @usuario) y abre la herramienta adecuada con
  el dato puesto. Solo afirma lo que se deduce del propio dato
  (`core/util/IdentifierDetector.kt`).
- **¿A quién requerir?:** directorio de canales, plazos de conservación y
  requisitos de plataformas, exchanges, operadoras y bancos, con petición
  de conservación lista para enviar. Ver «Directorio» abajo.
- **Captura de evidencias:** fotos o archivos con su SHA-256 y hora de
  incorporación, y un acta en PDF + paquete ZIP con los originales y el
  manifiesto de hashes.
- **Chuletas por delito**: qué hacer ya, qué preguntar, qué conservar y qué
  comprobar, con casillas para ir marcando y accesos a las herramientas. Van
  en `assets/chuletas.json` y se actualizan desde GitHub como el directorio
  (sin publicar versión). Solo pautas genéricas: el repo es público. Una
  chuleta lleva `"estado": "borrador"` hasta que la revisa alguien con
  experiencia; entonces `"revisada"` y la fecha en `revisada`. El test
  `ChuletasTest` valida el formato y que cada acción lleve a una pantalla
  que existe.
- **Datos de una captura**: OCR en el propio móvil (ML Kit vía Play
  Services: el modelo se descarga una vez al instalar; la imagen no sale del
  móvil) que saca IBAN, wallets, teléfonos, correos y
  enlaces de una captura o foto, con las mismas comprobaciones y accesos que
  «¿Qué tienes?». También desde «Compartir → INDAGA» con una sola imagen.
- **Generador de nombres para operaciones**: palabra por temática traducida
  a un idioma poco habitual (MyMemory, sin clave), solo en letras latinas.
- **Ficha del dato**: desde «¿Qué tienes?» (o tocando una consulta del
  «Caso activo»), consulta de golpe lo que tiene sentido para ese dato
  (registro y alojamiento de un dominio, proveedor de una IP y lo que sabe
  Shodan, servidores de correo, filtraciones, saldo de una wallet), lo guarda
  en el caso y ofrece «Ficha de…» para seguir con los datos nuevos. Solo
  fuentes de terceros: el objetivo no recibe ninguna visita.
- **Teléfonos españoles**: tipo de línea por el plan de numeración, sin
  conexión (móvil, fijo, número personal 70x, gratuitos, 901/902,
  tarificación adicional 803/806/807/905 con aviso, corporativos y M2M).
- **Búsqueda inversa de imágenes** con una foto del móvil o una URL: se
  envía una copia sin EXIF (ni GPS, ni modelo, ni fecha) a Yandex o al menú
  Compartir (Google Lens).
- **Filtraciones (Have I Been Pwned)**: en Verificar email, un botón abre su
  web con el correo ya puesto (la API de correos es de pago); las
  filtraciones conocidas del dominio se ven dentro de la app (catálogo
  público, sin clave), también en Info Dominios.
- **Hora y zona horaria** (Unix/UTC/Península/Canarias, avisa de las horas
  que no existen o se repiten con el cambio de hora) y **Consulta de wallet**
  (BTC, Ethereum, TRON y TON con saldo USDT, vía exploradores públicos sin
  clave).
- ~35 herramientas más por categorías: Info Dominios (WHOIS, DNS, hosting,
  puertos, SSL, subdominios, listas negras…), consulta por lotes, historial
  cifrado del caso con exportación PDF/JSON/CSV, vigilancia de webs y
  dominios (WorkManager), validadores, BIN, divisas/cripto a fecha,
  metadatos EXIF/PDF/audio/vídeo, ELA, hashes, WiFi/Bluetooth/NFC/red local,
  etc. Las pequeñas de consulta (códigos HTTP, código Q, Morse, bandas,
  alcance WiFi) van juntas en «Referencias». El catálogo completo está en
  `ui/Navigation.kt` (`TOOLS`).

Decisiones que se mantienen: sin APIs con clave ni cuentas; permisos
sensibles (ubicación, Bluetooth, notificaciones) solo al entrar en la
herramienta que los necesita y con explicación previa; nada de SSH (exigiría
una librería criptográfica con más superficie de ataque que el resto de la
app).

## Diseño (tema «Radar», desde la 0.4.0)

`ui/theme/Theme.kt`. Azul marino, un único cian de «señal» para lo activo y
verde/ámbar/rojo solo para estados. Barlow para el texto e IBM Plex Mono solo
para datos que se copian o comparan (fuentes en `res/font`, licencia OFL en
`licencias/`). Sin colores por categoría ni emojis decorativos.
`CyberColors.Neon*` se conserva como alias de los papeles del tema para no
tocar todas las pantallas.

## Compilar

Requisitos: SDK de Android (`local.properties` con `sdk.dir`) y **JDK 17**.
El proyecto usa Gradle 8.0 + AGP 8.1.4 + Kotlin 1.9, que no arrancan con el
JDK 25 que trae Android Studio (en Android Studio: *Settings › Build Tools ›
Gradle › Gradle JDK* = 17).

```bash
JAVA_HOME=<ruta al JDK 17> ./gradlew :app:assembleRelease
```

### Tests y capturas sin emulador

```bash
JAVA_HOME=<ruta al JDK 17> ./gradlew :app:testDebugUnitTest
```

Incluye los tests del detector de «¿Qué tienes?» y genera capturas de las
pantallas principales en claro y oscuro con Robolectric en
`app/build/capturas/`, para revisar el diseño sin emulador. Las dependencias
de test no van en el APK.

## Firma y publicación

- La clave vive en `keystore/indaga-release.jks` con sus credenciales en
  `keystore/keystore.properties` (carpeta ignorada por git). Copia de
  seguridad del `.jks` en el repo **privado** `JSimal/indaga-firma`; las
  contraseñas se guardan aparte, fuera del ordenador.
- **Si se pierde la clave o sus contraseñas, ninguna instalación podrá
  actualizarse** y todos tendrían que desinstalar e instalar de nuevo
  (pasó en la v0.3.15). Sin `keystore.properties`, el release sale sin firmar.
- Publicar: subir `versionCode`/`versionName` en `app/build.gradle.kts`,
  compilar el release, comprobar la huella
  (`apksigner verify --print-certs`, SHA-256 `CC:03:B3:CA…E1:75`), etiqueta
  `vX.Y.Z` y Release en GitHub con el asset `indaga-vX.Y.Z.apk`. El
  `UpdateChecker` de la app mira `releases/latest` y descarga el primer `.apk`.
- `app-status.json` (raíz) es un interruptor remoto de emergencia que la app
  consulta al arrancar; si falla la consulta, la app sigue funcionando.

## Directorio «¿A quién requerir?»

Un único fichero, `app/src/main/assets/directorio.json`. Va dentro del APK
(funciona sin red) y la app descarga además la versión de `main`: corregir
una ficha llega a todos sin publicar versión, **siempre que se adelante la
fecha `"actualizado"`**. Cada ficha lleva `verificado` (fecha en que se
comprobó contra la guía oficial) o vacío = «sin comprobar». No rellenar
plazos ni canales sin fuente.

## Tamaño

Release minificado con R8 y `shrinkResources`, recursos solo en español
(`resConfigs("es")`): ~2,5 MB, de los que ~0,8 MB son las fuentes.
