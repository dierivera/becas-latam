package com.clubstudio.becaslatam

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface BecasState {
    data object Loading : BecasState
    data class Error(val message: String) : BecasState
    data class Ready(val becas: List<Beca>) : BecasState
}

class BecasViewModel(private val repository: BecasRepository = BecasRepository()) : ViewModel() {
    private val _state = MutableStateFlow<BecasState>(BecasState.Loading)
    val state: StateFlow<BecasState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = BecasState.Loading
        viewModelScope.launch {
            _state.value = try {
                val today = LocalDate.now()
                val open = repository.loadAll().filter { it.deadline == null || !it.deadline.isBefore(today) }
                BecasState.Ready(open)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                BecasState.Error(error.message ?: "No se pudieron cargar las becas")
            }
        }
    }
}
