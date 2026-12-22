# Reorganización fase 1 (portada por tareas + ficha del dato) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Portada con catálogo por tareas y bloque «Caso activo», y una «Ficha del dato» que consulta, guarda en el caso y permite encadenar.

**Architecture:** El catálogo sigue en `ui/Navigation.kt` (`ToolEntry.category` + `CATEGORIAS`), con grupos nuevos. La ficha separa lógica (`core/ficha/FichaDato.kt`, con las fuentes de red detrás de una interfaz para probarla sin red) de pantalla (`features/ficha/FichaDatoScreen.kt`). Reutiliza `IdentifierDetector`, los clientes de `core/net` y `CaseRepository`.

**Tech Stack:** Kotlin 1.9.24, Compose Material3, JUnit4 + Robolectric (capturas), kotlinx.coroutines.

**Spec:** `docs/superpowers/specs/2026-12-22-reorganizacion-design.md`

## Global Constraints

- Compilar y probar con JDK 17: `JAVA_HOME="C:/Users/Simal/.jdks/jdk-17.0.21+9" ./gradlew :app:testDebugUnitTest`.
- Toda la red por `NetClient` (proxy). La ficha solo usa fuentes de terceros y cálculo local: nada de puertos, web, certificados ni banners del objetivo.
- No se quita ninguna herramienta. Textos en castellano. Nada de datos de casos en el repo (es público).
- Sin commit ni publicación sin el «Sí, publícala» del usuario (sustituye a los pasos de commit de la plantilla).

## Review Focus

- Dato que encaja en varios tipos (hash de 64 = TxID o SHA-256): la ficha muestra cada tipo, no solo el primero.
- Sin conexión o fuente caída: ese bloque dice el error en castellano; los demás bloques y el guardado en el caso siguen.
- Girar la pantalla o volver a la ficha: no repite consultas ni guarda dos veces la misma entrada.
- Correo gratuito (gmail…): no aparece el bloque de filtraciones del dominio.
- Encadenar fichas (dominio → IP → dominio): «atrás» vuelve a la ficha anterior.

---

### Task 1: Catálogo por tareas

**Files:**
- Modify: `app/src/main/java/com/apkinves/toolbox/ui/Navigation.kt` (constantes `CAT_*`, `CATEGORIAS`, `TOOLS`)
- Test: `app/src/test/java/com/apkinves/toolbox/CatalogoTest.kt`

**Interfaces:**
- Produces: `CATEGORIAS: List<Pair<String, String>>` (nombre, subtítulo) en este orden: «Atender una denuncia», «Dinero», «Personas y cuentas», «Web, dominios e IP», «Archivos e imágenes», «El caso», «Utilidades», «Laboratorio (sensores del móvil)». Reparto según la spec.

- [ ] **Step 1: Write the failing test** `CatalogoTest`:
  - `todaHerramientaTieneGrupo`: toda `TOOLS[i].category` está en `CATEGORIAS.map { it.first }`.
  - `ningunGrupoVacio`: cada grupo tiene ≥ 1 herramienta.
  - `ordenDeGrupos`: `CATEGORIAS.map { it.first }` == la lista de arriba.
  - `repartoClave`: `currency`, `chuletas`, `evidence`, `ocr` → «Atender una denuncia»; `wallet`, `validators` → «Dinero»; `local_net`, `nfc` → «Laboratorio (sensores del móvil)»; `history`, `name_generator` → «El caso».
- [ ] **Step 2:** Ejecutar `--tests "*CatalogoTest"` → FAIL.
- [ ] **Step 3:** Cambiar grupos en `Navigation.kt`.
- [ ] **Step 4:** `--tests "*CatalogoTest" --tests "*Capturas*"` → PASS.

### Task 2: «Caso activo» en la portada

**Files:**
- Create: `app/src/main/java/com/apkinves/toolbox/ui/CasoActivo.kt`
- Modify: `app/src/main/java/com/apkinves/toolbox/ui/HomeScreen.kt`
- Test: `CapturasCategoriasTest.kt` (nueva captura `portada_caso_activo`)

**Interfaces:**
- Consumes: `CaseRepository.entries: StateFlow<List<CaseEntry>>`.
- Produces: `@Composable fun CasoActivo(entradas: List<CaseEntry>, onAbrirCaso: () -> Unit, onAbrirEntrada: (CaseEntry) -> Unit)`. Sin entradas no dibuja nada. Con entradas: «Caso activo · N consultas», las 3 últimas (herramienta, dato, hora) y botón «Ver el caso» (→ `Routes.HISTORY`). Va tras «¿Qué tienes?» cuando la búsqueda está vacía.

- [ ] **Step 1:** Captura con 3 entradas falsas → revisar a ojo.
- [ ] **Step 2:** Suite → PASS.

### Task 3: Lógica de la ficha

**Files:**
- Create: `app/src/main/java/com/apkinves/toolbox/core/ficha/FichaDato.kt`
- Test: `app/src/test/java/com/apkinves/toolbox/FichaDatoTest.kt`

**Interfaces:**
- Produces:
  - `data class Bloque(val titulo: String, val filas: List<Pair<String, String>>, val pivotes: List<String> = emptyList(), val error: String? = null)`
  - `interface Fuentes { suspend fun mx(correo: String): EmailVerifier.EmailCheckResult; suspend fun filtraciones(dominio: String): Result<List<FiltracionesClient.Filtracion>>; suspend fun rdap(dominio: String): Result<RdapSummary>; suspend fun ip(ip: String): Result<IpInfo>; suspend fun internetDb(ip: String): InternetDbClient.InternetDbInfo?; suspend fun dns(dominio: String): List<String>; suspend fun wallet(direccion: String): Result<WalletClient.Resumen> }` + `object FuentesReales : Fuentes` sobre los clientes existentes.
  - `suspend fun FichaDato.consultar(det: IdentifierDetector.Deteccion, f: Fuentes = FuentesReales): List<Bloque>`. Primer bloque siempre «Qué es» con `det.datos`. Según `det.tipo`: Email → MX + filtraciones del dominio (si `dominioConSentido`) + pivote dominio. Dominio/URL → RDAP (registrador, alta, caducidad, NS) + IPs del DNS como pivotes + filtraciones. IP → ip-api (país, ciudad, ISP, hosting/proxy/móvil) + InternetDB (puertos conocidos, nombres → pivotes). Wallet → `WalletClient.consultar`. Teléfono, IBAN, tarjeta, NIF, VIN, hash, usuario → solo «Qué es». Fallo de una fuente → ese bloque con `error = MensajesError.de(e)`, sin cortar los demás.
  - `fun FichaDato.textoParaCaso(det, bloques): String` (resumen legible para `CaseRepository.add`).
- [ ] **Step 1: Failing tests** con `Fuentes` falsa: `correoConFiltraciones`, `correoGratuitoSinFiltraciones` (gmail → ningún bloque cuyo título empiece por «Filtraciones»), `ipConPivotesDeInternetDb` (hostnames → pivotes), `dominioConIpsComoPivotes`, `fuenteCaidaNoCortaLasDemas` (rdap falla → bloque con error y el de filtraciones presente), `ibanSoloLocal` (Fuentes que lanza si se la llama).
- [ ] **Step 2:** → FAIL. **Step 3:** Implementar. **Step 4:** → PASS.

### Task 4: Pantalla de la ficha y accesos

**Files:**
- Create: `app/src/main/java/com/apkinves/toolbox/features/ficha/FichaDatoScreen.kt`
- Modify: `ui/Navigation.kt` (`Routes.FICHA = "ficha"`, `composable("ficha/{valor}")` con el valor codificado), `ui/HomeScreen.kt` (`TarjetaDeteccion`: primer botón «Abrir ficha»)
- Test: `CapturasPantallasTest.kt` (`p_ficha`, con `FichaContenido` sin red)

**Interfaces:**
- Consumes: `FichaDato.consultar`, `textoParaCaso`, `CaseRepository.add(tool, target, summary, fullResult)`.
- Produces: `@Composable fun FichaDatoScreen(valor: String, onAbrirFicha: (String) -> Unit, onAbrirRuta: (String) -> Unit)` y `@Composable internal fun FichaContenido(det, bloques: List<Bloque>?, guardado: Boolean, ...)` para capturas. Consulta una vez por valor (`rememberSaveable`), guarda en el caso al terminar (tool «Ficha del dato», una vez), muestra «Guardado en el caso». Cada pivote es un botón que abre otra ficha; debajo, las acciones de `det.acciones` («Más a fondo»). Si hay varias detecciones, una sección por tipo.
- [ ] **Step 1:** Captura `p_ficha` (IP con bloques falsos) → revisar a ojo.
- [ ] **Step 2:** Suite completa + `assembleRelease` + firma CC:03…e175.
