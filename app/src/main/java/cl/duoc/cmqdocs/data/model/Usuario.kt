package cl.duoc.cmqdocs.data.model

/**
 * Perfiles del caso CMQ. Cada perfil tiene permisos diferenciados (mínimo privilegio):
 * solo accede a la información necesaria para sus funciones.
 */
enum class Rol(val etiqueta: String) {
    FUNCIONARIO("Funcionario"),
    ADMINISTRATIVO("Personal administrativo"),
    JEFATURA("Jefatura / Encargado de centro"),
    RRHH("Recursos Humanos"),
    ADMIN_TI("TI y Ciberseguridad");

    /** Puede consultar expedientes de otros funcionarios (jefatura: solo su centro). */
    val puedeVerFuncionarios: Boolean
        get() = this == ADMINISTRATIVO || this == JEFATURA || this == RRHH

    /** Puede cargar documentos a nombre de otro funcionario. */
    val puedeCargarParaOtros: Boolean
        get() = this == ADMINISTRATIVO || this == RRHH

    /** Puede aprobar o rechazar documentos pendientes. */
    val puedeValidar: Boolean
        get() = this == JEFATURA || this == RRHH

    /** Puede revisar el registro de accesos (trazabilidad). */
    val puedeVerAuditoria: Boolean
        get() = this == ADMIN_TI

    /** Puede cargar documentos (propios o de otros). */
    val puedeCargar: Boolean
        get() = this == FUNCIONARIO || puedeCargarParaOtros
}

data class Usuario(
    val id: Int,
    val nombre: String,
    val correo: String,
    val rol: Rol,
    /** Si el usuario también es funcionario, ID de su expediente. */
    val funcionarioId: Int?,
    /** Las jefaturas solo ven funcionarios de su centro. */
    val centroSalud: String?
) {
    fun puedeVerExpediente(funcionario: Funcionario): Boolean = when (rol) {
        Rol.FUNCIONARIO -> funcionarioId == funcionario.id
        Rol.JEFATURA -> centroSalud == funcionario.centroSalud
        Rol.ADMINISTRATIVO, Rol.RRHH -> true
        Rol.ADMIN_TI -> false
    }

    fun puedeCargarEn(idFuncionario: Int): Boolean =
        rol.puedeCargarParaOtros || (rol.puedeCargar && funcionarioId == idFuncionario)

    /** Regla de negocio: un documento aprobado ya no se edita ni se elimina (trazabilidad). */
    fun puedeGestionar(documento: Documento): Boolean =
        documento.estado != EstadoDocumento.APROBADO && puedeCargarEn(documento.funcionarioId)
}
