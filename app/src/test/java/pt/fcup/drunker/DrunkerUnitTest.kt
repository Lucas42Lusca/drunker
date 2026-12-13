package pt.fcup.drunker

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import pt.fcup.drunker.data.remote.StatsDto
import pt.fcup.drunker.ui.auth.validateRegistration
import pt.fcup.drunker.ui.home.filterByCategory
import pt.fcup.drunker.ui.publish.PublishUiState
import pt.fcup.drunker.ui.publish.validatePublication
import pt.fcup.drunker.ui.stats.StatsViewModel

class DrunkerUnitTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // ---------- funções puras ----------
    @Test
    fun `filtrar por categoria devolve so essa categoria`() {
        val items = listOf(sampleContent(1, "Cerveja"), sampleContent(2, "Vinho"), sampleContent(3, "Cerveja"))
        assertEquals(listOf(1, 3), filterByCategory(items, "Cerveja").map { it.id })
        assertEquals(3, filterByCategory(items, null).size)
    }

    @Test
    fun `registo valida nome e palavra-passe`() {
        assertNotNull(validateRegistration("ab", "segredo1"))          // nome curto
        assertNotNull(validateRegistration("ana silva", "segredo1"))   // espaço não pode
        assertNotNull(validateRegistration("ana", "123"))              // password curta
        assertNull(validateRegistration("ana_2026", "segredo1"))       // tudo certo
    }

    @Test
    fun `publicacao sem foto ou sem categoria e recusada`() {
        assertEquals("Escolhe ou tira uma foto.", validatePublication(PublishUiState(title = "x", category = "Outro")))
        assertNotNull(validatePublication(PublishUiState(title = "", category = "Outro")))
    }

    // ---------- ViewModel com repositório falso ----------
    @Test
    fun `estatisticas carregam do repositorio`() = runTest {
        val stats = StatsDto(2, 10, 3, 4, 4.5, listOf(0, 0, 0, 2, 2), mapOf("Cerveja" to 2), emptyList())
        val viewModel = StatsViewModel(FakeContentRepository(stats = stats))
        val state = viewModel.state.value
        assertEquals(false, state.loading)
        assertEquals(10, state.stats?.totalViews)
        assertNull(state.error)
    }

    @Test
    fun `estatisticas mostram erro quando o servidor falha`() = runTest {
        val viewModel = StatsViewModel(FakeContentRepository(failWith = "Serviço indisponível"))
        assertEquals("Serviço indisponível", viewModel.state.value.error)
        assertNull(viewModel.state.value.stats)
    }
}
