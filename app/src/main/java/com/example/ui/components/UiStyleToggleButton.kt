package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GlassRadius
import com.example.ui.theme.glass

@Composable
fun UiStyleToggleButton(
    useClassicUi: Boolean,
    accentColor: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.glass
    val shape = remember(useClassicUi) {
        RoundedCornerShape(if (useClassicUi) 24.dp else GlassRadius.Small)
    }
    val backgroundColor by animateColorAsState(
        targetValue = if (useClassicUi) {
            accentColor.copy(alpha = if (palette.isLight) 0.14f else 0.16f)
        } else {
            palette.surface
        },
        animationSpec = tween(180),
        label = "ui_style_toggle_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (useClassicUi) {
            accentColor.copy(alpha = if (palette.isLight) 0.55f else 0.65f)
        } else {
            palette.glassBorderSubtle
        },
        animationSpec = tween(180),
        label = "ui_style_toggle_border",
    )
    val iconTint by animateColorAsState(
        targetValue = if (useClassicUi) accentColor else palette.textSecondary,
        animationSpec = tween(180),
        label = "ui_style_toggle_icon",
    )
    val textColor by animateColorAsState(
        targetValue = if (useClassicUi) accentColor else palette.textPrimary,
        animationSpec = tween(180),
        label = "ui_style_toggle_text",
    )

    Row(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(backgroundColor)
            .border(
                width = if (useClassicUi) 1.dp else 0.75.dp,
                color = borderColor,
                shape = shape,
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp)
            .testTag("toggle_ui_style_button"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(
                if (useClassicUi) R.drawable.ic_ui_auto_awesome else R.drawable.ic_ui_layers
            ),
            contentDescription = stringResource(
                if (useClassicUi) R.string.cd_switch_to_new_ui else R.string.cd_switch_to_classic_ui
            ),
            tint = iconTint,
            modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = stringResource(
                if (useClassicUi) R.string.ui_style_new else R.string.ui_style_classic
            ),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (useClassicUi) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}
