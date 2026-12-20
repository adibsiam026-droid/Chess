package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.chess.BoardState
import com.example.chess.BoardTheme
import com.example.chess.GameStatus
import com.example.chess.Move
import com.example.chess.PieceColor
import com.example.chess.Square
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.CheckCrimson
import com.example.ui.theme.CheckCrimsonGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

@Composable
fun InteractiveChessBoard(
    boardState: BoardState,
    theme: BoardTheme,
    isFlipped: Boolean,
    selectedSquare: Square?,
    legalMoves: List<Move>,
    lastMove: Move?,
    hintMove: Move?,
    status: GameStatus,
    showLegalMoves: Boolean,
    showCoordinates: Boolean,
    interactive: Boolean,
    onSquareTapped: (Square) -> Unit,
    onPieceDragged: (Square, Square) -> Unit,
    modifier: Modifier = Modifier,
) {
    val legalTargetsBySquare = remember(legalMoves) {
        legalMoves.associateBy { it.to }
    }
    val checkSquare = remember(boardState, status) {
        when (status) {
            is GameStatus.InCheck -> boardState.findKing(status.color)
            is GameStatus.Finished -> if (status.winner != null) {
                boardState.findKing(status.winner.opposite)
            } else null
            else -> null
        }
    }

    // Track drag state for fluid drag-and-drop piece movement
    var draggedFrom by remember { mutableStateOf<Square?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(16.dp, RoundedCornerShape(14.dp), spotColor = Color.Black.copy(alpha = 0.65f))
            .clip(RoundedCornerShape(14.dp))
            .background(theme.frameColor)
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(ChampagneGold.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.4f))
                ),
                shape = RoundedCornerShape(14.dp),
            )
            .padding(6.dp)
            .testTag("chess_board"),
    ) {
        val boardPx = with(LocalDensity.current) { maxWidth.toPx() }
        val squarePx = boardPx / 8f
        val squareDp = maxWidth / 8f

        fun screenToSquare(x: Float, y: Float): Square? {
            val visualCol = (x / squarePx).toInt()
            val visualRow = (y / squarePx).toInt()
            if (visualCol !in 0..7 || visualRow !in 0..7) return null
            return if (isFlipped) Square(7 - visualRow, 7 - visualCol) else Square(visualRow, visualCol)
        }

        fun squareCenter(sq: Square): Offset {
            val vRow = if (isFlipped) 7 - sq.row else sq.row
            val vCol = if (isFlipped) 7 - sq.col else sq.col
            return Offset((vCol + 0.5f) * squarePx, (vRow + 0.5f) * squarePx)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(9.dp))
                .pointerInput(boardState, isFlipped, interactive) {
                    if (!interactive) return@pointerInput
                    detectDragGestures(
                        onDragStart = { offset ->
                            val sq = screenToSquare(offset.x, offset.y)
                            val piece = sq?.let { boardState.pieceAt(it) }
                            if (sq != null && piece != null && piece.color == boardState.turn) {
                                draggedFrom = sq
                                dragOffset = offset
                                onSquareTapped(sq)
                            }
                        },
                        onDrag = { change, _ ->
                            if (draggedFrom != null) {
                                change.consume()
                                dragOffset = change.position
                            }
                        },
                        onDragEnd = {
                            val from = draggedFrom
                            val to = screenToSquare(dragOffset.x, dragOffset.y)
                            draggedFrom = null
                            if (from != null && to != null && from != to) {
                                onPieceDragged(from, to)
                            }
                        },
                        onDragCancel = {
                            draggedFrom = null
                        },
                    )
                },
        ) {
            // 8x8 Grid of Squares & Stationary Pieces
            Column(modifier = Modifier.fillMaxSize()) {
                for (vRow in 0 until 8) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (vCol in 0 until 8) {
                            val sq = if (isFlipped) Square(7 - vRow, 7 - vCol) else Square(vRow, vCol)
                            val piece = boardState.pieceAt(sq)
                            val isSelected = sq == selectedSquare
                            val isLastMove = lastMove != null && (sq == lastMove.from || sq == lastMove.to)
                            val legalMove = legalTargetsBySquare[sq]
                            val isCheckSq = sq == checkSquare && piece != null && piece.color == (status as? GameStatus.InCheck)?.color
                            val isCheckmateSq = sq == checkSquare && status is GameStatus.Finished && status.winner != null &&
                                status.reason == com.example.chess.EndReason.CHECKMATE

                            val baseColor = when {
                                isLastMove -> if (sq.isLight) theme.lastMoveLight else theme.lastMoveDark
                                else -> if (sq.isLight) theme.lightSquare else theme.darkSquare
                            }
                            val coordColor = if (sq.isLight) theme.darkSquare else theme.lightSquare

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(baseColor)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        enabled = interactive,
                                    ) { onSquareTapped(sq) }
                                    .testTag("sq_${sq.algebraic}"),
                            ) {
                                // Selected square soft gold highlight
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(theme.selectedColor.copy(alpha = 0.42f))
                                            .border(2.dp, ChampagneGoldBright.copy(alpha = 0.9f)),
                                    )
                                }

                                // Check / Checkmate crimson radial glow
                                if (isCheckSq || isCheckmateSq) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawRect(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    CheckCrimsonGlow.copy(alpha = 0.92f),
                                                    CheckCrimson.copy(alpha = 0.55f),
                                                    Color.Transparent,
                                                ),
                                                center = center,
                                                radius = size.minDimension * 0.68f,
                                            )
                                        )
                                    }
                                }

                                // Rank coordinate on left edge
                                if (showCoordinates && vCol == 0) {
                                    Text(
                                        text = sq.rankChar.toString(),
                                        color = coordColor.copy(alpha = 0.9f),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(start = 2.dp, top = 1.dp),
                                    )
                                }

                                // File coordinate on bottom edge
                                if (showCoordinates && vRow == 7) {
                                    Text(
                                        text = sq.fileChar.toString(),
                                        color = coordColor.copy(alpha = 0.9f),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 2.dp, bottom = 0.dp),
                                    )
                                }

                                // Piece (hidden while actively dragged from this square)
                                if (piece != null && sq != draggedFrom) {
                                    ChessPieceGraphic(
                                        type = piece.type,
                                        color = piece.color,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(1.5.dp),
                                    )
                                }

                                // Legal move dot or capture ring
                                if (showLegalMoves && legalMove != null) {
                                    val isCapture = piece != null || legalMove.isEnPassant
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        if (isCapture) {
                                            drawCircle(
                                                color = Color(0xFF1F1A14).copy(alpha = 0.36f),
                                                radius = size.minDimension * 0.44f,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                    width = size.minDimension * 0.09f
                                                ),
                                            )
                                        } else {
                                            drawCircle(
                                                color = Color(0xFF1F1A14).copy(alpha = 0.32f),
                                                radius = size.minDimension * 0.16f,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Hint Move Arrow Overlay
            if (hintMove != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val start = squareCenter(hintMove.from)
                    val end = squareCenter(hintMove.to)
                    val angle = atan2(end.y - start.y, end.x - start.x)
                    val headLen = squarePx * 0.32f
                    val shaftEnd = Offset(
                        end.x - cos(angle) * (headLen * 0.72f),
                        end.y - sin(angle) * (headLen * 0.72f),
                    )
                    val arrowColor = ChampagneGoldBright.copy(alpha = 0.9f)
                    drawLine(
                        color = Color.Black.copy(alpha = 0.35f),
                        start = start,
                        end = shaftEnd,
                        strokeWidth = squarePx * 0.16f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = arrowColor,
                        start = start,
                        end = shaftEnd,
                        strokeWidth = squarePx * 0.12f,
                        cap = StrokeCap.Round,
                    )
                    val headPath = Path().apply {
                        moveTo(end.x, end.y)
                        lineTo(
                            end.x - headLen * cos(angle - PI / 6.0).toFloat(),
                            end.y - headLen * sin(angle - PI / 6.0).toFloat(),
                        )
                        lineTo(
                            end.x - headLen * cos(angle + PI / 6.0).toFloat(),
                            end.y - headLen * sin(angle + PI / 6.0).toFloat(),
                        )
                        close()
                    }
                    drawPath(headPath, color = arrowColor)
                }
            }

            // Floating Dragged Piece
            val activeDragFrom = draggedFrom
            val draggedPiece = activeDragFrom?.let { boardState.pieceAt(it) }
            if (draggedPiece != null) {
                ChessPieceGraphic(
                    type = draggedPiece.type,
                    color = draggedPiece.color,
                    showShadow = false,
                    modifier = Modifier
                        .size(squareDp * 1.18f)
                        .offset {
                            IntOffset(
                                x = (dragOffset.x - squarePx * 0.59f).roundToInt(),
                                y = (dragOffset.y - squarePx * 0.85f).roundToInt(),
                            )
                        }
                        .zIndex(10f),
                )
            }
        }
    }
}

/**
 * Slim vertical evaluation bar representing centipawn advantage (White vs Black).
 */
@Composable
fun EvaluationBar(
    centipawnsForWhite: Int,
    isFlipped: Boolean,
    modifier: Modifier = Modifier,
) {
    // Sigmoid compression from centipawns to 0.05..0.95 fill fraction
    val whiteFractionTarget = remember(centipawnsForWhite) {
        val normalized = tanh(centipawnsForWhite / 600.0).toFloat()
        ((normalized + 1f) * 0.5f).coerceIn(0.05f, 0.95f)
    }
    val whiteFraction by animateFloatAsState(
        targetValue = whiteFractionTarget,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.85f),
        label = "eval_bar",
    )

    val whiteOnBottom = !isFlipped
    val lightFill = Color(0xFFEDE4D4)
    val darkFill = Color(0xFF28241E)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (whiteOnBottom) darkFill else lightFill)
            .border(1.dp, Color(0xFF474036), RoundedCornerShape(6.dp)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(if (whiteOnBottom) whiteFraction else 1f - whiteFraction)
                .align(Alignment.BottomCenter)
                .background(if (whiteOnBottom) lightFill else darkFill),
        )
    }
}

/**
 * Small mini-preview of a board theme for lobby / settings swatch pickers.
 */
@Composable
fun BoardThemeSwatch(
    theme: BoardTheme,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) ChampagneGold else Color(0xFF4A4338),
                    shape = RoundedCornerShape(8.dp),
                ),
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    Box(Modifier.weight(1f).fillMaxHeight().background(theme.lightSquare))
                    Box(Modifier.weight(1f).fillMaxHeight().background(theme.darkSquare))
                }
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    Box(Modifier.weight(1f).fillMaxHeight().background(theme.darkSquare))
                    Box(Modifier.weight(1f).fillMaxHeight().background(theme.lightSquare))
                }
            }
        }
        Text(
            text = theme.label,
            color = if (isSelected) ChampagneGoldBright else Color(0xFFB5AA99),
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
