package org.codebench.composewebapp.ui.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.auth_group
import org.codebench.composewebapp.resources.auth_group1
import org.codebench.composewebapp.resources.auth_group2
import org.codebench.composewebapp.resources.auth_group3
import org.codebench.composewebapp.resources.auth_vector
import org.codebench.composewebapp.resources.auth_vector1
import org.codebench.composewebapp.resources.auth_vector2
import org.codebench.composewebapp.resources.auth_vector3
import org.codebench.composewebapp.ui.theme.AppTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

internal object AuthArtworkColors {
    val peach = Color(0xFFFFBE85) to Color(0xFF553319)
    val rose = Color(0xFFF6A8A5) to Color(0xFF713A3B)
    val green = Color(0xFFD7EAAE) to Color(0xFF3B5630)
    val lavender = Color(0xFFD6C6F7) to Color(0xFF493481)
    val blue = Color(0xFFB9DDF4) to Color(0xFF274B73)
}

@Composable
internal fun AuthArtwork(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.aspectRatio(486.4f / 520f)) {
        val width = maxWidth
        val height = maxHeight

        @Composable
        fun art(
            resource: DrawableResource,
            x: Float,
            y: Float,
            w: Float,
            h: Float,
            angle: Float = 0f,
        ) {
            Image(
                painterResource(resource),
                null,
                Modifier.offset(width * x, height * y).size(width * w, height * h).rotate(angle),
            )
        }

        art(Res.drawable.auth_vector, .025f, .20f, .96f, .58f)
        art(Res.drawable.auth_group, .092f, .137f, .35f, .31f, -12f)
        art(Res.drawable.auth_group1, .514f, .09f, .33f, .31f, 15f)
        art(Res.drawable.auth_group2, .27f, .48f, .45f, .40f, 10f)
        art(Res.drawable.auth_group3, .65f, .52f, .31f, .25f, -18f)
        art(Res.drawable.auth_vector1, .035f, .508f, .12f, .11f)
        art(Res.drawable.auth_vector2, .826f, .415f, .092f, .086f)
        art(Res.drawable.auth_vector3, .107f, .877f, .124f, .085f)

        @Composable
        fun badge(label: String, x: Float, y: Float, colors: Pair<Color, Color>) {
            Text(
                label,
                Modifier.offset(width * x, height * y)
                    .background(colors.first, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                color = colors.second,
                fontWeight = FontWeight.Bold,
            )
        }

        badge("C++", .035f, .035f, AuthArtworkColors.peach)
        badge("#", .44f, .04f, AuthArtworkColors.rose)
        badge("P", .77f, .39f, AuthArtworkColors.green)
        badge("J", .08f, .70f, AuthArtworkColors.lavender)
        badge(">>", .70f, .83f, AuthArtworkColors.blue)
    }
}

@Composable
internal fun AuthCloudBackground(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        fun cloud(color: Color, x: Float, y: Float, spread: Float) {
            val center = Offset(size.width * x, size.height * y)
            val radius = size.maxDimension * spread
            drawCircle(
                brush =
                    Brush.radialGradient(
                        0f to color,
                        0.45f to color.copy(alpha = color.alpha * 0.55f),
                        1f to Color.Transparent,
                        center = center,
                        radius = radius,
                    ),
                radius = radius,
                center = center,
            )
        }

        cloud(Color(0x9EC5B4FA), 0.12f, 0.28f, 0.43f)
        cloud(Color(0x9DB5CCFF), 0.48f, 0.92f, 0.42f)
        cloud(Color(0xB0FFD7CC), 0.88f, 0.30f, 0.41f)
        cloud(Color(0x9DDCC0FA), 0.88f, 0.82f, 0.39f)
    }
}

@Preview(name = "Иллюстрация BenchCode", widthDp = 440, heightDp = 320, showBackground = true)
@Composable
private fun AuthArtworkPreview() {
    AppTheme { AuthArtwork(Modifier.width(360.dp).padding(16.dp)) }
}
