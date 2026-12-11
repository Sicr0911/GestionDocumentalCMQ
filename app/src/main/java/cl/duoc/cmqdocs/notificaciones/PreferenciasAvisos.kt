package cl.duoc.cmqdocs.notificaciones

import android.content.Context
import cl.duoc.cmqdocs.data.model.Rol
import cl.duoc.cmqdocs.data.model.Usuario

/** Lo mínimo para calcular avisos sin sesión: de quién es el expediente y si valida documentos. */
data class PerfilAvisos(val funcionarioId: Int?, val puedeValidar: Boolean, val centroJefatura: String?)

/**
 * Guarda en SharedPreferences el perfil de avisos y las claves ya notificadas.
 * No guarda el token, la contraseña ni datos personales: solo un id numérico y el rol.
 * Se borra al cerrar sesión (RepositoryProvider).
 */
class PreferenciasAvisos(context: Context) {

    private val prefs = context.getSharedPreferences("cmq_avisos", Context.MODE_PRIVATE)

    fun guardarPerfil(usuario: Usuario) {
        prefs.edit()
            .putBoolean(HAY_PERFIL, true)
            .putInt(FUNCIONARIO, usuario.funcionarioId ?: -1)
            .putBoolean(VALIDA, usuario.rol.puedeValidar)
            // Una jefatura solo ve los pendientes de su centro (igual que en la bandeja).
            .putString(CENTRO, if (usuario.rol == Rol.JEFATURA) usuario.centroSalud else null)
            .apply()
    }

    fun leerPerfil(): PerfilAvisos? {
        if (!prefs.getBoolean(HAY_PERFIL, false)) return null
        return PerfilAvisos(
            funcionarioId = prefs.getInt(FUNCIONARIO, -1).takeIf { it >= 0 },
            puedeValidar = prefs.getBoolean(VALIDA, false),
            centroJefatura = prefs.getString(CENTRO, null)
        )
    }

    fun notificados(): Set<String> = prefs.getStringSet(NOTIFICADOS, emptySet()).orEmpty()

    fun marcarNotificados(claves: Collection<String>) {
        if (claves.isEmpty()) return
        // getStringSet entrega un set que no se debe modificar: se copia antes de agregar.
        prefs.edit().putStringSet(NOTIFICADOS, notificados() + claves).apply()
    }

    /** Al cerrar sesión: el siguiente usuario del teléfono no recibe avisos del anterior. */
    fun borrar() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val HAY_PERFIL = "hay_perfil"
        const val FUNCIONARIO = "funcionario_id"
        const val VALIDA = "puede_validar"
        const val CENTRO = "centro_jefatura"
        const val NOTIFICADOS = "notificados"
    }
}
