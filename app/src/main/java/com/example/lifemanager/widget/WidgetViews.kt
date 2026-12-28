package com.example.lifemanager.widget

import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.widget.RemoteViews
import com.example.lifemanager.R
import com.example.lifemanager.domain.model.HabitForest
import com.example.lifemanager.domain.model.TreeSpecies
import java.time.YearMonth

// A launcher can reapply actions to an existing view. Explicitly clear every sensitive property.
internal fun clearedWidgetView(context: Context) = RemoteViews(context.packageName, R.layout.daybud_widget).apply {
    setTextViewText(R.id.widget_title, context.getString(R.string.app_name))
    setTextViewText(R.id.widget_body, "数据更新中，请打开日子芽查看")
    setContentDescription(R.id.widget_root, "日子芽，数据更新中")
    setViewVisibility(R.id.widget_illustration, View.GONE)
    setImageViewBitmap(R.id.widget_illustration, null)
}

internal fun widgetView(context: Context, card: WidgetCard): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.daybud_widget)
    views.setTextViewText(R.id.widget_title, card.title)
    views.setTextViewText(R.id.widget_body, card.body)
    val graphic = when (card.kind) {
        WidgetKind.MONTH -> monthImage(card)
        WidgetKind.FOREST -> card.forest?.let(::forestImage)
        else -> null
    }
    views.setViewVisibility(R.id.widget_illustration, if (graphic == null) View.GONE else View.VISIBLE)
    if (graphic != null) views.setImageViewBitmap(R.id.widget_illustration, graphic)
    val dates = if (card.kind == WidgetKind.MONTH && card.marked.isNotEmpty())
        "，安排日期 " + card.marked.sorted().joinToString("、") { it.dayOfMonth.toString() } else ""
    views.setContentDescription(R.id.widget_root, "${card.title}，${card.body}$dates，打开日子芽")
    // A home-screen snapshot never carries an old row ID, a write action or a data generation.
    val open = checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
    views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, 0, open,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
    return views
}

private fun monthImage(card: WidgetCard): Bitmap {
    val month = YearMonth.from(card.day)
    val first = month.atDay(1).dayOfWeek.value % 7
    val rows = (first + month.lengthOfMonth() + 6) / 7
    val image = Bitmap.createBitmap(560, (rows + 1) * 52, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(image)
    val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 31f; textAlign = Paint.Align.CENTER }
    val green = Color.rgb(23, 108, 81)
    ink.color = green
    "日一二三四五六".forEachIndexed { index, ch -> canvas.drawText(ch.toString(), index * 80f + 40, 36f, ink) }
    for (day in 1..month.lengthOfMonth()) {
        val cell = first + day - 1
        val date = month.atDay(day)
        val x = cell % 7 * 80f + 40
        val y = (1 + cell / 7) * 52f + 24
        if (date == card.day) {
            ink.color = green
            canvas.drawCircle(x, y, 25f, ink)
        }
        ink.color = if (date == card.day) Color.WHITE else Color.rgb(31, 62, 51)
        canvas.drawText(day.toString(), x, y + 9f, ink)
        if (date in card.marked) canvas.drawCircle(x, y + 17f, 4f, ink)
    }
    return image
}

private fun forestImage(forest: HabitForest): Bitmap {
    val image = Bitmap.createBitmap(560, 156, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(image)
    val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    ink.color = Color.rgb(204, 228, 205)
    canvas.drawOval(0f, 89f, 560f, 156f, ink)
    ink.color = Color.rgb(253, 194, 101)
    canvas.drawCircle(480f, 31f, 24f, ink)
    val trees = forest.trees.takeLast(8)
    trees.forEachIndexed { index, tree ->
        val x = 280f + (index - (trees.size - 1) / 2f) * 66f
        val y = if (index % 2 == 0) 122f else 140f
        val size = 16f + tree.wateringCount.coerceIn(0, 20) * 1.15f
        ink.color = Color.rgb(114, 78, 52)
        canvas.drawRoundRect(x - 5, y - size * 1.6f, x + 5, y, 4f, 4f, ink)
        ink.color = when (tree.species) {
            TreeSpecies.CHERRY -> Color.rgb(219, 141, 147)
            TreeSpecies.MAPLE -> Color.rgb(204, 103, 50)
            TreeSpecies.GINKGO -> Color.rgb(210, 161, 45)
            TreeSpecies.PINE -> Color.rgb(34, 109, 91)
            else -> Color.rgb(86, 143, 72)
        }
        canvas.drawCircle(x, y - size * 1.85f, size, ink)
        canvas.drawCircle(x, y - size * 2.25f, size * .82f, ink)
    }
    return image
}
