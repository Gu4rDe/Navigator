package ru.navigator.shared.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import ru.navigator.shared.domain.model.GeoPoint
import ru.navigator.shared.domain.model.MapTheme
import ru.navigator.shared.map.NvMapCamera
import ru.navigator.shared.map.NvMapProjection
import ru.navigator.shared.map.NvMapScope
import ru.navigator.shared.map.NvRouteLine
import ru.navigator.shared.ui.theme.NavigatorColors
import ru.navigator.shared.ui.theme.NavigatorType

/** Дизайн-вьюпорт мобильного макета: 390×844. */
const val DESIGN_WIDTH = 390
const val DESIGN_HEIGHT = 844

/**
 * Масштабирует дизайн-координаты 390×844 под фактический размер окна/экрана
 * с сохранением пропорций (letterbox на фоне [background]).
 */
@Composable
fun DesignViewport(
    background: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize().background(background)) {
        val horizontalScale = maxWidth / DESIGN_WIDTH.dp
        val verticalScale = maxHeight / DESIGN_HEIGHT.dp
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(DESIGN_WIDTH.dp, DESIGN_HEIGHT.dp)
                .graphicsLayer {
                    scaleX = horizontalScale
                    scaleY = verticalScale
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                },
        ) {
            content()
        }
    }
}

/** Палитра демо-карты для дневного и ночного режимов. */
data class MapPalette(
    val canvas: Color,
    val water: Color,
    val block: Color,
    val park: Color,
    val road: Color,
    val roadMajor: Color,
    val label: Color,
)

fun mapPalette(theme: MapTheme): MapPalette = when (theme) {
    MapTheme.Auto, MapTheme.Day -> MapPalette(
        canvas = NavigatorColors.MapCanvas,
        water = NavigatorColors.MapWater,
        block = NavigatorColors.MapBlock,
        park = NavigatorColors.MapPark,
        road = NavigatorColors.MapRoad,
        roadMajor = NavigatorColors.MapRoadMajor,
        label = NavigatorColors.MapLabel,
    )

    MapTheme.Night -> MapPalette(
        canvas = Color(0xFF0F1A24),
        water = Color(0xFF12304A),
        block = Color(0xFF1C2A36),
        park = Color(0xFF17332A),
        road = Color(0xFF2E4152),
        roadMajor = Color(0xFF3A5064),
        label = Color(0xFF8FA3B5),
    )
}

/**
 * Canvas-фолбэк карты для iOS и для деградации при недоступности стиля.
 * Стилизованная векторная подложка
 * 390×844, маршруты и маркеры проецируются из гео-координат камерой [camera]
 * детерминированной web-меркатор проекцией ([NvMapProjection]).
 */
@Composable
fun NvCanvasMap(
    theme: MapTheme,
    camera: NvMapCamera,
    modifier: Modifier = Modifier,
    routes: List<NvRouteLine> = emptyList(),
    markers: @Composable NvMapScope.() -> Unit = {},
) {
    NvMapBase(theme = theme, modifier = modifier.testTag("canvas_map_surface")) {
        RoutePaths(routes, camera)
        CanvasMapScope(camera).markers()
    }
}

/** Маршруты фолбэка: ломаные в дизайн-координатах, спроецированные из гео. */
@Composable
private fun BoxScope.RoutePaths(routes: List<NvRouteLine>, camera: NvMapCamera) {
    Canvas(Modifier.fillMaxSize()) {
        val scale = size.width / DESIGN_WIDTH
        routes.filter { it.points.size >= 2 }.forEach { line ->
            val path = Path()
            line.points.forEachIndexed { index, point ->
                val offset = NvMapProjection.project(point, camera, DESIGN_WIDTH.toFloat(), DESIGN_HEIGHT.toFloat())
                if (index == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
            }
            line.casingColor?.let { casing ->
                drawPath(path, casing, style = Stroke(width = line.casingWidth.toPx() * scale, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            }
            drawPath(path, line.color, style = Stroke(width = line.width.toPx() * scale, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
    }
}

/** Маркеры фолбэка: контент размещается в спроецированной точке по [Alignment]. */
private class CanvasMapScope(private val camera: NvMapCamera) : NvMapScope {
    @Composable
    override fun Marker(
        point: GeoPoint,
        alignment: Alignment,
        content: @Composable () -> Unit,
    ) {
        val offset = NvMapProjection.project(point, camera, DESIGN_WIDTH.toFloat(), DESIGN_HEIGHT.toFloat())
        Box(Modifier.anchorAt(offset, alignment)) { content() }
    }
}

/** Ставит точку [anchor] (дизайн-координаты) в позицию [alignment] контента. */
private fun Modifier.anchorAt(anchor: Offset, alignment: Alignment): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(0, 0) {
        val pivot = alignment.align(
            size = IntSize.Zero,
            space = IntSize(placeable.width, placeable.height),
            layoutDirection = layoutDirection,
        )
        placeable.place(anchor.x.roundToInt() - pivot.x, anchor.y.roundToInt() - pivot.y)
    }
}

/**
 * Компонент `map-base`: стилизованный векторный слой карты 390×844 без внешних
 * тайлов. Используется только как подложка [NvCanvasMap].
 */
@Composable
@Suppress("LongMethod")
fun NvMapBase(
    modifier: Modifier = Modifier,
    theme: MapTheme = MapTheme.Day,
    overlays: @Composable BoxScope.() -> Unit = {},
) {
    val palette = mapPalette(theme)
    Box(modifier = modifier.size(DESIGN_WIDTH.dp, DESIGN_HEIGHT.dp).clipToBounds()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(palette.canvas)

            // map.water — повёрнутый прямоугольник
            rotate(24f, pivot = Offset(-140f + 110f, 430f + 450f)) {
                drawRect(palette.water, Offset(-140f, 430f), Size(220f, 900f))
            }

            // map.blocks
            val blocks = listOf(
                listOf(96f, 168f, 84f, 148f),
                listOf(216f, 168f, 84f, 148f),
                listOf(16f, 360f, 44f, 148f),
                listOf(216f, 360f, 84f, 148f),
                listOf(336f, 168f, 38f, 340f),
                listOf(96f, 736f, 84f, 92f),
                listOf(216f, 736f, 84f, 92f),
                listOf(336f, 552f, 38f, 276f),
            )
            blocks.forEach { b ->
                drawRoundRect(
                    palette.block,
                    Offset(b[0], b[1]),
                    Size(b[2], b[3]),
                    androidx.compose.ui.geometry.CornerRadius(10f),
                )
            }

            // map.park
            drawRoundRect(
                palette.park,
                Offset(216f, 552f),
                Size(84f, 148f),
                androidx.compose.ui.geometry.CornerRadius(12f),
            )

            // map.roads
            fun vRoad(x: Float, width: Float, color: Color) = drawLine(color, Offset(x, 0f), Offset(x, 844f), strokeWidth = width)

            fun hRoad(y: Float, width: Float, color: Color) = drawLine(color, Offset(0f, y), Offset(390f, y), strokeWidth = width)

            vRoad(78f, 12f, palette.roadMajor)
            vRoad(198f, 8f, palette.road)
            vRoad(318f, 12f, palette.roadMajor)
            hRoad(148f, 12f, palette.roadMajor)
            hRoad(340f, 8f, palette.road)
            hRoad(528f, 12f, palette.roadMajor)
            hRoad(712f, 8f, palette.road)
            // map.highway — диагональ
            drawLine(
                palette.roadMajor,
                Offset(-20f, 250f),
                Offset(-20f + 430f, 250f + 290f),
                strokeWidth = 16f,
            )
        }

        // map.labels
        MapLabel("ул. Пушкина", palette.label, Modifier.offset(92.dp, 128.dp))
        MapLabel("пр. Мира", palette.label, Modifier.offset(206.dp, 322.dp))
        MapLabel("наб. Речная", palette.label, Modifier.offset(24.dp, 500.dp).rotate(336f))
        BasicText(
            text = "Парк",
            style = NavigatorType.Caption.copy(fontSize = 11.sp, color = palette.label),
            modifier = Modifier.offset(222.dp, 620.dp),
        )

        overlays()
    }
}

@Composable
private fun MapLabel(text: String, color: Color, modifier: Modifier = Modifier) {
    BasicText(
        text = text,
        style = NavigatorType.Caption.copy(fontSize = 11.sp, color = color),
        modifier = modifier,
    )
}
