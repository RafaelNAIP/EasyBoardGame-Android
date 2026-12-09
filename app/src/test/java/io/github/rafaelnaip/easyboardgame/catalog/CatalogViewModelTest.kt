package io.github.rafaelnaip.easyboardgame.catalog

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val loaded = CatalogState.Loaded(listOf(Game("a", "A", "1", "pt-BR")))
    private val failed = CatalogState.Failed(CatalogFailure.Network)

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `começa carregando e mostra o resultado da carga`() = runTest(dispatcher) {
        var calls = 0
        val vm = CatalogViewModel { calls++; loaded }
        assertEquals(CatalogState.Loading, vm.state.value)
        advanceUntilIdle()
        assertEquals(loaded, vm.state.value)
        assertEquals(1, calls)
    }

    @Test
    fun `tentar de novo volta a carregar e mostra o novo resultado`() = runTest(dispatcher) {
        val answers = ArrayDeque(listOf<CatalogState>(failed, loaded))
        val vm = CatalogViewModel { answers.removeFirst() }
        advanceUntilIdle()
        assertEquals(failed, vm.state.value)
        vm.retry()
        assertEquals(CatalogState.Loading, vm.state.value)
        advanceUntilIdle()
        assertEquals(loaded, vm.state.value)
    }
}
