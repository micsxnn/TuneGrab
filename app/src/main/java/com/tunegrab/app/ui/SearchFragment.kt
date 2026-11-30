package com.tunegrab.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.tunegrab.app.MainActivity
import com.tunegrab.app.search.SearchViewModel
import com.tunegrab.app.theme.TuneGrabTheme

/**
 * Aba de Busca: casca ComposeView que hospeda [SearchScreen].
 */
class SearchFragment : Fragment() {
    private val viewModel: SearchViewModel by lazy {
        ViewModelProvider(this, SearchViewModel.factory(requireContext()))[
            SearchViewModel::class.java
        ]
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setContent {
            TuneGrabTheme {
                SearchScreen(
                    viewModel = viewModel,
                    onDownload = { result ->
                        (activity as? MainActivity)?.openDownloadFor(result.webUrl)
                    }
                )
            }
        }
    }

    companion object {
        fun newInstance(): SearchFragment = SearchFragment()
    }
}
