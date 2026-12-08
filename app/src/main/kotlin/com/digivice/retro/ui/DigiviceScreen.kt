package com.digivice.retro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.digivice.retro.BuildConfig
import com.digivice.retro.R
import com.digivice.retro.core.DigiviceEngine
import com.digivice.retro.core.Key
import com.digivice.retro.core.PetState
import com.digivice.retro.core.ScreenMode
import com.digivice.retro.core.UiState
import com.digivice.retro.core.lcdStateDescription
import kotlin.math.min

// 設計座標系：與原始參考圖同一尺寸，所有 asset 都係由原圖 1:1 裁切。
private const val DESIGN_W = 768f
private const val DESIGN_H = 1376f
private const val LCD_L = 92f
private const val LCD_T = 297f
private const val LCD_W = 584f
private const val LCD_H = 590f

// icon bbox（設計 px）
private val ICON_BOXES = listOf(
    floatArrayOf(139f, 319f, 216f, 396f),
    floatArrayOf(270f, 319f, 359f, 396f),
    floatArrayOf(403f, 319f, 507f, 396f),
    floatArrayOf(551f, 319f, 628f, 396f),
    floatArrayOf(144f, 788f, 214f, 867f),
    floatArrayOf(276f, 788f, 356f, 867f),
    floatArrayOf(413f, 788f, 492f, 867f),
    floatArrayOf(555f, 788f, 621f, 867f),
)
private val ICON_RES = listOf(
    R.drawable.icon_0, R.drawable.icon_1, R.drawable.icon_2, R.drawable.icon_3,
    R.drawable.icon_4, R.drawable.icon_5, R.drawable.icon_6, R.drawable.icon_7,
)
private val KEY_CENTERS = listOf(
    Key.A to floatArrayOf(161f, 1195f),
    Key.B to floatArrayOf(383f, 1195f),
    Key.C to floatArrayOf(606f, 1195f),
)
private const val KEY_HIT = 200f

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DigiviceScreen(
    ui: UiState,
    onKey: (Key) -> Unit,
    onPressed: (Key?) -> Unit = {},
    exposeTestTags: Boolean = BuildConfig.DEBUG,
) {
    val shell = ImageBitmap.imageResource(R.drawable.shell_bg)
    val icons: List<ImageBitmap> = ICON_RES.map { ImageBitmap.imageResource(it) }
    val patch = ImageBitmap.imageResource(R.drawable.lcd_patch)
    val heart = ImageBitmap.imageResource(R.drawable.heart)
    val spriteIdle = ImageBitmap.imageResource(R.drawable.sprite_idle)
    val spriteStatus = spriteIdle
    val spriteEating = ImageBitmap.imageResource(R.drawable.sprite_eating)
    val spritePunching = ImageBitmap.imageResource(R.drawable.sprite_punching)
    val spriteHealing = ImageBitmap.imageResource(R.drawable.sprite_healing)
    val spriteBattleLeft = ImageBitmap.imageResource(R.drawable.sprite_battle_left)
    val spriteBattleRight = ImageBitmap.imageResource(R.drawable.sprite_battle_right)
    val deckPressed = mapOf(
        Key.A to ImageBitmap.imageResource(R.drawable.deck_a_pressed),
        Key.B to ImageBitmap.imageResource(R.drawable.deck_b_pressed),
        Key.C to ImageBitmap.imageResource(R.drawable.deck_c_pressed),
    )

    val rootModifier = if (exposeTestTags) {
        Modifier.semantics { testTagsAsResourceId = true }
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = rootModifier.fillMaxSize().background(Color(0xFF111111)),
    ) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        val s = min(wPx / DESIGN_W, hPx / DESIGN_H)
        val ox = (wPx - DESIGN_W * s) / 2f
        val oy = (hPx - DESIGN_H * s) / 2f
        val density = LocalDensity.current

        Canvas(Modifier.fillMaxSize()) {
            drawImage(
                image = shell,
                dstOffset = IntOffset(ox.toInt(), oy.toInt()),
                dstSize = IntSize((DESIGN_W * s).toInt(), (DESIGN_H * s).toInt()),
                filterQuality = FilterQuality.None,
            )

            // 蓋住原圖 LCD 內已烘焙嘅內容
            drawRect(
                color = PixelArt.LCD_BG,
                topLeft = Offset(ox + LCD_L * s, oy + LCD_T * s),
                size = Size(LCD_W * s, LCD_H * s),
            )
            clipRect(
                left = ox + LCD_L * s,
                top = oy + LCD_T * s,
                right = ox + (LCD_L + LCD_W) * s,
                bottom = oy + (LCD_T + LCD_H) * s,
            ) {
                var ty = LCD_T
                while (ty < LCD_T + LCD_H) {
                    var tx = LCD_L
                    while (tx < LCD_L + LCD_W) {
                        drawImage(
                            image = patch,
                            dstOffset = IntOffset((ox + tx * s).toInt(), (oy + ty * s).toInt()),
                            dstSize = IntSize((40 * s).toInt() + 1, (40 * s).toInt() + 1),
                            filterQuality = FilterQuality.None,
                        )
                        tx += 40f
                    }
                    ty += 40f
                }
            }

            // icons
            icons.forEachIndexed { index: Int, bitmap: ImageBitmap ->
                val box = ICON_BOXES[index]
                drawImage(
                    image = bitmap,
                    dstOffset = IntOffset((ox + box[0] * s).toInt(), (oy + box[1] * s).toInt()),
                    dstSize = IntSize(
                        ((box[2] - box[0]) * s).toInt(),
                        ((box[3] - box[1]) * s).toInt(),
                    ),
                    filterQuality = FilterQuality.None,
                )
                if (ui.highlightIndex == index) {
                    drawRect(
                        color = PixelArt.INK,
                        topLeft = Offset(ox + (box[0] - 6f) * s, oy + (box[1] - 6f) * s),
                        size = Size((box[2] - box[0] + 12f) * s, (box[3] - box[1] + 12f) * s),
                        style = Stroke(width = 4f * s),
                    )
                }
            }

            drawStage(
                ui = ui,
                s = s,
                ox = ox,
                oy = oy,
                heart = heart,
                spriteHome = spriteIdle,
                spriteStatus = spriteStatus,
                spriteFeed = spriteEating,
                spriteTrain = spritePunching,
                spriteCare = spriteHealing,
                spriteBattleLeft = spriteBattleLeft,
                spriteBattleRight = spriteBattleRight,
            )
        }

        ui.pressedKey?.let { key ->
            val strip = deckPressed[key] ?: return@let
            Canvas(Modifier.fillMaxSize()) {
                drawImage(
                    image = strip,
                    dstOffset = IntOffset(ox.toInt(), (oy + 1070f * s).toInt()),
                    dstSize = IntSize((768f * s).toInt(), (270f * s).toInt()),
                    filterQuality = FilterQuality.None,
                )
            }
        }

        // ===== 語意節點（Maestro 用） =====
        Box(
            modifier = Modifier
                .offset(with(density) { (ox + LCD_L * s).toDp() }, with(density) { (oy + LCD_T * s).toDp() })
                .size(with(density) { (LCD_W * s).toDp() }, with(density) { (LCD_H * s).toDp() })
                .testTag("lcd-state")
                .semantics { contentDescription = lcdStateDescription(ui) },
        )

        icons.forEachIndexed { index: Int, _ ->
            val box = ICON_BOXES[index]
            Box(
                modifier = Modifier
                    .offset(
                        with(density) { (ox + box[0] * s).toDp() },
                        with(density) { (oy + box[1] * s).toDp() },
                    )
                    .size(
                        with(density) { ((box[2] - box[0]) * s).toDp() },
                        with(density) { ((box[3] - box[1]) * s).toDp() },
                    )
                    .testTag("icon-$index")
                    .semantics { contentDescription = "icon-$index" },
            )
        }

        KEY_CENTERS.forEach { (key, center) ->
            KeyHitTarget(
                key = key,
                centerX = center[0],
                centerY = center[1],
                s = s,
                ox = ox,
                oy = oy,
                onKey = onKey,
                onPressed = onPressed,
            )
        }
    }
}

@Composable
private fun KeyHitTarget(
    key: Key,
    centerX: Float,
    centerY: Float,
    s: Float,
    ox: Float,
    oy: Float,
    onKey: (Key) -> Unit,
    onPressed: (Key?) -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .offset(
                with(density) { (ox + (centerX - KEY_HIT / 2f) * s).toDp() },
                with(density) { (oy + (centerY - KEY_HIT / 2f) * s).toDp() },
            )
            .size(with(density) { (KEY_HIT * s).toDp() })
            .testTag("key-${key.name}")
            .semantics {
                contentDescription = "key ${key.name}"
                onClick(label = "press ${key.name}") {
                    onKey(key)
                    true
                }
            }
            .pointerInput(key) {
                detectTapGestures(
                    onPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onPressed(key)
                        // 一按下即出結果，唔使等手指離開
                        onKey(key)
                        tryAwaitRelease()
                        onPressed(null)
                    },
                )
            },
    )
}

private fun DrawScope.drawStage(
    ui: UiState,
    s: Float,
    ox: Float,
    oy: Float,
    heart: ImageBitmap,
    spriteHome: ImageBitmap,
    spriteStatus: ImageBitmap,
    spriteFeed: ImageBitmap,
    spriteTrain: ImageBitmap,
    spriteCare: ImageBitmap,
    spriteBattleLeft: ImageBitmap,
    spriteBattleRight: ImageBitmap,
) {
    val lcdX = ox + LCD_L * s
    val lcdY = oy + LCD_T * s

    fun image(bitmap: ImageBitmap, x: Float, y: Float) {
        drawImage(
            image = bitmap,
            dstOffset = IntOffset((lcdX + x * s).toInt(), (lcdY + y * s).toInt()),
            dstSize = IntSize((bitmap.width * s).toInt(), (bitmap.height * s).toInt()),
            filterQuality = FilterQuality.None,
        )
    }

    when (ui.mode) {
        ScreenMode.STATUS_VIEW -> {
            image(spriteStatus, 88f, 250f)
            drawStatusText(ui, s, lcdX, lcdY, heart)
        }

        ScreenMode.TRAIN_GAME -> {
            image(spriteTrain, 175f, 173f)
            drawGauge(ui, s, lcdX, lcdY)
            drawWall(s, lcdX, lcdY)
        }

        ScreenMode.BATTLE_MODE -> {
            image(spriteBattleLeft, 37f, 237f)
            image(spriteBattleRight, 338f, 183f)
            drawFireball(s, lcdX, lcdY)
        }

        ScreenMode.FEED_ACTION -> {
            image(spriteFeed, 197f, 158f)
            image(heart, 300f, 60f)
            image(heart, 350f, 40f)
            image(heart, 400f, 60f)
        }

        ScreenMode.CARE_ACTION -> {
            image(spriteCare, 197f, 139f)
        }

        ScreenMode.CLOCK_VIEW -> {
            drawClockText(ui, s, lcdX, lcdY)
        }

        else -> {
            image(spriteHome, 197f, 196f)
        }
    }

    ui.message?.let { drawMessage(it, s, lcdX, lcdY) }
}

private fun DrawScope.drawStatusText(
    ui: UiState,
    s: Float,
    lcdX: Float,
    lcdY: Float,
    heart: ImageBitmap,
) {
    val p = ui.pet
    val x = 312f
    val maxWidth = 258f
    val base = 4.6f

    fun text(value: String, y: Float) {
        val scale = min(base, maxWidth / PixelFont.width(value))
        drawPixelText(
            text = value,
            x = lcdX + x * s,
            y = lcdY + y * s,
            scale = scale * s,
            color = PixelArt.INK,
        )
    }

    fun hearts(y: Float, count: Int) {
        for (i in 0 until PetState.MAX_HEARTS) {
            val alpha = if (i < count) 1f else 0.25f
            drawImage(
                image = heart,
                dstOffset = IntOffset(
                    (lcdX + (x + i * 52f) * s).toInt(),
                    (lcdY + y * s).toInt(),
                ),
                dstSize = IntSize((46f * s).toInt(), (40f * s).toInt()),
                alpha = alpha,
                filterQuality = FilterQuality.None,
            )
        }
    }

    if (ui.statusPage == 0) {
        text("AGE ${p.age}", 150f)
        text("WT ${p.weightGrams}G", 207f)
        text("HUNGRY", 265f)
        hearts(318f, p.hungerHearts)
        text("STRONG", 385f)
        hearts(438f, p.strengthHearts)
    } else {
        text("WIN ${p.battleWins}", 160f)
        text("LOSE ${p.battleLosses}", 270f)
        text("EVO ${if (p.canEvolve) "YES" else "NO"}", 380f)
    }
}

private fun DrawScope.drawGauge(ui: UiState, s: Float, lcdX: Float, lcdY: Float) {
    val x = 200f
    val y = 105f
    val w = 330f
    val h = 46f
    drawRect(
        color = PixelArt.INK,
        topLeft = Offset(lcdX + x * s, lcdY + y * s),
        size = Size(w * s, h * s),
        style = Stroke(width = 5f * s),
    )
    val seg = (w - 12f) / DigiviceEngine.MAX_GAUGE
    for (i in 0 until DigiviceEngine.MAX_GAUGE) {
        drawRect(
            color = if (i < ui.trainGauge) PixelArt.INK else PixelArt.INK.copy(alpha = 0.18f),
            topLeft = Offset(lcdX + (x + 6f + i * seg) * s, lcdY + (y + 6f) * s),
            size = Size((seg - 4f) * s, (h - 12f) * s),
        )
    }
}

private fun DrawScope.drawWall(s: Float, lcdX: Float, lcdY: Float) {
    val x = 410f
    val y = 250f
    val bw = 64f
    val bh = 58f
    for (r in 0 until 4) {
        for (c in 0 until 2) {
            drawRect(
                color = PixelArt.INK,
                topLeft = Offset(lcdX + (x + c * bw) * s, lcdY + (y + r * bh) * s),
                size = Size((bw - 6f) * s, (bh - 6f) * s),
                style = Stroke(width = 3f * s),
            )
        }
    }
}

private fun DrawScope.drawFireball(s: Float, lcdX: Float, lcdY: Float) {
    drawCircle(
        color = PixelArt.INK,
        radius = 18f * s,
        center = Offset(lcdX + 292f * s, lcdY + 300f * s),
    )
    drawCircle(
        color = PixelArt.INK.copy(alpha = 0.5f),
        radius = 10f * s,
        center = Offset(lcdX + 330f * s, lcdY + 330f * s),
    )
}

private fun DrawScope.drawClockText(ui: UiState, s: Float, lcdX: Float, lcdY: Float) {
    val text = ui.clockText
    val maxWidth = 460f
    val scale = min(26f, maxWidth / PixelFont.width(text)) * s
    val textW = PixelFont.width(text) * scale
    drawPixelText(
        text = text,
        x = lcdX + (LCD_W * s - textW) / 2f,
        y = lcdY + 200f * s,
        scale = scale,
        color = PixelArt.INK,
    )
    drawPixelText(
        text = "CLOCK",
        x = lcdX + 30f * s,
        y = lcdY + 480f * s,
        scale = 4.6f * s,
        color = PixelArt.INK,
    )
}

private fun DrawScope.drawMessage(message: String, s: Float, lcdX: Float, lcdY: Float) {
    drawPixelText(
        text = message,
        x = lcdX + 24f * s,
        y = lcdY + 452f * s,
        scale = 3.8f * s,
        color = PixelArt.INK,
    )
}
