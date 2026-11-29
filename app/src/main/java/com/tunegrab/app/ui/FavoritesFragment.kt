package com.tunegrab.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import com.tunegrab.app.MainActivity
import com.tunegrab.app.theme.TuneGrabTheme

/**
 * Aba Favoritos: casca que hospeda [FavoritesScreen].
 *
 * Recarrega SEMPRE que a aba volta a aparecer (onResume sobe o [refreshKey]):
 * quem apagou no player ou salvou e voltou encontra a lista do jeito que ela
 * está agora.
 */
class FavoritesFragment : Fragment() {

    private var refreshKey by mutableIntStateOf(0)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setContent {
            TuneGrabTheme {
                key(refreshKey) {
                    FavoritesScreen(
                        onPlayRemote = { url -> (activity as? MainActivity)?.openPlayFor(url) },
                        onDownloadRemote = { url -> (activity as? MainActivity)?.openDownloadFor(url) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshKey++
    }
}
