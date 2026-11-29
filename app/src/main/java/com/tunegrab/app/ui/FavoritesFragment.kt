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
import androidx.lifecycle.lifecycleScope
import com.tunegrab.app.MainActivity
import com.tunegrab.app.R
import com.tunegrab.app.theme.TuneGrabTheme

/** Favoritos: casca que hospeda [FavoritesScreen]. */
class FavoritesFragment : Fragment() {

    /** Bump em onResume para a lista recarregar (favorito pode ter mudado
     *  no player enquanto esta aba estava em segundo plano). */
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
                        onGoHome = { (activity as? MainActivity)?.openTab(R.id.navHome) },
                        scope = viewLifecycleOwner.lifecycleScope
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
