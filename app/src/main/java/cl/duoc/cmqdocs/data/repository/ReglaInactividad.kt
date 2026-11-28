package cl.duoc.cmqdocs.data.repository

/**
 * Regla de seguridad: la sesión se cierra sola tras [LIMITE_MS] sin que el usuario toque la pantalla.
 * Evita que un teléfono olvidado desbloqueado deje expedientes a la vista.
 * Función pura, probada en ReglaInactividadTest.
 */
object ReglaInactividad {

    /** 5 minutos. */
    const val LIMITE_MS: Long = 5 * 60 * 1000

    fun expirada(ultimaActividadMs: Long, ahoraMs: Long, limiteMs: Long = LIMITE_MS): Boolean =
        ahoraMs - ultimaActividadMs >= limiteMs
}
