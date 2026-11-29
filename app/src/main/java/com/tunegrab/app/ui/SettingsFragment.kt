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
import com.tunegrab.app.R
import com.tunegrab.app.theme.TuneGrabTheme

/**
 * Configurações: casca que hospeda [SettingsScreen].
 *
 * O [refreshKey] sobe no onResume: quando o usuário volta da aba YouTube
 * (onde o login acontece), o status da conta é relido — igual ao
 * refreshAccountUi() do original.
 */
class SettingsFragment : Fragment() {

    private var refreshKey by mutableIntStateOf(0)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setContent {
            TuneGrabTheme {
                key(refreshKey) {
                    SettingsScreen(
                        onOpenTab = { (activity as? MainActivity)?.openTab(it) }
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
