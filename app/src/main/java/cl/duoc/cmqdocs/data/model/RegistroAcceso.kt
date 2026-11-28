package cl.duoc.cmqdocs.data.model

enum class AccionAuditoria(val etiqueta: String) {
    INICIO_SESION("Inicio de sesión"),
    INTENTO_FALLIDO("Intento de acceso fallido"),
    CIERRE_SESION("Cierre de sesión"),
    CONSULTA("Consulta"),
    APERTURA_ARCHIVO("Apertura / descarga de archivo"),
    CARGA("Carga de documento"),
    EDICION("Edición de documento"),
    ELIMINACION("Eliminación de documento"),
    APROBACION("Aprobación"),
    RECHAZO("Rechazo"),
    ACCESO_DENEGADO("Acceso denegado")
}

/** Registro de trazabilidad: quién hizo qué y cuándo. Se guarda en SQLite. */
data class RegistroAcceso(
    val id: Int,
    /** Formato yyyy-MM-dd HH:mm:ss */
    val fechaHora: String,
    val usuario: String,
    val accion: AccionAuditoria,
    val detalle: String
)
