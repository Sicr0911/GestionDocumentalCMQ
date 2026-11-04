package cl.duoc.cmqdocs.data.model

enum class AccionAuditoria(val etiqueta: String) {
    INICIO_SESION("Inicio de sesión"),
    INTENTO_FALLIDO("Intento de acceso fallido"),
    CIERRE_SESION("Cierre de sesión"),
    CONSULTA("Consulta"),
    CARGA("Carga de documento"),
    APROBACION("Aprobación"),
    RECHAZO("Rechazo"),
    ACCESO_DENEGADO("Acceso denegado")
}

/** Registro de trazabilidad: quién hizo qué y cuándo. Lo genera el backend. */
data class RegistroAcceso(
    val id: Int,
    /** Formato yyyy-MM-dd HH:mm:ss */
    val fechaHora: String,
    val usuario: String,
    val accion: AccionAuditoria,
    val detalle: String
)
