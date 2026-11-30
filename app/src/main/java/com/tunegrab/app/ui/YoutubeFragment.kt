package com.tunegrab.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import com.tunegrab.app.MainActivity
import com.tunegrab.app.theme.TuneGrabTheme

/**
 * Aba YouTube: casca ComposeView que hospeda [YoutubeScreen].
 */
class YoutubeFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setContent {
            TuneGrabTheme {
                YoutubeScreen(
                    onGrab = { url ->
                        (activity as? MainActivity)?.openDownloadFor(url)
                    }
                )
            }
        }
    }
}
