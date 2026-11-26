package com.prince.ghanaianteacherslessonaid.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.prince.ghanaianteacherslessonaid.data.repository.CatalogIndex
import com.prince.ghanaianteacherslessonaid.data.repository.CatalogRepository

/** The PDF library, or null while it is still being scanned (only the first time). Updates live after imports. */
@Composable
fun rememberCatalogIndex(): CatalogIndex? {
    val context = LocalContext.current.applicationContext
    val index by CatalogRepository.flow.collectAsState()
    LaunchedEffect(Unit) { CatalogRepository(context).getIndex() }
    return index
}
