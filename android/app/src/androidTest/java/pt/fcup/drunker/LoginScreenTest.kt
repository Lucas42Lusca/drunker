package pt.fcup.drunker

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import pt.fcup.drunker.ui.auth.AuthUiState
import pt.fcup.drunker.ui.auth.LoginContent

/** Teste de interface: corre no emulador (pasta androidTest). */
class LoginScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun botaoEntrar_soFicaAtivoComOsDoisCamposPreenchidos() {
        var pedido: Pair<String, String>? = null
        composeRule.setContent {
            LoginContent(
                state = AuthUiState(),
                onLogin = { u, p -> pedido = u to p },
                onGoToRegister = {},
                onContinueAsGuest = {},
            )
        }
        composeRule.onNodeWithTag("botao_entrar").assertIsNotEnabled()
        composeRule.onNodeWithTag("campo_utilizador").performTextInput("ana")
        composeRule.onNodeWithTag("botao_entrar").assertIsNotEnabled()
        composeRule.onNodeWithTag("campo_password").performTextInput("segredo1")
        composeRule.onNodeWithTag("botao_entrar").assertIsEnabled().performClick()
        assertEquals("ana" to "segredo1", pedido)
    }
}
