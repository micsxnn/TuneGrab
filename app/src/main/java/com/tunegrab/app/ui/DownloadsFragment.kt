package com.tunegrab.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.tunegrab.app.MainActivity
import com.tunegrab.app.R
import com.tunegrab.app.theme.TuneGrabTheme

/** Central de Downloads: casca que hospeda [DownloadsScreen].
 *  Toda a lógica de intents/estado vive no composable. */
class DownloadsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setContent {
            TuneGrabTheme {
                DownloadsScreen(
                    onGoHome = { (activity as? MainActivity)?.openTab(R.id.navHome) },
                    scope = viewLifecycleOwner.lifecycleScope
                )
            }
        }
    }
}
