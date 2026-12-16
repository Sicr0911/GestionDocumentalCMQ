package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.repository.AuthRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val correo: String = "",
    val clave: String = "",
    val errorCorreo: String? = null,
    val errorClave: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    val ingresoExitoso: Boolean = false
)

class LoginViewModel(
    private val authRepository: AuthRepository = RepositoryProvider.authRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    /** true si se llegó al login porque la sesión anterior se cerró por inactividad. */
    val cierrePorInactividad: StateFlow<Boolean> = authRepository.cierrePorInactividad

    /** true si se llegó al login porque el servidor dejó de aceptar la sesión. */
    val sesionExpirada: StateFlow<Boolean> = authRepository.sesionExpirada

    fun onCorreoChange(valor: String) {
        _uiState.update { it.copy(correo = valor, errorCorreo = null, errorGeneral = null) }
    }

    fun onClaveChange(valor: String) {
        _uiState.update { it.copy(clave = valor, errorClave = null, errorGeneral = null) }
    }

    fun ingresar() {
        val estado = _uiState.value
        if (estado.cargando) return

        val errorCorreo = Validaciones.correo(estado.correo)
        val errorClave = Validaciones.clave(estado.clave)
        if (errorCorreo != null || errorClave != null) {
            _uiState.update { it.copy(errorCorreo = errorCorreo, errorClave = errorClave) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, errorGeneral = null) }
            authRepository.login(estado.correo, estado.clave)
                .onSuccess {
                    // Se borra la contraseña del estado apenas deja de ser necesaria.
                    _uiState.update { it.copy(cargando = false, clave = "", ingresoExitoso = true) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(cargando = false, errorGeneral = error.message) }
                }
        }
    }

    fun onIngresoConsumido() {
        _uiState.update { it.copy(ingresoExitoso = false) }
    }
}
