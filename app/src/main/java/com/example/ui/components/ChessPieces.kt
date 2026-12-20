package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.ui.theme.PieceBlackAccent
import com.example.ui.theme.PieceBlackBottom
import com.example.ui.theme.PieceBlackStroke
import com.example.ui.theme.PieceBlackTop
import com.example.ui.theme.PieceWhiteAccent
import com.example.ui.theme.PieceWhiteBottom
import com.example.ui.theme.PieceWhiteStroke
import com.example.ui.theme.PieceWhiteTop

/**
 * Handcrafted Staunton-style vector chess pieces rendered in a crisp 100x100 virtual canvas.
 * Ensures razor-sharp luxury silhouettes across every screen density with zero Unicode font variance.
 */
@Composable
fun ChessPieceGraphic(
    type: PieceType,
    color: PieceColor,
    modifier: Modifier = Modifier,
    showShadow: Boolean = true,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val minDim = minOf(size.width, size.height)
        val scaleFactor = minDim / 100f
        scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset(0f, 0f)) {
            if (showShadow) {
                drawOval(
                    color = Color.Black.copy(alpha = 0.28f),
                    topLeft = Offset(18f, 83f),
                    size = Size(64f, 11f),
                )
            }

            val isWhite = color == PieceColor.WHITE
            val fillBrush = Brush.verticalGradient(
                colors = if (isWhite) listOf(PieceWhiteTop, PieceWhiteBottom)
                else listOf(PieceBlackTop, PieceBlackBottom),
                startY = 10f,
                endY = 88f,
            )
            val outlineColor = if (isWhite) PieceWhiteStroke else PieceBlackStroke
            val detailColor = if (isWhite) PieceWhiteStroke.copy(alpha = 0.72f) else PieceBlackAccent.copy(alpha = 0.85f)
            val rimColor = if (isWhite) PieceWhiteAccent.copy(alpha = 0.65f) else PieceBlackAccent.copy(alpha = 0.35f)
            val stroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val detailStroke = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)

            when (type) {
                PieceType.PAWN -> drawPawn(fillBrush, outlineColor, detailColor, rimColor, stroke, detailStroke)
                PieceType.ROOK -> drawRook(fillBrush, outlineColor, detailColor, rimColor, stroke, detailStroke)
                PieceType.KNIGHT -> drawKnight(fillBrush, outlineColor, detailColor, rimColor, stroke, detailStroke, isWhite)
                PieceType.BISHOP -> drawBishop(fillBrush, outlineColor, detailColor, rimColor, stroke, detailStroke)
                PieceType.QUEEN -> drawQueen(fillBrush, outlineColor, detailColor, rimColor, stroke, detailStroke)
                PieceType.KING -> drawKing(fillBrush, outlineColor, detailColor, rimColor, stroke, detailStroke)
            }
        }
    }
}

private fun DrawScope.drawStandardBase(
    fill: Brush,
    outline: Color,
    detail: Color,
    rim: Color,
    stroke: Stroke,
    leftX: Float = 22f,
    rightX: Float = 78f,
    topY: Float = 75f,
    bottomY: Float = 87f,
) {
    val basePath = Path().apply {
        moveTo(leftX + 4f, topY)
        lineTo(rightX - 4f, topY)
        quadraticTo(rightX + 1f, (topY + bottomY) * 0.5f, rightX, bottomY)
        lineTo(leftX, bottomY)
        quadraticTo(leftX - 1f, (topY + bottomY) * 0.5f, leftX + 4f, topY)
        close()
    }
    drawPath(basePath, brush = fill)
    drawPath(basePath, color = outline, style = stroke)
    drawLine(
        color = rim,
        start = Offset(leftX + 7f, topY + 2.5f),
        end = Offset(rightX - 7f, topY + 2.5f),
        strokeWidth = 1.6f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = detail,
        start = Offset(leftX + 3f, bottomY - 4f),
        end = Offset(rightX - 3f, bottomY - 4f),
        strokeWidth = 1.8f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawPawn(
    fill: Brush,
    outline: Color,
    detail: Color,
    rim: Color,
    stroke: Stroke,
    detailStroke: Stroke,
) {
    val body = Path().apply {
        moveTo(30f, 76f)
        cubicTo(30f, 65f, 39f, 59f, 41f, 46f)
        lineTo(59f, 46f)
        cubicTo(61f, 59f, 70f, 65f, 70f, 76f)
        close()
    }
    drawPath(body, brush = fill)
    drawPath(body, color = outline, style = stroke)

    // Collar
    drawRoundRect(
        brush = fill,
        topLeft = Offset(34f, 41f),
        size = Size(32f, 7f),
        cornerRadius = CornerRadius(3.5f, 3.5f),
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(34f, 41f),
        size = Size(32f, 7f),
        cornerRadius = CornerRadius(3.5f, 3.5f),
        style = stroke,
    )

    // Head
    drawCircle(brush = fill, radius = 13.5f, center = Offset(50f, 28f))
    drawCircle(color = outline, radius = 13.5f, center = Offset(50f, 28f), style = stroke)
    drawArc(
        color = rim,
        startAngle = 200f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(40f, 18f),
        size = Size(20f, 20f),
        style = detailStroke,
    )

    drawStandardBase(fill, outline, detail, rim, stroke, leftX = 24f, rightX = 76f, topY = 75f, bottomY = 87f)
}

private fun DrawScope.drawRook(
    fill: Brush,
    outline: Color,
    detail: Color,
    rim: Color,
    stroke: Stroke,
    detailStroke: Stroke,
) {
    // Tower body
    val body = Path().apply {
        moveTo(27f, 76f)
        lineTo(32f, 36f)
        lineTo(68f, 36f)
        lineTo(73f, 76f)
        close()
    }
    drawPath(body, brush = fill)
    drawPath(body, color = outline, style = stroke)

    // Turret crown with merlons
    val crown = Path().apply {
        moveTo(29f, 36f)
        lineTo(24f, 29f)
        lineTo(24f, 16f)
        lineTo(34f, 16f)
        lineTo(34f, 23f)
        lineTo(44f, 23f)
        lineTo(44f, 16f)
        lineTo(56f, 16f)
        lineTo(56f, 23f)
        lineTo(66f, 23f)
        lineTo(66f, 16f)
        lineTo(76f, 16f)
        lineTo(76f, 29f)
        lineTo(71f, 36f)
        close()
    }
    drawPath(crown, brush = fill)
    drawPath(crown, color = outline, style = stroke)

    // Subtle stone band lines
    drawLine(detail, Offset(29f, 35f), Offset(71f, 35f), strokeWidth = 2f)
    drawLine(detail, Offset(32f, 41f), Offset(68f, 41f), strokeWidth = 1.6f)
    drawLine(rim, Offset(37f, 44f), Offset(34f, 72f), strokeWidth = 2f, cap = StrokeCap.Round)

    drawStandardBase(fill, outline, detail, rim, stroke, leftX = 21f, rightX = 79f, topY = 74f, bottomY = 87f)
}

private fun DrawScope.drawKnight(
    fill: Brush,
    outline: Color,
    detail: Color,
    rim: Color,
    stroke: Stroke,
    detailStroke: Stroke,
    isWhite: Boolean,
) {
    val horse = Path().apply {
        moveTo(28f, 76f)
        // Lower chest & sweep up toward neck
        cubicTo(30f, 64f, 43f, 57f, 42f, 45f)
        // Jaw to muzzle
        cubicTo(36f, 46f, 29f, 50f, 25f, 46f)
        cubicTo(20f, 42f, 22f, 35f, 28f, 31f)
        // Forehead to ear
        lineTo(40f, 22f)
        lineTo(46f, 13f)
        lineTo(51f, 21f)
        // Mane arch down back
        cubicTo(65f, 22f, 75f, 36f, 74f, 55f)
        cubicTo(73f, 64f, 72f, 70f, 73f, 76f)
        close()
    }
    drawPath(horse, brush = fill)
    drawPath(horse, color = outline, style = stroke)

    // Sculpted mane crest
    val mane = Path().apply {
        moveTo(52f, 22f)
        cubicTo(63f, 25f, 71f, 38f, 70f, 56f)
        cubicTo(69f, 64f, 68f, 69f, 69f, 73f)
    }
    drawPath(mane, color = detail, style = Stroke(width = 2.6f, cap = StrokeCap.Round))

    // Cheek contour line
    val jaw = Path().apply {
        moveTo(43f, 44f)
        cubicTo(48f, 42f, 52f, 37f, 53f, 32f)
    }
    drawPath(jaw, color = detail, style = detailStroke)

    // Eye & nostril
    val eyeColor = if (isWhite) PieceWhiteStroke else PieceBlackAccent
    drawCircle(color = eyeColor, radius = 2.5f, center = Offset(42f, 31f))
    drawCircle(color = eyeColor, radius = 1.7f, center = Offset(29f, 41f))

    // Highlight along bridge of nose
    drawLine(rim, Offset(32f, 30f), Offset(43f, 22f), strokeWidth = 2f, cap = StrokeCap.Round)

    drawStandardBase(fill, outline, detail, rim, stroke, leftX = 21f, rightX = 79f, topY = 74f, bottomY = 87f)
}

private fun DrawScope.drawBishop(
    fill: Brush,
    outline: Color,
    detail: Color,
    rim: Color,
    stroke: Stroke,
    detailStroke: Stroke,
) {
    val body = Path().apply {
        moveTo(29f, 76f)
        cubicTo(30f, 65f, 38f, 58f, 40f, 47f)
        lineTo(60f, 47f)
        cubicTo(62f, 58f, 70f, 65f, 71f, 76f)
        close()
    }
    drawPath(body, brush = fill)
    drawPath(body, color = outline, style = stroke)

    // Miter head
    val miter = Path().apply {
        moveTo(39f, 47f)
        cubicTo(32f, 38f, 35f, 24f, 50f, 17f)
        cubicTo(65f, 24f, 68f, 38f, 61f, 47f)
        close()
    }
    drawPath(miter, brush = fill)
    drawPath(miter, color = outline, style = stroke)

    // Finial orb
    drawCircle(brush = fill, radius = 5f, center = Offset(50f, 14f))
    drawCircle(color = outline, radius = 5f, center = Offset(50f, 14f), style = stroke)

    // Collar band
    drawRoundRect(
        brush = fill,
        topLeft = Offset(34f, 43f),
        size = Size(32f, 6.5f),
        cornerRadius = CornerRadius(3f, 3f),
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(34f, 43f),
        size = Size(32f, 6.5f),
        cornerRadius = CornerRadius(3f, 3f),
        style = stroke,
    )

    // Classic miter diagonal cut
    drawLine(detail, Offset(44f, 33f), Offset(56f, 26f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawLine(rim, Offset(41f, 37f), Offset(45f, 25f), strokeWidth = 1.8f, cap = StrokeCap.Round)

    drawStandardBase(fill, outline, detail, rim, stroke, leftX = 22f, rightX = 78f, topY = 74f, bottomY = 87f)
}

private fun DrawScope.drawQueen(
    fill: Brush,
    outline: Color,
    detail: Color,
    rim: Color,
    stroke: Stroke,
    detailStroke: Stroke,
) {
    // Sweeping gown body
    val body = Path().apply {
        moveTo(27f, 75f)
        cubicTo(28f, 62f, 31f, 52f, 30f, 42f)
        lineTo(70f, 42f)
        cubicTo(69f, 52f, 72f, 62f, 73f, 75f)
        close()
    }
    drawPath(body, brush = fill)
    drawPath(body, color = outline, style = stroke)

    // Five-point coronet
    val crown = Path().apply {
        moveTo(28f, 44f)
        lineTo(19f, 25f)
        lineTo(35f, 36f)
        lineTo(38f, 19f)
        lineTo(47f, 35f)
        lineTo(50f, 16f)
        lineTo(53f, 35f)
        lineTo(62f, 19f)
        lineTo(65f, 36f)
        lineTo(81f, 25f)
        lineTo(72f, 44f)
        close()
    }
    drawPath(crown, brush = fill)
    drawPath(crown, color = outline, style = stroke)

    // Coronet pearl tips
    val pearls = listOf(
        Offset(19f, 23f),
        Offset(38f, 17f),
        Offset(50f, 13.5f),
        Offset(62f, 17f),
        Offset(81f, 23f),
    )
    for (pt in pearls) {
        drawCircle(brush = fill, radius = 3.8f, center = pt)
        drawCircle(color = outline, radius = 3.8f, center = pt, style = Stroke(width = 2.4f))
    }

    // Waistband jewel lines
    drawLine(detail, Offset(29f, 44f), Offset(71f, 44f), strokeWidth = 2.2f)
    drawLine(detail, Offset(30f, 67f), Offset(70f, 67f), strokeWidth = 1.8f)
    drawLine(rim, Offset(35f, 49f), Offset(33f, 64f), strokeWidth = 1.8f, cap = StrokeCap.Round)

    drawStandardBase(fill, outline, detail, rim, stroke, leftX = 21f, rightX = 79f, topY = 74f, bottomY = 87f)
}

private fun DrawScope.drawKing(
    fill: Brush,
    outline: Color,
    detail: Color,
    rim: Color,
    stroke: Stroke,
    detailStroke: Stroke,
) {
    // Royal Cross on top
    val cross = Path().apply {
        moveTo(47f, 10f)
        lineTo(53f, 10f)
        lineTo(53f, 15f)
        lineTo(59f, 15f)
        lineTo(59f, 21f)
        lineTo(53f, 21f)
        lineTo(53f, 27f)
        lineTo(47f, 27f)
        lineTo(47f, 21f)
        lineTo(41f, 21f)
        lineTo(41f, 15f)
        lineTo(47f, 15f)
        close()
    }
    drawPath(cross, brush = fill)
    drawPath(cross, color = outline, style = stroke)

    // Crown lobes
    val crown = Path().apply {
        moveTo(31f, 52f)
        cubicTo(19f, 44f, 18f, 29f, 33f, 28f)
        cubicTo(42f, 28f, 46f, 33f, 50f, 36f)
        cubicTo(54f, 33f, 58f, 28f, 67f, 28f)
        cubicTo(82f, 29f, 81f, 44f, 69f, 52f)
        close()
    }
    drawPath(crown, brush = fill)
    drawPath(crown, color = outline, style = stroke)

    // Center pillar arch detail
    val centerArch = Path().apply {
        moveTo(42f, 51f)
        cubicTo(41f, 40f, 44f, 32f, 50f, 27f)
        cubicTo(56f, 32f, 59f, 40f, 58f, 51f)
    }
    drawPath(centerArch, color = detail, style = detailStroke)

    // Lower torso
    val torso = Path().apply {
        moveTo(27f, 75f)
        cubicTo(29f, 66f, 30f, 59f, 30f, 51f)
        lineTo(70f, 51f)
        cubicTo(70f, 59f, 71f, 66f, 73f, 75f)
        close()
    }
    drawPath(torso, brush = fill)
    drawPath(torso, color = outline, style = stroke)

    drawLine(detail, Offset(30f, 54f), Offset(70f, 54f), strokeWidth = 2f)
    drawLine(detail, Offset(30f, 67f), Offset(70f, 67f), strokeWidth = 1.8f)
    drawLine(rim, Offset(28f, 34f), Offset(37f, 32f), strokeWidth = 1.8f, cap = StrokeCap.Round)

    drawStandardBase(fill, outline, detail, rim, stroke, leftX = 21f, rightX = 79f, topY = 74f, bottomY = 87f)
}
