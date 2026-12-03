package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.BlockKind
import com.example.game.GamePhase
import com.example.game.GameSnapshot
import com.example.game.SpikeDir
import com.example.game.WORLD_HEIGHT
import com.example.game.WORLD_WIDTH
import com.example.game.WorldPalette
import com.example.ui.theme.DevilBloodRed
import com.example.ui.theme.DevilEmerald
import com.example.ui.theme.DevilEyesOrange
import com.example.ui.theme.DevilGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun GameArenaCanvas(
    snapshot: GameSnapshot,
    palette: WorldPalette,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        // Fill outer surround with world wall color
        drawRect(color = palette.wallColor)

        val scale = min(size.width / WORLD_WIDTH, size.height / WORLD_HEIGHT)
        val drawW = WORLD_WIDTH * scale
        val drawH = WORLD_HEIGHT * scale
        val offsetX = (size.width - drawW) * 0.5f
        val offsetY = (size.height - drawH) * 0.5f

        withTransform({
            translate(offsetX, offsetY)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            // Arena floor/sky background
            drawRect(
                color = palette.arenaColor,
                topLeft = Offset.Zero,
                size = Size(WORLD_WIDTH, WORLD_HEIGHT),
            )

            // Subtle geometric grid lines for Level Devil spatial precision
            val gridColor = palette.wallColor.copy(alpha = 0.08f)
            var gx = 60f
            while (gx < WORLD_WIDTH) {
                drawLine(
                    color = gridColor,
                    start = Offset(gx, 0f),
                    end = Offset(gx, WORLD_HEIGHT),
                    strokeWidth = 1.2f,
                )
                gx += 60f
            }
            var gy = 60f
            while (gy < WORLD_HEIGHT) {
                drawLine(
                    color = gridColor,
                    start = Offset(0f, gy),
                    end = Offset(WORLD_WIDTH, gy),
                    strokeWidth = 1.2f,
                )
                gy += 60f
            }

            // Portals (concentric rotating squares)
            for (portal in snapshot.portals) {
                val cx = portal.x + portal.size * 0.5f
                val cy = portal.y + portal.size * 0.5f
                val t = snapshot.elapsedMs / 1000f
                val portalTint = when {
                    portal.flipGravityOnWarp -> Color(0xFF8E24AA)
                    portal.reverseControlsOnWarp -> Color(0xFFD84315)
                    else -> palette.accentColor
                }
                rotate(degrees = t * 95f, pivot = Offset(cx, cy)) {
                    drawRect(
                        color = portalTint,
                        topLeft = Offset(portal.x, portal.y),
                        size = Size(portal.size, portal.size),
                        style = Stroke(width = 3.5f),
                    )
                }
                rotate(degrees = -t * 130f, pivot = Offset(cx, cy)) {
                    val inner = portal.size * 0.58f
                    drawRect(
                        color = palette.doorInnerColor,
                        topLeft = Offset(cx - inner / 2f, cy - inner / 2f),
                        size = Size(inner, inner),
                        style = Stroke(width = 3f),
                    )
                }
                drawCircle(
                    color = portalTint,
                    radius = 4f,
                    center = Offset(cx, cy),
                )
            }

            // Fake doors (subtle reddish crack hint)
            for (fd in snapshot.fakeDoors) {
                if (fd.visible) {
                    drawArchedDoor(
                        x = fd.def.x,
                        y = fd.def.y,
                        w = fd.def.w,
                        h = fd.def.h,
                        frameColor = palette.doorFrameColor,
                        innerColor = if (fd.def.lethalOnTouch) Color(0xFF4A0E0E) else palette.doorInnerColor,
                        knobColor = DevilEyesOrange,
                    )
                }
            }

            // Real exit door
            drawArchedDoor(
                x = snapshot.doorX,
                y = snapshot.doorY,
                w = snapshot.doorW,
                h = snapshot.doorH,
                frameColor = if (snapshot.level.isFinaleDoor) Color(0xFF1E4D1B) else palette.doorFrameColor,
                innerColor = if (snapshot.level.isFinaleDoor) DevilEmerald else palette.doorInnerColor,
                knobColor = if (snapshot.level.isFinaleDoor) Color.White else DevilGold,
            )

            // Blocks
            for (b in snapshot.blocks) {
                if (!b.visible) continue
                when (b.def.kind) {
                    BlockKind.PHASE_ON_JUMP -> {
                        if (b.solid) {
                            drawRect(
                                color = palette.wallColor,
                                topLeft = Offset(b.x, b.y),
                                size = Size(b.w, b.h),
                            )
                            drawRect(
                                color = palette.accentColor.copy(alpha = 0.55f),
                                topLeft = Offset(b.x + 2f, b.y + 2f),
                                size = Size((b.w - 4f).coerceAtLeast(1f), (b.h - 4f).coerceAtLeast(1f)),
                                style = Stroke(width = 2.5f),
                            )
                        } else {
                            drawRect(
                                color = palette.wallColor.copy(alpha = 0.45f),
                                topLeft = Offset(b.x + 1.5f, b.y + 1.5f),
                                size = Size((b.w - 3f).coerceAtLeast(1f), (b.h - 3f).coerceAtLeast(1f)),
                                style = Stroke(
                                    width = 2.5f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                                ),
                            )
                        }
                    }
                    BlockKind.CRUMBLE -> {
                        val shakeX = if (b.crumbleTimer >= 0f) {
                            sin(snapshot.elapsedMs * 0.08f) * 3f
                        } else 0f
                        drawRect(
                            color = palette.wallColor,
                            topLeft = Offset(b.x + shakeX, b.y),
                            size = Size(b.w, b.h),
                        )
                        // Fracture lines
                        drawLine(
                            color = palette.arenaColor.copy(alpha = 0.7f),
                            start = Offset(b.x + shakeX + b.w * 0.25f, b.y),
                            end = Offset(b.x + shakeX + b.w * 0.45f, b.y + b.h * 0.65f),
                            strokeWidth = 2f,
                        )
                        drawLine(
                            color = palette.arenaColor.copy(alpha = 0.7f),
                            start = Offset(b.x + shakeX + b.w * 0.72f, b.y + b.h),
                            end = Offset(b.x + shakeX + b.w * 0.55f, b.y + b.h * 0.35f),
                            strokeWidth = 2f,
                        )
                    }
                    else -> {
                        drawRect(
                            color = palette.wallColor,
                            topLeft = Offset(b.x, b.y),
                            size = Size(b.w, b.h),
                        )
                        if (b.def.kind == BlockKind.MOVING_LOOP) {
                            drawCircle(
                                color = palette.accentColor,
                                radius = 4f,
                                center = Offset(b.x + b.w * 0.5f, b.y + b.h * 0.5f),
                            )
                        }
                    }
                }
            }

            // Springs
            for (sp in snapshot.springs) {
                val compressed = if (sp.compressedTimer > 0f) 4f else 0f
                // Base coil
                drawRect(
                    color = Color(0xFF2D2D2D),
                    topLeft = Offset(sp.x + 4f, sp.y + 4f + compressed * 0.5f),
                    size = Size(sp.def.w - 8f, (sp.def.h - 4f - compressed * 0.5f).coerceAtLeast(3f)),
                )
                // Top bounce pad
                drawRoundRect(
                    color = palette.accentColor,
                    topLeft = Offset(sp.x, sp.y + compressed),
                    size = Size(sp.def.w, 6f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
            }

            // Spikes
            for (s in snapshot.spikes) {
                if (s.visible) {
                    drawSpikes(
                        x = s.x,
                        y = s.y,
                        w = s.def.w,
                        h = s.def.h,
                        dir = s.def.dir,
                        color = palette.hazardColor,
                    )
                }
            }

            // Saws
            for (saw in snapshot.saws) {
                if (saw.visible) {
                    drawBuzzSaw(
                        cx = saw.x,
                        cy = saw.y,
                        radius = saw.def.radius,
                        angleRad = saw.angleRad,
                        bladeColor = palette.hazardColor,
                        coreColor = palette.arenaColor,
                    )
                }
            }

            // Coins
            for (c in snapshot.coins) {
                if (!c.collected || c.hazardActive) {
                    val fillColor = if (c.hazardActive) Color(0xFFD50000) else DevilGold
                    val innerColor = if (c.hazardActive) Color(0xFFFF8A80) else Color(0xFFFFF3B0)
                    drawCircle(
                        color = fillColor,
                        radius = c.def.radius,
                        center = Offset(c.x, c.y),
                    )
                    drawCircle(
                        color = innerColor,
                        radius = c.def.radius * 0.55f,
                        center = Offset(c.x, c.y),
                        style = Stroke(width = 2f),
                    )
                }
            }

            // Player silhouette
            if (snapshot.phase != GamePhase.DYING_TRANSITION) {
                drawPlayerSilhouette(snapshot)
            }

            // Dust / impact particles
            for (p in snapshot.particles) {
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                val pColor = if (p.isDark) Color.Black.copy(alpha = alpha) else palette.wallColor.copy(alpha = alpha)
                drawRect(
                    color = pColor,
                    topLeft = Offset(p.x - p.size * 0.5f, p.y - p.size * 0.5f),
                    size = Size(p.size, p.size),
                )
            }

            // Iconic Devil Eyes & Snapping Jagged Jaws transition overlay
            if (snapshot.phase == GamePhase.DYING_TRANSITION) {
                drawDevilChompOverlay(progress = snapshot.transitionProgress, isWin = false)
            } else if (snapshot.phase == GamePhase.LEVEL_CLEARED) {
                drawDevilChompOverlay(
                    progress = snapshot.transitionProgress,
                    isWin = true,
                    isFinale = snapshot.level.isFinaleDoor,
                )
            }
        }
    }
}

private fun DrawScope.drawArchedDoor(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    frameColor: Color,
    innerColor: Color,
    knobColor: Color,
) {
    val archR = w * 0.5f
    drawRoundRect(
        color = frameColor,
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(archR, archR),
    )
    val pad = 4.5f
    drawRoundRect(
        color = innerColor,
        topLeft = Offset(x + pad, y + pad),
        size = Size(w - pad * 2f, h - pad),
        cornerRadius = CornerRadius(archR - 2f, archR - 2f),
    )
    drawCircle(
        color = knobColor,
        radius = 2.6f,
        center = Offset(x + w - 10f, y + h * 0.56f),
    )
}

private fun DrawScope.drawSpikes(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    dir: SpikeDir,
    color: Color,
) {
    val path = Path()
    when (dir) {
        SpikeDir.UP -> {
            val count = (w / 14f).toInt().coerceAtLeast(1)
            val tw = w / count
            for (i in 0 until count) {
                val sx = x + i * tw
                path.moveTo(sx, y + h)
                path.lineTo(sx + tw * 0.5f, y)
                path.lineTo(sx + tw, y + h)
                path.close()
            }
        }
        SpikeDir.DOWN -> {
            val count = (w / 14f).toInt().coerceAtLeast(1)
            val tw = w / count
            for (i in 0 until count) {
                val sx = x + i * tw
                path.moveTo(sx, y)
                path.lineTo(sx + tw * 0.5f, y + h)
                path.lineTo(sx + tw, y)
                path.close()
            }
        }
        SpikeDir.LEFT -> {
            val count = (h / 14f).toInt().coerceAtLeast(1)
            val th = h / count
            for (i in 0 until count) {
                val sy = y + i * th
                path.moveTo(x + w, sy)
                path.lineTo(x, sy + th * 0.5f)
                path.lineTo(x + w, sy + th)
                path.close()
            }
        }
        SpikeDir.RIGHT -> {
            val count = (h / 14f).toInt().coerceAtLeast(1)
            val th = h / count
            for (i in 0 until count) {
                val sy = y + i * th
                path.moveTo(x, sy)
                path.lineTo(x + w, sy + th * 0.5f)
                path.lineTo(x, sy + th)
                path.close()
            }
        }
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawBuzzSaw(
    cx: Float,
    cy: Float,
    radius: Float,
    angleRad: Float,
    bladeColor: Color,
    coreColor: Color,
) {
    val teeth = 12
    val innerR = radius * 0.72f
    val path = Path()
    for (i in 0 until teeth) {
        val a0 = angleRad + (i * 2f * PI.toFloat()) / teeth
        val aMid = angleRad + ((i + 0.5f) * 2f * PI.toFloat()) / teeth
        val a1 = angleRad + ((i + 1f) * 2f * PI.toFloat()) / teeth
        val x0 = cx + cos(a0) * innerR
        val y0 = cy + sin(a0) * innerR
        val xm = cx + cos(aMid) * radius
        val ym = cy + sin(aMid) * radius
        val x1 = cx + cos(a1) * innerR
        val y1 = cy + sin(a1) * innerR
        if (i == 0) path.moveTo(x0, y0) else path.lineTo(x0, y0)
        path.lineTo(xm, ym)
        path.lineTo(x1, y1)
    }
    path.close()
    drawPath(path = path, color = bladeColor)
    drawCircle(color = coreColor, radius = radius * 0.28f, center = Offset(cx, cy))
    drawCircle(color = bladeColor, radius = radius * 0.12f, center = Offset(cx, cy))
}

private fun DrawScope.drawPlayerSilhouette(snapshot: GameSnapshot) {
    val px = snapshot.playerX
    val py = snapshot.playerY
    val pw = snapshot.playerW
    val ph = snapshot.playerH
    val bodyColor = Color(0xFF0A0A0A)
    val eyeColor = Color(0xFFFFF5E9)

    val center = Offset(px + pw * 0.5f, py + ph * 0.5f)
    withTransform({
        if (snapshot.gravityInverted) {
            scale(scaleX = 1f, scaleY = -1f, pivot = center)
        }
    }) {
        // Head
        val headR = pw * 0.34f
        val headCy = py + headR + 1f
        val headCx = px + pw * 0.5f
        drawCircle(
            color = bodyColor,
            radius = headR,
            center = Offset(headCx, headCy),
        )

        // Torso
        val torsoTop = py + headR * 1.85f
        val torsoH = ph * 0.42f
        val torsoW = pw * 0.56f
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(headCx - torsoW * 0.5f, torsoTop),
            size = Size(torsoW, torsoH),
            cornerRadius = CornerRadius(3f, 3f),
        )

        // Animated legs
        val legTop = torsoTop + torsoH - 2f
        val legBottom = py + ph
        val stride = if (snapshot.isGrounded) sin(snapshot.walkCycle) * (pw * 0.24f) else pw * 0.18f
        drawLine(
            color = bodyColor,
            start = Offset(headCx - pw * 0.12f, legTop),
            end = Offset(headCx - pw * 0.14f + stride, legBottom),
            strokeWidth = (pw * 0.2f).coerceAtLeast(3f),
        )
        drawLine(
            color = bodyColor,
            start = Offset(headCx + pw * 0.12f, legTop),
            end = Offset(headCx + pw * 0.14f - stride, legBottom),
            strokeWidth = (pw * 0.2f).coerceAtLeast(3f),
        )

        // Alert pinpoint eye facing direction
        val eyeX = headCx + if (snapshot.facingRight) headR * 0.42f else -headR * 0.42f
        drawCircle(
            color = eyeColor,
            radius = (pw * 0.09f).coerceAtLeast(1.8f),
            center = Offset(eyeX, headCy - 0.5f),
        )
    }
}

private fun DrawScope.drawDevilChompOverlay(
    progress: Float,
    isWin: Boolean,
    isFinale: Boolean = false,
) {
    // Snap shut quickly then hold/open
    val closeAmount = if (!isWin) {
        when {
            progress < 0.42f -> (progress / 0.42f)
            progress < 0.72f -> 1f
            else -> 1f - ((progress - 0.72f) / 0.28f)
        }.coerceIn(0f, 1f)
    } else {
        (progress / 0.75f).coerceIn(0f, 1f)
    }

    val jawColor = if (isWin && isFinale) Color(0xFF143A10) else DevilBloodRed
    val jawHeight = (WORLD_HEIGHT * 0.54f) * closeAmount
    val teethHeight = 30f
    val teethCount = 12
    val toothW = WORLD_WIDTH / teethCount

    // Top jaw
    drawRect(
        color = jawColor,
        topLeft = Offset.Zero,
        size = Size(WORLD_WIDTH, jawHeight),
    )
    // Bottom jaw
    drawRect(
        color = jawColor,
        topLeft = Offset(0f, WORLD_HEIGHT - jawHeight),
        size = Size(WORLD_WIDTH, jawHeight),
    )

    // Jagged white teeth along jaw edges
    if (closeAmount > 0.06f) {
        val topTeeth = Path().apply {
            moveTo(0f, jawHeight)
            for (i in 0 until teethCount) {
                val x0 = i * toothW
                lineTo(x0 + toothW * 0.5f, jawHeight + teethHeight * closeAmount)
                lineTo(x0 + toothW, jawHeight)
            }
            close()
        }
        drawPath(topTeeth, color = Color(0xFFFFF5E9))

        val botEdge = WORLD_HEIGHT - jawHeight
        val botTeeth = Path().apply {
            moveTo(0f, botEdge)
            for (i in 0 until teethCount) {
                val x0 = i * toothW
                lineTo(x0 + toothW * 0.5f, botEdge - teethHeight * closeAmount)
                lineTo(x0 + toothW, botEdge)
            }
            close()
        }
        drawPath(botTeeth, color = Color(0xFFFFF5E9))
    }

    // Glowing fierce devil eyes when jaws are mostly shut on death
    if (!isWin && closeAmount > 0.55f) {
        val eyeAlpha = ((closeAmount - 0.55f) / 0.45f).coerceIn(0f, 1f)
        val ey = WORLD_HEIGHT * 0.34f
        val leftEye = Path().apply {
            moveTo(WORLD_WIDTH * 0.34f, ey - 24f)
            lineTo(WORLD_WIDTH * 0.45f, ey + 6f)
            lineTo(WORLD_WIDTH * 0.36f, ey + 24f)
            close()
        }
        val rightEye = Path().apply {
            moveTo(WORLD_WIDTH * 0.66f, ey - 24f)
            lineTo(WORLD_WIDTH * 0.55f, ey + 6f)
            lineTo(WORLD_WIDTH * 0.64f, ey + 24f)
            close()
        }
        drawPath(leftEye, color = DevilEyesOrange.copy(alpha = eyeAlpha))
        drawPath(rightEye, color = DevilEyesOrange.copy(alpha = eyeAlpha))
    }
}
