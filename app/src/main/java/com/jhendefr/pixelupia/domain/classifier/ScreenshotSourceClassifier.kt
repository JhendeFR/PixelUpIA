package com.jhendefr.pixelupia.domain.classifier

import com.jhendefr.pixelupia.domain.model.Photo
import java.util.Locale

/**
 * Extractor en cadena para identificar la aplicacion de origen de una captura de pantalla:
 * 1) Expresiones regulares sobre el nombre de archivo + normalizacion de paquetes/actividades a nombres legibles.
 * 2) Normalizacion de metadatos EXIF (TAG_SOFTWARE / TAG_IMAGE_DESCRIPTION) cuando el nombre es generico.
 * 3) Fallback a "Otras capturas".
 */
object ScreenshotSourceClassifier {

    const val FALLBACK_OTHER_SCREENSHOTS = "Otras capturas"

    // 1. Xiaomi / MIUI / HyperOS / Oppo / Realme con paquete o nombre tras timestamp largo:
    //    Screenshot_2026-04-10-14-30-22-123_com.whatsapp.jpg
    //    Screenshot_2026-04-10-14-30-22_com.instagram.android-edit.png
    private val patternLongTimestamp = Regex(
        """^Screenshot[_-]\d{4}[-_]\d{2}[-_]\d{2}[-_]\d{2}[-_]\d{2}[-_]\d{2}(?:[-_]\d{1,4})?[_-](.+)\.[a-zA-Z0-9]+$""",
        RegexOption.IGNORE_CASE
    )

    // 2. Samsung OneUI / AOSP / Pixel con fecha compacta YYYYMMDD_HHMMSS_AppName.ext:
    //    Screenshot_20260410_143022_WhatsApp.jpg
    //    Screenshot_20260410-143022_com.android.chrome.png
    private val patternCompactTimestamp = Regex(
        """^Screenshot[_-]\d{8}[_-]\d{6}(?:[_-]\d{1,4})?[_-](.+)\.[a-zA-Z0-9]+$""",
        RegexOption.IGNORE_CASE
    )

    // 3. Captura en espanol o variantes OEM: Captura_20260410_143022_AppName.png
    private val patternLocalizedCapture = Regex(
        """^(?:Captura|ScreenShot|Screen)[_-][\d\-_]+[_-](.+)\.[a-zA-Z0-9]+$""",
        RegexOption.IGNORE_CASE
    )

    // 4. Paquete Java embebido en cualquier parte del nombre (ej. com.whatsapp.HomeActivity)
    private val patternEmbeddedPackage = Regex(
        """\b((?:com|org|net|io|app|tv|me|co|edu|gov)\.[a-zA-Z0-9_]+(?:\.[a-zA-Z0-9_]+)+)\b""",
        RegexOption.IGNORE_CASE
    )

    private val ignoredGenericTokens = setOf(
        "screenshot", "screenshots", "captura", "capturas", "screen", "image", "img",
        "photo", "pic", "picture", "edit", "edited", "copy", "copia", "original",
        "android", "system", "unknown", "desconocido", "png", "jpg", "jpeg", "webp",
        "tmp", "temp", "export", "saved", "pixelup", "pixelupia"
    )

    private val ignoredExifSoftwarePrefixes = listOf(
        "android", "one ui", "miui", "hyperos", "coloros", "oxygenos", "funtouch",
        "emui", "harmonyos", "pixel", "samsung", "xiaomi", "redmi", "poco", "motorola",
        "google", "screenshot", "captura", "photoshop", "gimp", "lightroom", "snapseed",
        "canva", "pixelup"
    )

    private val knownPackages: Map<String, String> = mapOf(
        "com.whatsapp" to "WhatsApp",
        "com.whatsapp.w4b" to "WhatsApp Business",
        "com.instagram.android" to "Instagram",
        "com.instagram.barcelona" to "Threads",
        "com.facebook.katana" to "Facebook",
        "com.facebook.lite" to "Facebook Lite",
        "com.facebook.orca" to "Messenger",
        "com.facebook.mlite" to "Messenger Lite",
        "org.telegram.messenger" to "Telegram",
        "org.telegram.messenger.web" to "Telegram",
        "org.thunderdog.challegram" to "Telegram X",
        "com.twitter.android" to "X (Twitter)",
        "com.zhiliaoapp.musically" to "TikTok",
        "com.ss.android.ugc.trill" to "TikTok",
        "com.ss.android.ugc.aweme" to "TikTok",
        "com.google.android.youtube" to "YouTube",
        "com.google.android.apps.youtube.music" to "YouTube Music",
        "com.android.chrome" to "Chrome",
        "org.mozilla.firefox" to "Firefox",
        "com.opera.browser" to "Opera",
        "com.brave.browser" to "Brave",
        "com.microsoft.emmx" to "Edge",
        "com.sec.android.app.sbrowser" to "Samsung Internet",
        "com.spotify.music" to "Spotify",
        "com.netflix.mediaclient" to "Netflix",
        "com.disney.disneyplus" to "Disney+",
        "com.hbo.hbonow" to "Max",
        "com.wbd.stream" to "Max",
        "com.amazon.avod.thirdpartyclient" to "Prime Video",
        "com.reddit.frontpage" to "Reddit",
        "com.discord" to "Discord",
        "com.snapchat.android" to "Snapchat",
        "com.pinterest" to "Pinterest",
        "com.linkedin.android" to "LinkedIn",
        "tv.twitch.android.app" to "Twitch",
        "com.twitch.android.app" to "Twitch",
        "com.google.android.gm" to "Gmail",
        "com.microsoft.office.outlook" to "Outlook",
        "com.google.android.apps.maps" to "Google Maps",
        "com.waze" to "Waze",
        "com.google.android.apps.photos" to "Google Fotos",
        "com.google.android.apps.docs" to "Google Drive",
        "com.google.android.keep" to "Google Keep",
        "com.google.android.calendar" to "Calendario",
        "com.google.android.apps.messaging" to "Mensajes",
        "com.google.android.googlequicksearchbox" to "Google",
        "com.openai.chatgpt" to "ChatGPT",
        "com.google.android.apps.bard" to "Gemini",
        "com.anthropic.claude" to "Claude",
        "com.amazon.mShop.android.shopping" to "Amazon",
        "com.mercadolibre" to "Mercado Libre",
        "com.einnovation.temu" to "Temu",
        "com.alibaba.aliexpresshd" to "AliExpress",
        "com.ubercab" to "Uber",
        "com.ubercab.eats" to "Uber Eats",
        "com.paypal.android.p2pmobile" to "PayPal",
        "com.duolingo" to "Duolingo",
        "notion.id" to "Notion",
        "com.github.android" to "GitHub",
        "com.sec.android.app.launcher" to "Pantalla de inicio",
        "com.miui.home" to "Pantalla de inicio",
        "com.google.android.apps.nexuslauncher" to "Pantalla de inicio",
        "com.oppo.launcher" to "Pantalla de inicio",
        "com.android.launcher3" to "Pantalla de inicio",
        "com.android.systemui" to "Sistema",
        "com.android.settings" to "Ajustes",
        "com.android.vending" to "Play Store",
        "com.sec.android.gallery3d" to "Galería",
        "com.miui.gallery" to "Galería"
    )

    private val knownDisplayAliases: Map<String, String> = mapOf(
        "whatsapp" to "WhatsApp",
        "whatsapp business" to "WhatsApp Business",
        "instagram" to "Instagram",
        "facebook" to "Facebook",
        "messenger" to "Messenger",
        "telegram" to "Telegram",
        "youtube" to "YouTube",
        "yt music" to "YouTube Music",
        "chrome" to "Chrome",
        "google chrome" to "Chrome",
        "firefox" to "Firefox",
        "samsung internet" to "Samsung Internet",
        "tiktok" to "TikTok",
        "twitter" to "X (Twitter)",
        "x" to "X (Twitter)",
        "spotify" to "Spotify",
        "netflix" to "Netflix",
        "reddit" to "Reddit",
        "discord" to "Discord",
        "snapchat" to "Snapchat",
        "pinterest" to "Pinterest",
        "linkedin" to "LinkedIn",
        "twitch" to "Twitch",
        "gmail" to "Gmail",
        "maps" to "Google Maps",
        "google maps" to "Google Maps",
        "chatgpt" to "ChatGPT",
        "gemini" to "Gemini",
        "mercado libre" to "Mercado Libre",
        "mercadolibre" to "Mercado Libre",
        "one ui home" to "Pantalla de inicio",
        "system ui" to "Sistema",
        "settings" to "Ajustes",
        "ajustes" to "Ajustes",
        "play store" to "Play Store",
        "google play store" to "Play Store"
    )

    /**
     * Determina si una foto pertenece al album virtual de "Capturas de pantalla".
     */
    fun isScreenshot(photo: Photo): Boolean {
        val folder = photo.folderName.trim().lowercase(Locale.ROOT)
        if (folder == "screenshots" ||
            folder == "screenshot" ||
            folder.contains("screenshot") ||
            folder.contains("captura")
        ) {
            return true
        }
        val name = photo.name.trim().lowercase(Locale.ROOT)
        return name.startsWith("screenshot") ||
            name.startsWith("captura_") ||
            name.startsWith("captura-") ||
            name.startsWith("captura de pantalla")
    }

    /**
     * Paso (1) de la cadena: extraccion por expresiones regulares sobre el nombre de archivo
     * y normalizacion de paquetes/actividades a nombres legibles.
     */
    fun extractSourceApp(fileName: String?): String? {
        if (fileName.isNullOrBlank()) return null
        val cleanName = fileName.trim()

        // 1a. Buscar paquete Java explicito en el nombre (ej. com.whatsapp, com.instagram.android.MainActivity)
        patternEmbeddedPackage.find(cleanName)?.let { match ->
            normalizeRawToken(match.groupValues[1])?.let { return it }
        }

        // 1b. Patrones de captura con timestamp largo o compacto
        patternLongTimestamp.find(cleanName)?.let { match ->
            normalizeRawToken(match.groupValues[1])?.let { return it }
        }
        patternCompactTimestamp.find(cleanName)?.let { match ->
            normalizeRawToken(match.groupValues[1])?.let { return it }
        }
        patternLocalizedCapture.find(cleanName)?.let { match ->
            normalizeRawToken(match.groupValues[1])?.let { return it }
        }

        // 1c. Respaldo por segmentos separados por _ o - cuando empieza con Screenshot/Captura
        if (cleanName.startsWith("Screenshot", ignoreCase = true) ||
            cleanName.startsWith("Captura", ignoreCase = true)
        ) {
            val base = stripCopyAndEditSuffixes(cleanName.substringBeforeLast('.'))
            val parts = base.split("_", "-").filter { it.isNotBlank() }
            if (parts.size >= 3) {
                val candidate = parts.last().trim()
                normalizeRawToken(candidate)?.let { return it }
            }
        }

        return null
    }

    /**
     * Paso (2) de la cadena: normaliza los metadatos EXIF TAG_SOFTWARE y TAG_IMAGE_DESCRIPTION.
     */
    fun extractFromExifMetadata(software: String?, imageDescription: String?): String? {
        val candidates = listOfNotNull(
            imageDescription?.trim()?.takeIf { it.isNotBlank() },
            software?.trim()?.takeIf { it.isNotBlank() }
        )
        for (raw in candidates) {
            // Buscar paquete explicito primero
            patternEmbeddedPackage.find(raw)?.let { match ->
                normalizeRawToken(match.groupValues[1])?.let { return it }
            }
            val lower = raw.lowercase(Locale.ROOT)
            // Descartar valores genericos del sistema operativo o editores
            val isGenericOsTag = ignoredExifSoftwarePrefixes.any { prefix ->
                lower == prefix || lower.startsWith("$prefix ") || lower.startsWith("$prefix/") || lower.startsWith("${prefix}_")
            }
            if (isGenericOsTag) continue

            // Buscar alias conocido dentro del texto
            knownDisplayAliases.entries.firstOrNull { (key, _) ->
                lower == key || lower.contains(key)
            }?.let { return it.value }

            // Si es un nombre corto y limpio de app (1 a 3 palabras, sin demasiados simbolos)
            val cleaned = raw.replace(Regex("""\s*\d+(\.\d+)*\s*$"""), "").trim()
            if (cleaned.length in 2..28 && cleaned.count { it == ' ' } <= 2) {
                normalizeRawToken(cleaned)?.let { return it }
            }
        }
        return null
    }

    /**
     * Normaliza un nombre de paquete (ej. `com.whatsapp`, `com.twitter.android.MainActivity`)
     * o un nombre legible (ej. `WhatsApp`, `One_UI_Home`) a un titulo limpio.
     */
    fun normalizeRawToken(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val withoutActivitySlash = raw.substringBefore('/').trim()
        val stripped = stripCopyAndEditSuffixes(withoutActivitySlash)
        if (stripped.isBlank()) return null

        val lower = stripped.lowercase(Locale.ROOT)
        if (lower in ignoredGenericTokens || stripped.all { it.isDigit() || it == '-' || it == '_' || it == ' ' }) {
            return null
        }

        // Coincidencia directa con diccionario de paquetes o prefijo de paquete (para actividades como com.whatsapp.HomeActivity)
        knownPackages[lower]?.let { return it }
        knownPackages.entries
            .sortedByDescending { it.key.length }
            .firstOrNull { (pkg, _) -> lower.startsWith("$pkg.") }
            ?.let { return it.value }

        // Coincidencia directa con alias legibles
        val normalizedSpace = lower.replace('_', ' ').replace('-', ' ').replace(Regex("""\s+"""), " ").trim()
        knownDisplayAliases[normalizedSpace]?.let { return it }

        // Si tiene formato de paquete Java (con puntos), extraer el segmento mas descriptivo
        if (stripped.contains('.')) {
            val segments = stripped.split('.')
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .filterNot { seg ->
                    val s = seg.lowercase(Locale.ROOT)
                    s in setOf(
                        "com", "org", "net", "io", "co", "app", "tv", "me", "edu", "gov",
                        "android", "google", "apps", "sec", "miui", "oppo", "xiaomi", "samsung",
                        "client", "mobile", "phone", "release", "free", "pro", "lite", "global"
                    ) || s.endsWith("activity") || s.endsWith("fragment") || s.endsWith("application")
                }
            val best = segments.lastOrNull() ?: return null
            val bestLower = best.lowercase(Locale.ROOT)
            knownDisplayAliases[bestLower]?.let { return it }
            if (bestLower in ignoredGenericTokens || best.all { it.isDigit() }) return null
            return formatReadableName(best)
        }

        return formatReadableName(stripped)
    }

    private fun stripCopyAndEditSuffixes(raw: String): String {
        return raw
            .replace(Regex("""\(\d+\)$"""), "")
            .replace(Regex("""[-_](?:edit|edited|copy|copia|crop|cropped)(?:\d*)$""", RegexOption.IGNORE_CASE), "")
            .trim('_', '-', ' ')
    }

    private fun formatReadableName(rawName: String): String? {
        val withSpaces = rawName
            .replace(Regex("""([a-z])([A-Z])"""), "$1 $2")
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (withSpaces.isBlank() || withSpaces.lowercase(Locale.ROOT) in ignoredGenericTokens) return null
        return withSpaces.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                if (word.length <= 3 && word.all { it.isUpperCase() }) word
                else word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
            }
    }
}
