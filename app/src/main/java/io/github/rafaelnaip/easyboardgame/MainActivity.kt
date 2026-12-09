package io.github.rafaelnaip.easyboardgame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.rafaelnaip.easyboardgame.catalog.CatalogLoader
import io.github.rafaelnaip.easyboardgame.catalog.CatalogViewModel
import io.github.rafaelnaip.easyboardgame.net.UrlConnectionHttp
import io.github.rafaelnaip.easyboardgame.ui.CatalogScreen

/** Entry point: the catalog, loaded from the EasyBoardGame server. Dark theme only, like the site. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val loader = CatalogLoader(BuildConfig.SERVER_URL, UrlConnectionHttp())
        setContent {
            // Site tokens (docs/DESIGN.md) come in their own step; Material's dark scheme until then.
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    val vm: CatalogViewModel = viewModel(
                        factory = viewModelFactory { initializer { CatalogViewModel(loader::load) } },
                    )
                    val state by vm.state.collectAsState()
                    CatalogScreen(state, onRetry = vm::retry, modifier = Modifier.safeDrawingPadding())
                }
            }
        }
    }
}
