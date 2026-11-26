package com.prince.ghanaianteacherslessonaid.ui.tools

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel

/** Creates (or re-uses after rotation) a ViewModel that needs the Application. [key] separates instances. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(key: String, crossinline build: (Application) -> VM): VM {
    val app = LocalContext.current.applicationContext as Application
    return viewModel(
        key = key,
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = build(app) as T
        }
    )
}
