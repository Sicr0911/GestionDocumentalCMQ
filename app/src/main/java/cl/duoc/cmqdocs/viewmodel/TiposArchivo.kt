package cl.duoc.cmqdocs.viewmodel

/** Reglas sobre los archivos adjuntos. Funciones puras, probadas en TiposArchivoTest. */
object TiposArchivo {

    /** 10 MB: suficiente para un PDF o una foto, evita llenar el teléfono. */
    const val TAMANO_MAXIMO_BYTES: Long = 10L * 1024 * 1024

    fun extension(nombre: String): String = nombre.substringAfterLast('.', "").lowercase()

    /** Tipo MIME que se entrega al visor del teléfono al abrir el archivo. */
    fun mimeDe(nombre: String): String = when (extension(nombre)) {
        "pdf" -> "application/pdf"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        else -> "application/octet-stream"
    }

    /** Solo las imágenes tienen vista previa dentro de la app; un PDF se abre con el visor. */
    fun esImagen(nombre: String): Boolean = extension(nombre) in setOf("jpg", "jpeg", "png")

    /** null si el tamaño es aceptable; si no, el mensaje a mostrar. Un tamaño desconocido (-1) se acepta. */
    fun validarTamano(bytes: Long): String? = when {
        bytes == 0L -> "El archivo está vacío"
        bytes > TAMANO_MAXIMO_BYTES -> "El archivo supera los 10 MB"
        else -> null
    }
}
