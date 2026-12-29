package com.noobnuby.sink.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

internal val CheckIcon = lineIcon("Check") {
    moveTo(5f, 12.5f)
    lineTo(10f, 17.5f)
    lineTo(19.5f, 7f)
}

internal val UndoIcon = lineIcon("Undo") {
    moveTo(8.5f, 5f)
    lineTo(4.5f, 9f)
    lineTo(8.5f, 13f)
    moveTo(4.5f, 9f)
    horizontalLineTo(14.5f)
    arcToRelative(4.75f, 4.75f, 0f, false, true, 0f, 9.5f)
    horizontalLineTo(8f)
}

internal val BackIcon = lineIcon("Back", autoMirror = true) {
    moveTo(11f, 5f)
    lineTo(4f, 12f)
    lineTo(11f, 19f)
    moveTo(4f, 12f)
    horizontalLineTo(20f)
}

private fun lineIcon(name: String, autoMirror: Boolean = false, draw: PathBuilder.() -> Unit) =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = autoMirror).path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = draw,
    ).build()
