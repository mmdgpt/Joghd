package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.OWL_AVATARS
import com.example.model.OwlAccessory

enum class OwlAvatarSize(val dp: Dp) {
    SM(32.dp),
    MD(42.dp),
    LG(52.dp),
    XL(66.dp)
}

@Composable
fun OwlAvatar(
    avatarId: Int,
    size: OwlAvatarSize = OwlAvatarSize.MD,
    modifier: Modifier = Modifier
) {
    val option = OWL_AVATARS.firstOrNull { it.id == avatarId } ?: OWL_AVATARS.first()
    val bgColor = Color(option.bgHex)
    val owlColor = Color(option.owlColorHex)
    val faceCream = Color(0xFFF8F1E3)
    val pupilInk = Color(0xFF1B2A4E)
    val beakGold = Color(0xFFE39D2E)

    Box(
        modifier = modifier
            .size(size.dp)
            .shadow(4.dp, CircleShape, ambientColor = Color(0x281B2A4E), spotColor = Color(0x281B2A4E))
            .clip(CircleShape)
            .background(bgColor)
            .border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = this.size.minDimension / 64f

            // Soft belly glow / body
            drawCircle(
                color = owlColor,
                radius = 21f * s,
                center = Offset(32f * s, 36f * s)
            )

            // Ear tufts
            val leftEar = Path().apply {
                moveTo(16f * s, 20f * s)
                lineTo(13f * s, 10f * s)
                lineTo(23f * s, 16f * s)
                close()
            }
            val rightEar = Path().apply {
                moveTo(48f * s, 20f * s)
                lineTo(51f * s, 10f * s)
                lineTo(41f * s, 16f * s)
                close()
            }
            drawPath(leftEar, color = owlColor)
            drawPath(leftEar, color = owlColor, style = Stroke(width = 2f * s, join = StrokeJoin.Round))
            drawPath(rightEar, color = owlColor)
            drawPath(rightEar, color = owlColor, style = Stroke(width = 2f * s, join = StrokeJoin.Round))

            // Facial discs
            drawOval(
                color = faceCream,
                topLeft = Offset(15f * s, 24.5f * s),
                size = Size(18f * s, 17f * s)
            )
            drawOval(
                color = faceCream,
                topLeft = Offset(31f * s, 24.5f * s),
                size = Size(18f * s, 17f * s)
            )

            // Pupils & catchlights
            drawCircle(pupilInk, radius = 4f * s, center = Offset(25.5f * s, 33.5f * s))
            drawCircle(pupilInk, radius = 4f * s, center = Offset(38.5f * s, 33.5f * s))
            drawCircle(Color.White, radius = 1.2f * s, center = Offset(26.8f * s, 32f * s))
            drawCircle(Color.White, radius = 1.2f * s, center = Offset(39.8f * s, 32f * s))

            // Expressive eyebrows
            drawLine(
                color = owlColor,
                start = Offset(14.5f * s, 25.5f * s),
                end = Offset(29.5f * s, 28.5f * s),
                strokeWidth = 4.2f * s,
                cap = StrokeCap.Round
            )
            drawLine(
                color = owlColor,
                start = Offset(49.5f * s, 25.5f * s),
                end = Offset(34.5f * s, 28.5f * s),
                strokeWidth = 4.2f * s,
                cap = StrokeCap.Round
            )

            // Golden clay beak
            val beak = Path().apply {
                moveTo(32f * s, 35f * s)
                lineTo(28.5f * s, 41.5f * s)
                lineTo(32f * s, 43.5f * s)
                lineTo(35.5f * s, 41.5f * s)
                close()
            }
            drawPath(beak, color = beakGold)

            // Belly feathers
            val feathers = Path().apply {
                moveTo(25f * s, 49f * s)
                quadraticTo(28f * s, 52f * s, 31f * s, 49f * s)
                moveTo(33f * s, 49f * s)
                quadraticTo(36f * s, 52f * s, 39f * s, 49f * s)
            }
            drawPath(
                feathers,
                color = faceCream.copy(alpha = 0.35f),
                style = Stroke(width = 2f * s, cap = StrokeCap.Round)
            )

            // Accessories matching original OwlAvatar.tsx
            when (option.accessory) {
                OwlAccessory.NONE -> Unit
                OwlAccessory.GLASSES -> {
                    val frame = Color(0xFFB87A3D)
                    drawCircle(frame, radius = 8.5f * s, center = Offset(24f * s, 33f * s), style = Stroke(2f * s))
                    drawCircle(frame, radius = 8.5f * s, center = Offset(40f * s, 33f * s), style = Stroke(2f * s))
                    drawLine(frame, Offset(31.5f * s, 33f * s), Offset(32.5f * s, 33f * s), strokeWidth = 2f * s)
                }
                OwlAccessory.CROWN -> {
                    val crown = Path().apply {
                        moveTo(22f * s, 15f * s)
                        lineTo(25f * s, 7f * s)
                        lineTo(32f * s, 12f * s)
                        lineTo(39f * s, 7f * s)
                        lineTo(42f * s, 15f * s)
                        close()
                    }
                    drawPath(crown, color = Color(0xFFF2B749))
                    drawPath(crown, color = Color(0xFFC98A1A), style = Stroke(1.5f * s, join = StrokeJoin.Round))
                }
                OwlAccessory.SCARF -> {
                    val scarf = Path().apply {
                        moveTo(15f * s, 47f * s)
                        quadraticTo(32f * s, 54f * s, 49f * s, 47f * s)
                        lineTo(47f * s, 54f * s)
                        quadraticTo(32f * s, 60f * s, 17f * s, 54f * s)
                        close()
                    }
                    drawPath(scarf, color = Color(0xFFE1483D))
                }
                OwlAccessory.HEADPHONES -> {
                    val hp = Color(0xFF5B3FD6)
                    drawArc(
                        color = hp,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(13f * s, 13f * s),
                        size = Size(38f * s, 38f * s),
                        style = Stroke(width = 3.5f * s)
                    )
                    drawRoundRect(hp, Offset(9f * s, 27f * s), Size(6f * s, 12f * s), CornerRadius(3f * s, 3f * s))
                    drawRoundRect(hp, Offset(49f * s, 27f * s), Size(6f * s, 12f * s), CornerRadius(3f * s, 3f * s))
                }
                OwlAccessory.HAT -> {
                    val red = Color(0xFFD6483D)
                    drawRoundRect(red, Offset(18f * s, 13f * s), Size(28f * s, 4f * s), CornerRadius(2f * s, 2f * s))
                    val top = Path().apply {
                        moveTo(23f * s, 13f * s)
                        lineTo(25f * s, 5f * s)
                        lineTo(39f * s, 5f * s)
                        lineTo(41f * s, 13f * s)
                        close()
                    }
                    drawPath(top, color = red)
                }
                OwlAccessory.COIN -> {
                    drawCircle(Color(0xFFF2B749), radius = 7f * s, center = Offset(49f * s, 49f * s))
                    drawCircle(Color(0xFFC98A1A), radius = 7f * s, center = Offset(49f * s, 49f * s), style = Stroke(1.5f * s))
                }
                OwlAccessory.MOON -> {
                    drawCircle(Color(0xFFF2B749), radius = 6f * s, center = Offset(49f * s, 16f * s))
                    drawCircle(bgColor, radius = 4.8f * s, center = Offset(52f * s, 14.5f * s))
                }
                OwlAccessory.LEAF -> {
                    val leaf = Path().apply {
                        moveTo(32f * s, 14f * s)
                        quadraticTo(39f * s, 6f * s, 45f * s, 12f * s)
                        quadraticTo(39f * s, 18f * s, 32f * s, 14f * s)
                        close()
                    }
                    drawPath(leaf, color = Color(0xFF23794F))
                }
            }
        }
    }
}

@Composable
fun OwlMascotImage(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    radialFeather: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (radialFeather) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black,
                                0.58f to Color.Black,
                                0.78f to Color.Black.copy(alpha = 0.80f),
                                0.98f to Color.Transparent,
                                1.0f to Color.Transparent
                            )
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        )
    } else {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(20.dp))
        )
    }
}
