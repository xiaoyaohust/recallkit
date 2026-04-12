package com.recallkit.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp

@Composable
fun RecallKitPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(RecallKitThemeTokens.CornerLarge),
            ),
        color = MaterialTheme.colorScheme.surface,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(RecallKitThemeTokens.CornerLarge),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(RecallKitThemeTokens.CardPadding),
            content = content,
        )
    }
}
