package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.card.KuiCard
import dev.kui.components.card.KuiCardContent
import dev.kui.components.skeleton.KuiSkeleton

@Composable
fun SkeletonExample() {
    Row(
        modifier = Modifier.semantics { contentDescription = "Loading profile" },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiSkeleton(Modifier.size(40.dp), shape = CircleShape)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KuiSkeleton(Modifier.size(width = 200.dp, height = 16.dp))
            KuiSkeleton(Modifier.size(width = 140.dp, height = 16.dp))
        }
    }
}

@Composable
fun SkeletonShapes() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiSkeleton(Modifier.size(48.dp), shape = CircleShape)
        KuiSkeleton(Modifier.size(width = 96.dp, height = 48.dp))
        KuiSkeleton(Modifier.size(width = 96.dp, height = 48.dp), shape = RectangleShape)
    }
}

@Composable
fun SkeletonCard() {
    KuiCard(
        modifier = Modifier
            .width(320.dp)
            .semantics { contentDescription = "Loading article" },
    ) {
        KuiSkeleton(Modifier.fillMaxWidth().height(144.dp))
        KuiSkeleton(Modifier.size(width = 160.dp, height = 20.dp))
        KuiCardContent {
            KuiSkeleton(Modifier.fillMaxWidth().height(16.dp))
            KuiSkeleton(Modifier.size(width = 208.dp, height = 16.dp))
        }
    }
}
