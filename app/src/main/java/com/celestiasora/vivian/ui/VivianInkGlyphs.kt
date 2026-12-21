package com.celestiasora.vivian.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

// Vivian Ink: original 24-unit silhouettes. Keep strokes optically light, terminal caps
// round, and the state change legible in one colour. SVG contours also scale on tablets.
private const val speech = "M12.2 3.3C17.5 3.3 21 6.35 21 11.45C21 16.2 17.55 19.6 12.65 19.6H9.55L5 21.15L5.7 17.25C3.95 15.65 3 13.85 3 11.45C3 6.4 6.65 3.3 12.2 3.3Z"
private const val heart = "M12.05 15.55C11.2 14.95 7.45 12.75 7.45 10.35C7.45 8.15 10.12 7.35 12.05 9.55C13.92 7.35 16.55 8.15 16.55 10.35C16.55 12.65 13.05 14.95 12.05 15.55Z"
private const val glyphTiles = "M4.25 3.8H8.85Q10.05 3.8 10.05 5V9.2Q10.05 10.4 8.85 10.4H4.25Q3.05 10.4 3.05 9.2V5Q3.05 3.8 4.25 3.8Z M16.3 3.2Q16.95 2.55 17.6 3.2L20.8 6.4Q21.45 7.05 20.8 7.7L17.6 10.9Q16.95 11.55 16.3 10.9L13.1 7.7Q12.45 7.05 13.1 6.4Z M4.25 14.15H8.85Q10.05 14.15 10.05 15.35V19.65Q10.05 20.85 8.85 20.85H4.25Q3.05 20.85 3.05 19.65V15.35Q3.05 14.15 4.25 14.15Z M15 14.15H19.6Q20.8 14.15 20.8 15.35V19.65Q20.8 20.85 19.6 20.85H15Q13.8 20.85 13.8 19.65V15.35Q13.8 14.15 15 14.15Z"

internal enum class WebGlyph(
    internal val outline: String,
    private val solid: String = "",
    internal val selectedSilhouette: String = "",
) {
    Chat(speech + " M8 11.55H14.7", selectedSilhouette = speech + " M8.65 10.6H15Q15.95 10.6 15.95 11.55Q15.95 12.5 15 12.5H8.65Q7.7 12.5 7.7 11.55Q7.7 10.6 8.65 10.6Z"),
    Companion(speech + " " + heart, selectedSilhouette = speech + " " + heart),
    More(glyphTiles, selectedSilhouette = glyphTiles),
    Menu("M3.8 7.45H20.15 M3.8 15.7H14.3"),
    Settings("M10.3 3.15Q10.55 2.6 11.25 2.6H12.75Q13.45 2.6 13.7 3.15L14.3 4.8L16 5.8L17.8 5.55Q18.5 5.45 18.85 6.1L20.2 8.4Q20.55 9 20.1 9.6L19 11V13L20.1 14.4Q20.55 15 20.2 15.6L18.85 17.9Q18.5 18.55 17.8 18.45L16 18.2L14.3 19.2L13.7 20.85Q13.45 21.4 12.75 21.4H11.25Q10.55 21.4 10.3 20.85L9.7 19.2L8 18.2L6.2 18.45Q5.5 18.55 5.15 17.9L3.8 15.6Q3.45 15 3.9 14.4L5 13V11L3.9 9.6Q3.45 9 3.8 8.4L5.15 6.1Q5.5 5.45 6.2 5.55L8 5.8L9.7 4.8Z M15.2 12A3.2 3.2 0 1 1 8.8 12A3.2 3.2 0 1 1 15.2 12Z"),
    Back("M10.55 5.55L4.25 12L10.55 18.45 M5.05 12H19.7"),
    Phone("M5.3 3.45L7 3.15Q7.9 3 8.3 3.95L9.85 7.65Q10.15 8.35 9.6 9L8.3 10.55C9.6 13.15 10.95 14.5 13.55 15.8L15.1 14.5Q15.75 13.95 16.45 14.25L20.05 15.8Q21 16.2 20.85 17.1L20.55 18.8Q20.05 21.15 17.45 20.8C10.4 19.75 4.25 13.6 3.2 6.55Q2.85 3.95 5.3 3.45Z"),
    Search("M16.75 10.3A6.7 6.7 0 1 1 3.35 10.3A6.7 6.7 0 1 1 16.75 10.3Z M15.15 15.4L20.65 20.9"),
    Close("M6.2 6.2L17.8 17.8 M17.8 6.2L6.2 17.8"),
    Pin("M8.8 4.45H16.2 M10 4.75L9.4 10.45L6.35 13.1Q5.7 13.75 6.45 14.1L16.45 16.25Q17.25 16.4 17 15.55L15.15 11.25L15.8 4.75 M11.55 15.4L10.3 20.95"),
    History("M4.05 9.05C5.7 5 9.05 3.3 12.55 3.45C17.55 3.65 20.75 7.45 20.55 12.5C20.35 17.15 16.85 20.65 12.2 20.65C8.95 20.65 6.4 19.3 4.75 16.85 M3.65 4.85V9.45H8.25 M12.2 7.85V12.2L15.3 14.1"),
    Brain("M12 6.5C12 3.05 7.2 2.25 6.4 6.2C3.8 6.4 2.65 9.75 4.05 11.65C2.1 14.15 3.65 17.55 6.15 17.8C7.3 21.65 12 21.4 12 17.55Z M12 6.5C12 3.05 16.8 2.25 17.6 6.2C20.2 6.4 21.35 9.75 19.95 11.65C21.9 14.15 20.35 17.55 17.85 17.8C16.7 21.65 12 21.4 12 17.55 M7.8 8.65Q8.05 11.3 10.25 11.35 M16.85 13Q14.45 13.25 14.5 15.45"),
    Shirt("M8.1 3.75Q12 8.55 15.9 3.75L19.1 5.2L21.3 8.7L18.6 11.1L16.8 10.1V19.2Q16.8 20.45 15.55 20.45H8.45Q7.2 20.45 7.2 19.2V10.1L5.4 11.1L2.7 8.7L4.9 5.2Z"),
    Image("M6.35 3.8H17.65Q20.35 3.8 20.35 6.5V17.5Q20.35 20.2 17.65 20.2H6.35Q3.65 20.2 3.65 17.5V6.5Q3.65 3.8 6.35 3.8Z M4.25 16.85L8.25 12.9Q9.15 12 10.05 12.9L11.95 14.75L15.45 10.95Q16.3 10.05 17.25 10.95L20 13.55", solid = "M9.8 8.12A1.35 1.35 0 1 1 7.1 8.12A1.35 1.35 0 1 1 9.8 8.12Z"),
    Voice("M4.25 9.05H7L11.35 5.45Q12.15 4.85 12.15 5.85V18.15Q12.15 19.15 11.35 18.55L7 14.95H4.25Q3.15 14.95 3.15 13.85V10.15Q3.15 9.05 4.25 9.05Z M15.65 9.25Q18 12 15.65 14.75 M18.65 6.45Q23.2 12 18.65 17.55"),
    Cloud("M7.7 18.55C4.75 18.55 3.2 16.75 3.2 14.25C3.2 11.9 4.65 10.25 6.75 9.9C7.25 6.85 9.5 5.15 12.25 5.15C15.55 5.15 17.6 7.3 18.1 10.3C20.1 10.75 21.15 12.15 21.15 14.35C21.15 16.85 19.5 18.55 16.85 18.55Z"),
    Tune("M3.4 7.7H6.9 M12.1 7.7H20.6 M12.05 7.7A2.55 2.55 0 1 1 6.95 7.7A2.55 2.55 0 1 1 12.05 7.7Z M3.4 16.3H12.25 M17.4 16.3H20.6 M17.4 16.3A2.55 2.55 0 1 1 12.3 16.3A2.55 2.55 0 1 1 17.4 16.3Z"),
    Plugin("M6.5 8.8H17.5V11.6C17.5 14.6 15.2 17.05 12 17.05C8.8 17.05 6.5 14.6 6.5 11.6Z M9 8.5V3.75 M15 8.5V3.75 M12 17.25V18.05Q12 20.65 9.35 20.65H7.9"),
    Chevron("M9.2 6.35L14.85 12L9.2 17.65"),
    Select("M8.45 8.75L12 5.2L15.55 8.75 M8.45 15.25L12 18.8L15.55 15.25"),
    Check("M4.2 12.15L9.35 17L19.95 6.95"),
    Refresh("M19.75 9.45C18.85 5.9 15.7 3.65 12.1 3.65C7.5 3.65 3.65 7.25 3.65 12C3.65 16.85 7.5 20.35 12.1 20.35C15.6 20.35 18.1 18.7 19.65 15.85 M20.1 4.85V9.8H15.15"),
    Plus("M4.75 12H19.25 M12 4.75V19.25"),
    ArrowUp("M6.45 10.9L12 5.15L17.55 10.9 M12 5.75V19.25"),
    Stop("", solid = "M7.6 5.05H16.4Q18.95 5.05 18.95 7.6V16.4Q18.95 18.95 16.4 18.95H7.6Q5.05 18.95 5.05 16.4V7.6Q5.05 5.05 7.6 5.05Z"),
    Mic("M8.9 6.4C8.9 2.3 15.1 2.3 15.1 6.4V11.6C15.1 15.7 8.9 15.7 8.9 11.6Z M5.8 11.55V12.25A6.2 6.2 0 0 0 18.2 12.25V11.55 M12 18.5V21.05"),
    AudioLines("M3.6 10.15V13.85 M7.8 6.5V17.5 M12 3.7V20.3 M16.2 8.1V15.9 M20.4 10.2V13.8"),
    File("M7.1 3.45H13.25L18.9 9.1V18.75Q18.9 20.55 17.1 20.55H7.1Q5.3 20.55 5.3 18.75V5.25Q5.3 3.45 7.1 3.45Z M13.25 3.75V7.7Q13.25 9.3 14.85 9.3H18.5 M8.8 14.7H14.95"),
    PhotoCamera("M5.15 7.55H7.45L8.95 5.35Q9.45 4.55 10.55 4.55H13.45Q14.55 4.55 15.05 5.35L16.55 7.55H18.85Q21 7.55 21 9.7V16.9Q21 19.25 18.65 19.25H5.35Q3 19.25 3 16.9V9.7Q3 7.55 5.15 7.55Z M15.35 13A3.35 3.35 0 1 1 8.65 13A3.35 3.35 0 1 1 15.35 13Z"),
    Camera("M5.6 6.3H13.15Q15.8 6.3 15.8 8.95V15.05Q15.8 17.7 13.15 17.7H5.6Q2.95 17.7 2.95 15.05V8.95Q2.95 6.3 5.6 6.3Z M16.05 10.2L20.15 7.75Q21 7.25 21 8.2V15.8Q21 16.75 20.15 16.25L16.05 13.8");

    internal val nodes get() = listOf(outline, solid, selectedSilhouette).filter { it.isNotEmpty() }
    internal val lines by lazy { parse(outline) }
    internal val ink by lazy { parse(solid) }
    internal val selectedInk by lazy { parse(selectedSilhouette) }
    private fun parse(data: String) = data.takeIf(String::isNotEmpty)?.let {
        PathParser().parsePathString(it).toPath().apply { fillType = PathFillType.EvenOdd }
    }
}

private val inkStroke = Stroke(1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** Artwork only: the caller owns the accessible label, hit target, and interaction. */
@Composable
internal fun WebIcon(glyph: WebGlyph, tint: Color, modifier: Modifier = Modifier.size(22.dp), selected: Boolean = false) {
    Canvas(modifier) {
        val factor = size.minDimension / 24f
        val inset = Offset((size.width - 24f * factor) / 2, (size.height - 24f * factor) / 2)
        withTransform({
            translate(inset.x, inset.y)
            scale(factor, factor, pivot = Offset.Zero)
        }) {
            val active = if (selected) glyph.selectedInk else null
            if (active != null) drawPath(active, tint)
            else {
                glyph.lines?.let { drawPath(it, tint, style = inkStroke) }
                glyph.ink?.let { drawPath(it, tint) }
            }
        }
    }
}
