package com.onecam.sapphiren.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onecam.sapphiren.ui.theme.Glass

/**
 * Liquid Glass surface.
 *
 * Android has no realtime backdrop blur for arbitrary content on the
 * Sapphiren (API 30+), so this layers translucent fills + hairline border +
 * inner specular highlight, the closest stable "glass" look.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Glass.cornerLg),
    tint: Color = Glass.Black45,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(tint)
            .border(1.dp, Glass.hairline, shape),
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(Glass.White12)
                .padding(1.dp),
        ) { content() }
    }
}

@Composable
fun GlassChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = Glass.White55,
) {
    val shape = RoundedCornerShape(Glass.cornerPill)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) accent else Glass.Black45)
            .border(
                1.dp,
                if (selected) Color.White.copy(alpha = 0.6f) else Glass.hairline,
                shape,
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            color = if (selected) Color.Black else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
