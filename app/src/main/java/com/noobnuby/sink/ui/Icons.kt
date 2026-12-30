package com.noobnuby.sink.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** 안 읽은 글. 누르면 읽음이 된다. */
internal val CircleIcon = lineIcon("Circle") {
    moveTo(3f, 12f)
    arcToRelative(9f, 9f, 0f, true, true, 18f, 0f)
    arcToRelative(9f, 9f, 0f, true, true, -18f, 0f)
    close()
}

/** 읽은 글. 체크 모양은 뚫려 있어 뒤가 보인다. */
internal val CheckedCircleIcon = ImageVector.Builder("CheckedCircle", 24.dp, 24.dp, 24f, 24f).addPath(
    addPathNodes(
        "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2z" +
            "M10,17l-5,-5 1.41,-1.41L10,14.17l7.59,-7.59L19,8l-9,9z",
    ),
    fill = SolidColor(Color.Black),
).build()

internal val BackIcon = lineIcon("Back", autoMirror = true) {
    moveTo(11f, 5f)
    lineTo(4f, 12f)
    lineTo(11f, 19f)
    moveTo(4f, 12f)
    horizontalLineTo(20f)
}

internal val SettingsIcon = lineIcon("Settings") {
    moveTo(4f, 8f)
    horizontalLineTo(14f)
    arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
    arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
    moveTo(18f, 8f)
    horizontalLineTo(20f)
    moveTo(4f, 16f)
    horizontalLineTo(6f)
    arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
    arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
    moveTo(10f, 16f)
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
