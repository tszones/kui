package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.pagination.KuiPagination

@Composable
fun ResultPages() {
    var page by remember { mutableStateOf(0) }

    KuiPagination(page = page, pageCount = 20, onPageChange = { page = it })
}
