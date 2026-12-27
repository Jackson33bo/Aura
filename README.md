# Aura

Aura es una IA que dibuja píxel a píxel en un lienzo de 128 × 128. Un modelo de texto de OpenAI decide la coordenada X/Y y el color RGB de cada píxel; un motor de píxeles propio aplica esas operaciones. No se usan generadores de imágenes ni modelos visuales.

Requisitos: Android 13 (API 33), ARM64, minSdk 30. APK instalable (debug).

## Arquitectura

| Capa | Paquete | Responsabilidad |
| --- | --- | --- |
| Cerebro | `ai.aura.app.brain` | Arma la petición con memoria, valida la respuesta, pinta y registra lo aprendido. |
| Proveedores | `ai.aura.app.ai` | Interfaz `TextModelProvider` con dos implementaciones de solo texto: OpenAI (Chat Completions) y Google AI Studio (Gemini `generateContent`). |
| Motor de píxeles | `ai.aura.app.pixel` | Búfer ARGB 128×128, operaciones de píxel individual, deshacer. Kotlin puro. |
| Memoria | `ai.aura.app.memory` | Dibujos (PNG), correcciones del usuario y experiencias (aciertos y errores). |
| OpenCode | `ai.aura.app.opencode` | Comprueba e instala `opencode` en Termux una sola vez y recibe el resultado. |
| Interfaz | `ai.aura.app` (`MainActivity`), `ai.aura.app.ui` | Chat, lienzo ampliable (pellizco y arrastre), historial y ajustes. |

## Funcionalidades

- **Proveedores**: elige OpenAI o Google AI Studio en Ajustes. Cada uno guarda su propia API Key y modelo (por defecto `gpt-4.1-mini` y `gemini-2.5-flash`). "Cargar modelos disponibles" lista los modelos que admite tu clave.
- **Google AI Studio**: la clave viaja en la cabecera `x-goog-api-key`, no en la URL. La respuesta se pide como JSON (`responseMimeType: application/json`).
- **Dibujo**: envía una petición, Aura pinta el resultado. "Continuar" añade detalles; "Corregir" aplica una corrección sobre el último dibujo; "Deshacer" revierte el último cambio.
- **Memoria**: guarda hasta 40 dibujos, 100 correcciones y 200 experiencias en almacenamiento privado. Las últimas se envían a la IA en cada petición.
- **Historial**: restaura cualquier dibujo guardado en el lienzo.
- **OpenCode**: en la configuración inicial, Aura pide a Termux que compruebe `command -v opencode` y solo instale `opencode` si falta. Termux conserva ese almacenamiento entre reinicios.

## Límites conocidos

- Cada respuesta pinta como máximo 1500 píxeles (el motor acepta hasta 8192). Un dibujo completo de 128×128 requiere varias rondas con "Continuar".
- La IA no ve el lienzo actual, solo su memoria textual. "Corregir" y "Continuar" trabajan a partir del prompt y de las correcciones, no de los píxeles existentes.
- OpenCode necesita Termux instalado, abierto una vez y con `allow-external-apps=true` en `~/.termux/termux.properties`. El paquete `opencode` debe existir en los repositorios de Termux.

## Seguridad

La API Key se guarda en las preferencias privadas de la app y solo se envía a `api.openai.com`. No incluyas claves personales en el APK distribuido.

## Compilar

JDK 17, Android SDK 35, Gradle 8.9:

```
gradle testDebugUnitTest assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

## CI

`.github/workflows/android.yml` ejecuta las pruebas unitarias, compila el APK y publica el artefacto `Aura-Android13-ARM64-APK` (retención 30 días). Se dispara en `main`, en ramas `work/**` y manualmente.
