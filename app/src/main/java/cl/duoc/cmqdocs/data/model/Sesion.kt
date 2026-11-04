package cl.duoc.cmqdocs.data.model

/** Sesión activa: token entregado por el backend y usuario autenticado. Vive solo en memoria. */
data class Sesion(
    val token: String,
    val usuario: Usuario
)
