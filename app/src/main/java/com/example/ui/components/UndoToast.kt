package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SixtyTheme

data class UndoBannerState(
    val id: String,
    val message: String,
    val actionLabel: String = "Undo"
)

@Composable
fun FloatingUndoToast(
    banner: UndoBannerState?,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    AnimatedVisibility(
        visible = banner != null,
        enter = slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(180)),
        exit = slideOutVertically(tween(200)) { it / 2 } + fadeOut(tween(160)),
        modifier = modifier
    ) {
        if (banner != null) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .shadow(16.dp, RoundedCornerShape(22.dp))
                    .testTag("undo_toast"),
                shape = RoundedCornerShape(22.dp),
                color = colors.toastBg
            ) {
                Row(
                    modifier = Modifier
                        .background(colors.toastBg)
                        .padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = banner.message,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.toastFg,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = onUndo,
                        modifier = Modifier.testTag("undo_toast_button")
                    ) {
                        Text(
                            text = banner.actionLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = colors.toastAction,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}
