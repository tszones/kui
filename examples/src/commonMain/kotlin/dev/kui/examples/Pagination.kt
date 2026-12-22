package dev.kui.examples

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.pagination.KuiPagination

@Composable
fun PaginationExample() {
    var page by remember { mutableIntStateOf(3) }

    KuiPagination(page = page, pageCount = 20, onPageChange = { page = it }, modifier = Modifier.fillMaxWidth())
}

@Composable
fun PaginationNarrow() {
    var page by remember { mutableIntStateOf(3) }

    KuiPagination(page = page, pageCount = 20, onPageChange = { page = it }, modifier = Modifier.widthIn(max = 320.dp))
}

@Composable
fun PaginationFewPages() {
    var page by remember { mutableIntStateOf(1) }

    KuiPagination(page = page, pageCount = 3, onPageChange = { page = it })
}
