package com.gersenx3.glauncher.data

import android.app.SearchManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore

/**
 * Un lugar donde se puede buscar lo que escribiste en el cajón
 * (Google, Play Store, YouTube, Spotify...).
 *
 * @param id       identificador estable; se usa para encender/apagar el buscador en Ajustes
 * @param label    nombre que se ve en el botón
 * @param kind     cómo se le manda la búsqueda (ver [Kind])
 * @param component actividad exacta que recibe la búsqueda (solo para apps detectadas)
 */
data class SearchProvider(
    val id: String,
    val label: String,
    val kind: Kind,
    val component: ComponentName? = null,
) {
    enum class Kind {
        GOOGLE,       // búsqueda web (app de Google o navegador)
        PLAY_STORE,   // búsqueda de apps en la tienda
        APP_SEARCH,   // app que acepta ACTION_SEARCH (YouTube, Contactos, Archivos...)
        MEDIA_PLAY,   // app de música que acepta "reproducir desde búsqueda" (Spotify, YT Music...)
    }
}

/**
 * Detecta en qué apps se puede buscar y manda la búsqueda.
 *
 * Android tiene dos "intenciones" estándar para esto:
 *  - ACTION_SEARCH: "busca este texto dentro de tu app".
 *  - MEDIA_PLAY_FROM_SEARCH: "busca y reproduce esta canción/artista".
 * Cualquier app instalada que las declare aparece sola, sin tener que programarla una por una.
 * (Para poder verlas en Android 11+ se declaran en <queries> del AndroidManifest.)
 */
object SearchProviders {

    /** Los dos fijos que siempre aparecen primero. */
    val builtIn = listOf(
        SearchProvider("google", "Google", SearchProvider.Kind.GOOGLE),
        SearchProvider("playstore", "Play Store", SearchProvider.Kind.PLAY_STORE),
    )

    /**
     * Lista completa: Google, Play Store y luego las apps detectadas en A-Z.
     * Puede tardar un poco: llamarla fuera del hilo principal.
     */
    fun load(context: Context): List<SearchProvider> {
        val pm = context.packageManager
        // Paquetes que ya cubren los botones fijos (no los repetimos)
        val skip = setOf(context.packageName, "com.android.vending")

        fun detect(action: String, kind: SearchProvider.Kind): List<SearchProvider> =
            pm.queryIntentActivities(Intent(action), 0)
                .filter { it.activityInfo.packageName !in skip && it.activityInfo.exported }
                .map { ri ->
                    val pkg = ri.activityInfo.packageName
                    // Usamos el nombre de la app (no el de la actividad, que a veces es "Buscar")
                    val appLabel = runCatching {
                        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                    }.getOrDefault(ri.loadLabel(pm).toString())
                    SearchProvider(
                        id = pkg,
                        label = appLabel,
                        kind = kind,
                        component = ComponentName(pkg, ri.activityInfo.name),
                    )
                }

        // ACTION_SEARCH tiene prioridad: si una app soporta las dos, la usamos para buscar (no reproducir)
        val found = (detect(Intent.ACTION_SEARCH, SearchProvider.Kind.APP_SEARCH) +
            detect(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH, SearchProvider.Kind.MEDIA_PLAY))
            .distinctBy { it.id }
            .sortedBy { normalize(it.label) }

        return builtIn + found
    }

    /** Abre [provider] buscando [query]. */
    fun search(context: Context, provider: SearchProvider, query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        val encoded = Uri.encode(q)
        when (provider.kind) {
            SearchProvider.Kind.GOOGLE -> {
                // Primero la app de Google; si no está, el navegador
                val web = Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q)
                if (web.resolveActivity(context.packageManager) != null) AppRepository.safeStart(context, web)
                else openUrl(context, "https://www.google.com/search?q=$encoded")
            }

            SearchProvider.Kind.PLAY_STORE -> {
                val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$encoded&c=apps"))
                if (market.resolveActivity(context.packageManager) != null) AppRepository.safeStart(context, market)
                else openUrl(context, "https://play.google.com/store/search?q=$encoded&c=apps")
            }

            SearchProvider.Kind.APP_SEARCH -> AppRepository.safeStart(
                context,
                Intent(Intent.ACTION_SEARCH)
                    .setComponent(provider.component)
                    .putExtra(SearchManager.QUERY, q)
                    // Algunas apps (p. ej. YouTube) leen "query" a secas
                    .putExtra("query", q),
            )

            SearchProvider.Kind.MEDIA_PLAY -> AppRepository.safeStart(
                context,
                Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
                    .setComponent(provider.component)
                    .putExtra(SearchManager.QUERY, q)
                    // "item/*" = cualquier tipo de contenido (canción, artista, álbum...)
                    .putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*"),
            )
        }
    }

    private fun openUrl(context: Context, url: String) =
        AppRepository.safeStart(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}
