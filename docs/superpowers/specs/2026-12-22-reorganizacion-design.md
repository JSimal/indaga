# Reorganización de INDAGA: por tareas y por dato

Fecha: 2026-12-22. Aprobado por el usuario («Sí, adelante») sobre la propuesta del chat.

## Para qué

INDAGA ha crecido hasta 47 herramientas en 9 categorías técnicas (Red, Web,
Seguridad, Archivos…). Un compañero que abre la app con un dato en la mano
(un teléfono, un IBAN, una wallet, un correo) tiene que saber qué
herramienta usar y luego repetir el dato en cada una. Objetivo: que sea
intuitiva para quien no sabe OSINT y más potente para quien sí, sin perder
nada de lo que ya hace.

## Objetivos

1. **Portada en tres bloques**: «¿Qué tienes?» (como ahora), «Caso activo»
   (lo último guardado y acceso al caso) y el catálogo **por tareas** en vez
   de por tipo técnico.
2. **Ficha del dato**: al reconocer un dato, una pantalla que lanza sola lo
   que tiene sentido para ese tipo, guarda el resultado en el caso sin
   pedirlo y ofrece botones para seguir tirando del hilo (dominio → IP →
   proveedor; correo → dominio → filtraciones…).
3. **APIs más robustas**: Overpass con servidor alternativo y aviso claro;
   geolocalización de IP cifrada (https); mismo tiempo de espera y mensajes
   de error en castellano en todas.
4. **Novedades**: análisis de teléfono sin conexión (tipo de línea, móvil,
   fijo, tarificación especial, numeración de servicios). Nombre del banco
   por IBAN cuando el usuario entregue la lista del Banco de España.

## No objetivos

- No se quita ninguna herramienta: las sueltas siguen accesibles.
- Nada de búsqueda de cuentas por correo tipo Holehe (consulta a las propias
  plataformas: problema de OPSEC). Se aparca.
- Sin claves de pago ni servicios con registro.

## Anti-objetivos

- Que la ficha lance consultas que tocan la infraestructura del objetivo
  (puertos, web, certificados) sin que el usuario lo pida: eso sigue en
  Info Dominios, con su aviso OPSEC. La ficha solo usa fuentes de terceros
  (RDAP, DNS de Google, InternetDB, exploradores, HIBP) y cálculo local.
- Inventar datos: igual que «¿Qué tienes?», solo se afirma lo que dice el
  propio dato o una fuente citada.

## Restricciones

- App Android Compose, sin servidor; repositorio público (nada interno).
- Todo lo de red por `NetClient` (proxy).
- Publicación por fases, cada una con tests, capturas y APK firmado, y solo
  tras el «Sí, publícala» del usuario.

## Enfoques considerados

1. **Fichas por tipo de dato + portada por tareas** (elegido): el dato es la
   puerta de entrada; las herramientas sueltas quedan para el detalle.
2. Solo reordenar categorías: barato, pero no resuelve repetir el dato ni
   encadenar resultados.
3. Asistente paso a paso por delito: ya lo cubren las chuletas; duplicaría.

## Grupos de la portada (decisión del constructor)

- **Atender una denuncia**: chuletas, ¿a quién requerir?, captura de
  evidencias, datos de una captura, hora y zona horaria, divisas y cripto.
- **Dinero**: validadores (IBAN, tarjeta, NIF), consulta de wallet, cajeros.
- **Personas y cuentas**: teléfono, correo, username, búsqueda inversa.
- **Web, dominios e IP**: info dominios, lotes, expansor, vigilancia, ping y
  puertos, traceroute, CIDR, CVE.
- **Archivos e imágenes**: EXIF, PDF, audio/vídeo, ELA, tipo real, hashes.
- **El caso**: historial, correlación, generador de nombres para operaciones.
- **Utilidades**: encoder, contraseñas, QR, geografía, referencias, VIN,
  extractor, comparador, qué expone tu conexión, ajustes.
- **Laboratorio (sensores del móvil)**: red local, WiFi, Bluetooth, NFC, APK.

## Lo que queda al constructor

Diseño visual concreto de la ficha, qué consultas lanza cada tipo dentro de
las fuentes permitidas, y el orden de las fases 2 y 3.
