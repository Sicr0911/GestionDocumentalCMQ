package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.data.repository.FuncionarioRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import cl.duoc.cmqdocs.data.repository.SinConexionException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FuncionariosUiState(
    val cargando: Boolean = false,
    val funcionarios: List<Funcionario> = emptyList(),
    val busqueda: String = "",
    val desdeCache: Boolean = false,
    val error: String? = null
) {
    val filtrados: List<Funcionario>
        get() {
            val texto = busqueda.trim()
            if (texto.isEmpty()) return funcionarios
            return funcionarios.filter {
                it.nombre.contains(texto, ignoreCase = true) ||
                    it.rut.contains(texto) ||
                    it.cargo.contains(texto, ignoreCase = true) ||
                    it.centroSalud.contains(texto, ignoreCase = true)
            }
        }
}

/** Listado y búsqueda de funcionarios. La lista siempre se lee desde Room. */
class FuncionarioViewModel(
    private val funcionarioRepository: FuncionarioRepository = RepositoryProvider.funcionarioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FuncionariosUiState())
    val uiState: StateFlow<FuncionariosUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            funcionarioRepository.observarFuncionarios().collect { lista ->
                _uiState.update { it.copy(funcionarios = lista) }
            }
        }
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null, desdeCache = false) }
            funcionarioRepository.actualizarDesdeRed()
                .onSuccess { _uiState.update { it.copy(cargando = false) } }
                .onFailure { e ->
                    _uiState.update {
                        if (e is SinConexionException) {
                            it.copy(cargando = false, desdeCache = true)
                        } else {
                            it.copy(cargando = false, error = e.message)
                        }
                    }
                }
        }
    }

    fun onBusquedaChange(valor: String) {
        _uiState.update { it.copy(busqueda = valor) }
    }
}
