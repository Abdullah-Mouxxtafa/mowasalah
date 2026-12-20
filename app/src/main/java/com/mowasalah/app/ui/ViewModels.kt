package com.mowasalah.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mowasalah.app.MowasalahApp
import com.mowasalah.app.di.AppContainer

@Composable
inline fun <reified VM : ViewModel> mowasalahViewModel(
    key: String? = null,
    crossinline factory: (AppContainer) -> VM,
): VM {
    val app = LocalContext.current.applicationContext as MowasalahApp
    return viewModel(
        key = key,
        factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return factory(app.container) as T
            }
        },
    )
}
