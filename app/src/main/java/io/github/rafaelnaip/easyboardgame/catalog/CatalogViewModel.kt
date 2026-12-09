package io.github.rafaelnaip.easyboardgame.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Holds the catalog state for the screen: loads on creation, and again on retry. */
class CatalogViewModel(private val load: suspend () -> CatalogState) : ViewModel() {
    private val _state = MutableStateFlow<CatalogState>(CatalogState.Loading)
    val state: StateFlow<CatalogState> = _state

    init {
        retry()
    }

    fun retry() {
        _state.value = CatalogState.Loading
        viewModelScope.launch { _state.value = load() }
    }
}
