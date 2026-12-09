package io.github.rafaelnaip.easyboardgame

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import io.github.rafaelnaip.easyboardgame.catalog.CatalogLoader
import io.github.rafaelnaip.easyboardgame.chat.ChatClient
import io.github.rafaelnaip.easyboardgame.key.ApiKeyStore
import io.github.rafaelnaip.easyboardgame.key.KeystoreCipher
import io.github.rafaelnaip.easyboardgame.net.UrlConnectionHttp
import io.github.rafaelnaip.easyboardgame.ui.EasyBoardGameApp
import io.github.rafaelnaip.easyboardgame.ui.theme.EbgTheme
import java.util.Locale

/** Entry point: wires the real server, HTTP and the Keystore-backed key into the screens. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = ApiKeyStore(getSharedPreferences("byok", Context.MODE_PRIVATE), KeystoreCipher())
        val deps = AppDeps(
            loadCatalog = CatalogLoader(BuildConfig.SERVER_URL, UrlConnectionHttp())::load,
            sendChat = ChatClient(BuildConfig.SERVER_URL)::send,
            keys = object : KeyAccess {
                override fun load() = store.load()
                override fun save(key: String) = store.save(key)
                override fun clear() = store.clear()
            },
            locale = serverLocale(Locale.getDefault()),
        )
        setContent {
            EbgTheme {
                Surface(Modifier.fillMaxSize()) {
                    EasyBoardGameApp(deps, Modifier.safeDrawingPadding())
                }
            }
        }
    }
}
