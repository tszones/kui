package dev.kui.examples

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.scrollarea.KuiScrollArea
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.surface.KuiSurface
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius

@Composable
fun ScrollAreaExample() {
    KuiSurface(Modifier.width(208.dp).height(288.dp)) {
        KuiScrollArea {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KuiText("Releases", variant = KuiTextVariant.Label)
                for (number in 40 downTo 1) {
                    KuiText("v1.2.0-beta.$number")
                    KuiSeparator()
                }
            }
        }
    }
}

@Composable
fun ScrollAreaLazyColumn() {
    val state = rememberLazyListState()

    KuiSurface(Modifier.fillMaxWidth().height(288.dp)) {
        KuiScrollArea(vertical = state) {
            LazyColumn(state = state, contentPadding = PaddingValues(horizontal = 16.dp)) {
                items(500) { index ->
                    Column(Modifier.padding(vertical = 12.dp)) {
                        KuiText("${People[index % People.size]}, message ${index + 1}", variant = KuiTextVariant.Label)
                        KuiText(Replies[index % Replies.size], color = LocalKuiColors.current.mutedForeground)
                    }
                    KuiSeparator()
                }
            }
        }
    }
}

@Composable
fun ScrollAreaHorizontal() {
    val state = rememberScrollState()

    KuiSurface(Modifier.width(288.dp)) {
        KuiScrollArea(vertical = null, horizontal = state) {
            Row(
                modifier = Modifier.horizontalScroll(state).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                for (name in listOf("Aurora", "Harbor", "Meadow", "Summit", "Canyon")) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Picture(Modifier.size(112.dp, 144.dp))
                        KuiText(name, variant = KuiTextVariant.Caption)
                    }
                }
            }
        }
    }
}

@Composable
fun ScrollAreaBoth() {
    val vertical = rememberScrollState()
    val horizontal = rememberScrollState()

    KuiSurface(Modifier.width(288.dp).height(208.dp)) {
        KuiScrollArea(vertical = vertical, horizontal = horizontal) {
            Column(Modifier.verticalScroll(vertical).horizontalScroll(horizontal).padding(16.dp)) {
                for (line in 0 until 30) {
                    val request = Requests[line * 7 % Requests.size]
                    KuiText("10:42:${line + 11}  $request  ${12 + line * 37 % 90} ms", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun ScrollAreaGrid() {
    val state = rememberLazyGridState()

    KuiSurface(Modifier.width(288.dp).height(240.dp)) {
        KuiScrollArea(vertical = state) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                state = state,
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(200) { Picture(Modifier.height(56.dp)) }
            }
        }
    }
}

@Composable
private fun Picture(modifier: Modifier) {
    Box(modifier.background(LocalKuiColors.current.muted, RoundedCornerShape(LocalKuiRadius.current.md)))
}

// Seven people and twelve texts, so that the same pair comes back only after 84 messages.
private val People = listOf("Ana Lima", "Tom Baker", "Priya Nair", "Jonas Olsen", "Lea Martin", "Omar Aziz", "Eva Novak")

private val Replies = listOf(
    "Looks good to me.",
    "Can we move this to Thursday? The build for the tablet is still running, and I would like to see it on a real " +
        "device before we tell anyone that it is done.",
    "Done.",
    "I have added the numbers from last week. The second chart now starts at zero, so the difference looks smaller than " +
        "it did in the first version.",
    "Thanks, I will take a look after lunch.",
    "The link in the second paragraph does not work for me.",
    "I am on the train until four and can only read along.",
    "Who has the key to the meeting room?",
    "The customer called again. They would like to have the export as a spreadsheet, with one sheet for every month.",
    "Yes, please.",
    "I found the reason: the file was saved twice, and the older one won.",
    "Let us talk about it tomorrow morning.",
)

private val Requests = listOf(
    "GET /api/projects?page=1&sort=name 200",
    "GET /api/projects/aurora/members 200",
    "POST /api/projects/aurora/comments 201",
    "GET /images/avatars/ana-lima.webp?width=72 304",
    "PATCH /api/projects/harbor/settings 200",
    "GET /api/search?query=release+notes&limit=20 200",
    "GET /api/projects/meadow/files/plan.pdf 404",
    "DELETE /api/projects/harbor/files/draft-2.pdf 204",
    "GET /api/notifications?unread=true 200",
    "POST /api/uploads 201",
    "GET /api/session 200",
)
