package com.futbolpro.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun FutbolAvatar(size: Dp = 76.dp, coach: Boolean = false) {
    FutbolPortrait(
        size = size,
        skin = Color(0xFFD99B72),
        shirt = if (coach) Color(0xFF202B35) else Color(0xFF13A879),
        hair = if (coach) Color(0xFF33302D) else Color(0xFF241A16),
        coach = coach
    )
}

/** Retrato ilustrado de una persona; se dibuja localmente y no depende de imágenes externas. */
@Composable
fun FutbolPortrait(
    size: Dp,
    skin: Color,
    shirt: Color,
    hair: Color,
    coach: Boolean = false
) {
    Box(
        Modifier.size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF244A3C), Color(0xFF10251F), Color(0xFF172B40))))
            .border(2.dp, Color(0xFF13A879), CircleShape)
    ) {
        Canvas(Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * .5f

            // Luz suave del fondo y hombros.
            drawCircle(Color(0xFF6BE0AC).copy(alpha = .10f), w * .42f, Offset(cx, h * .38f))
            drawOval(Color(0xFF101A20).copy(alpha = .45f), Offset(w * .12f, h * .79f), Size(w * .76f, h * .25f))
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(shirt, shirt.copy(red = (shirt.red * .68f).coerceIn(0f, 1f)))),
                topLeft = Offset(w * .12f, h * .65f),
                size = Size(w * .76f, h * .48f),
                cornerRadius = CornerRadius(w * .24f)
            )
            // Cuello y orejas.
            drawRoundRect(skin, Offset(w * .42f, h * .53f), Size(w * .16f, h * .19f), CornerRadius(w * .06f))
            drawOval(skin, Offset(w * .235f, h * .34f), Size(w * .12f, h * .19f))
            drawOval(skin, Offset(w * .645f, h * .34f), Size(w * .12f, h * .19f))
            // Rostro.
            drawOval(skin, Offset(w * .285f, h * .16f), Size(w * .43f, h * .48f))
            // Pelo con silueta definida, sin brillos abstractos.
            val hairShape = Path().apply {
                moveTo(w * .27f, h * .39f)
                cubicTo(w * .22f, h * .16f, w * .32f, h * .055f, w * .51f, h * .07f)
                cubicTo(w * .70f, h * .055f, w * .79f, h * .19f, w * .73f, h * .40f)
                lineTo(w * .68f, h * .30f)
                cubicTo(w * .57f, h * .34f, w * .43f, h * .30f, w * .32f, h * .34f)
                close()
            }
            drawPath(hairShape, hair)
            if (coach) {
                drawRoundRect(hair, Offset(w * .27f, h * .27f), Size(w * .08f, h * .18f), CornerRadius(w * .04f))
                drawRoundRect(hair, Offset(w * .65f, h * .27f), Size(w * .08f, h * .18f), CornerRadius(w * .04f))
            }
            // Cejas, ojos, nariz y sonrisa.
            drawLine(hair, Offset(w * .37f, h * .39f), Offset(w * .45f, h * .38f), w * .018f)
            drawLine(hair, Offset(w * .55f, h * .38f), Offset(w * .63f, h * .39f), w * .018f)
            drawOval(Color(0xFF29231F), Offset(w * .395f, h * .405f), Size(w * .035f, h * .045f))
            drawOval(Color(0xFF29231F), Offset(w * .57f, h * .405f), Size(w * .035f, h * .045f))
            drawLine(Color(0xFF9B6048), Offset(cx, h * .43f), Offset(cx - w * .018f, h * .49f), w * .012f)
            drawLine(Color(0xFF8D493D), Offset(w * .445f, h * .545f), Offset(w * .555f, h * .545f), w * .014f)
            // Cuello de la camiseta y pequeño escudo.
            drawPath(Path().apply {
                moveTo(w * .40f, h * .66f); lineTo(cx, h * .73f); lineTo(w * .60f, h * .66f)
                lineTo(w * .56f, h * .64f); lineTo(cx, h * .69f); lineTo(w * .44f, h * .64f); close()
            }, Color.White.copy(alpha = .88f))
            drawCircle(Color.White.copy(alpha = .92f), w * .035f, Offset(w * .66f, h * .80f))
            drawCircle(Color(0xFF163D31), w * .018f, Offset(w * .66f, h * .80f))
            // Costuras deportivas.
            drawLine(Color.White.copy(alpha = .32f), Offset(w * .22f, h * .72f), Offset(w * .34f, h * .91f), w * .012f)
            drawLine(Color.White.copy(alpha = .32f), Offset(w * .78f, h * .72f), Offset(w * .66f, h * .91f), w * .012f)
        }
    }
}
