package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.Usuario
import cl.duoc.cmqdocs.data.repository.AuthRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Expone el usuario autenticado a toda la app y permite cerrar sesión. */
class SesionViewModel(
    private val authRepository: AuthRepository = RepositoryProvider.authRepository
) : ViewModel() {

    val usuario: StateFlow<Usuario?> = authRepository.sesion
        .map { it?.usuario }
        .stateIn(viewModelScope, SharingStarted.Eagerly, authRepository.usuarioActual)

    fun cerrarSesion() {
        viewModelScope.launch { authRepository.logout() }
    }
}
