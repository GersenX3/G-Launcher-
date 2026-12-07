package com.gersenx3.glauncher.data

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import com.gersenx3.glauncher.i18n.I18n
import java.text.Normalizer

/**
 * Una app instalada que se puede abrir.
 * @param key llave única y estable (ComponentName aplanado) que usamos en favoritas/ocultas
 * @param label nombre que se muestra (puede ser uno personalizado, ver "Renombrar")
 * @param originalLabel nombre real de la app, para poder regresar a él
 */
data class AppEntry(
    val key: String,
    val label: String,
    val packageName: String,
    val component: ComponentName,
    val originalLabel: String = label,
) {
    /** true si el usuario le puso otro nombre. */
    val isRenamed: Boolean get() = label != originalLabel

    /** Etiqueta sin acentos y en minúsculas, para que buscar "camara" encuentre "Cámara". */
    val searchLabel: String = normalize(label)
}

/** Quita acentos y pasa a minúsculas. */
fun normalize(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()

/** Funciones para listar, abrir y administrar apps. */
object AppRepository {

    /** Lee todas las apps con ícono en el cajón (excepto este launcher), ordenadas A-Z. */
    fun load(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != context.packageName }
            .map { ri ->
                val cn = ComponentName(ri.activityInfo.packageName, ri.activityInfo.name)
                AppEntry(
                    key = cn.flattenToString(),
                    label = ri.loadLabel(pm).toString(),
                    packageName = ri.activityInfo.packageName,
                    component = cn,
                )
            }
            .distinctBy { it.key }
            .sortedBy { it.searchLabel }
    }

    /** Abre una app. Si ya estaba abierta, la trae al frente. */
    fun launch(context: Context, app: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(app.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        safeStart(context, intent)
    }

    /** Abre la pantalla de "Información de la app" del sistema. */
    fun openAppInfo(context: Context, packageName: String) =
        safeStart(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))

    /** Pide al sistema desinstalar la app (muestra su propio diálogo de confirmación). */
    fun uninstall(context: Context, packageName: String) =
        safeStart(context, Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")))

    /** Abre la pantalla del sistema para elegir la app de inicio. */
    fun openHomeSettings(context: Context) = safeStart(context, Intent(Settings.ACTION_HOME_SETTINGS))

    /** startActivity que no truena si el teléfono no tiene esa pantalla. */
    fun safeStart(context: Context, intent: Intent) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, I18n.current.couldNotOpen, Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            Toast.makeText(context, I18n.current.noPermissionToOpen, Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Despliega la barra de notificaciones (gesto de deslizar hacia abajo en el inicio).
     * Usa una API oculta de Android por reflexión; si el teléfono no la permite, no hace nada.
     */
    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandNotifications(context: Context) {
        try {
            val service = context.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager")
                .getMethod("expandNotificationsPanel")
                .invoke(service)
        } catch (_: Throwable) {
            // Sin soporte en este teléfono: ignoramos el gesto.
        }
    }
}
