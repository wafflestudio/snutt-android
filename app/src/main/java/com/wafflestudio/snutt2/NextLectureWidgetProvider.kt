package com.wafflestudio.snutt2

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.widget.RemoteViews
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import com.wafflestudio.snutt2.data.tables.TableRepository
import com.wafflestudio.snutt2.data.user.UserRepository
import com.wafflestudio.snutt2.domain.ThemeService
import com.wafflestudio.snutt2.domain.model.LectureColor
import com.wafflestudio.snutt2.domain.model.TodayLectureSession
import com.wafflestudio.snutt2.domain.model.findCurrentOrNextSessionToday
import com.wafflestudio.snutt2.ui.theme.isDarkMode
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@AndroidEntryPoint
@ExperimentalAnimationApi
class NextLectureWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var tableRepository: TableRepository

    @Inject
    lateinit var userRepository: UserRepository

    @Inject
    lateinit var themeService: ThemeService

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val now = LocalDateTime.now()
        val target = tableRepository.currentSemesterPrimaryTable.value?.lectures?.findCurrentOrNextSessionToday(now)

        val views = createRemoteViews(context, target)
        for (appWidgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
        scheduleNextUpdate(context, target, now)

        super.onUpdate(context, appWidgetManager, appWidgetIds)
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(updatePendingIntent(context))
        super.onDisabled(context)
    }

    private fun createRemoteViews(
        context: Context,
        target: TodayLectureSession?,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_next_lecture)
        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, RootActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.layout, openAppIntent)

        val darkMode = isDarkMode(context, userRepository.themeMode.value)

        if (target == null) {
            views.setViewVisibility(R.id.lecture, View.GONE)
            views.setViewVisibility(R.id.empty, View.VISIBLE)
            views.setImageViewBitmap(R.id.empty, createCatWithHalo(context))
            views.setViewVisibility(R.id.background, View.GONE)
            return views
        }

        val (fgColor, bgColor) = resolveLectureColor(target, darkMode)
        views.setViewVisibility(R.id.lecture, View.VISIBLE)
        views.setViewVisibility(R.id.empty, View.GONE)
        views.setViewVisibility(R.id.background, View.VISIBLE)
        views.setInt(R.id.background, "setColorFilter", bgColor)

        views.setTextViewText(R.id.title, target.lecture.courseTitle)
        views.setTextColor(R.id.title, fgColor)

        val timeText = when (target) {
            is TodayLectureSession.Ongoing -> context.getString(R.string.widget_next_lecture_end_time, target.session.endTime.format(TIME_FORMATTER))
            is TodayLectureSession.Upcoming -> context.getString(R.string.widget_next_lecture_start_time, target.session.startTime.format(TIME_FORMATTER))
        }
        views.setTextViewText(R.id.time, timeText)
        views.setTextColor(R.id.time, fgColor)

        return views
    }

    private fun resolveLectureColor(target: TodayLectureSession, darkMode: Boolean): Pair<Int, Int> = when (val color = target.lecture.color) {
        is LectureColor.Custom -> color.foreground to color.background
        is LectureColor.BuiltIn -> {
            val table = tableRepository.currentSemesterPrimaryTable.value
            val palette = table?.let { runBlocking { themeService.resolveTheme(it) } }?.getColors(darkMode)
            if (palette.isNullOrEmpty()) {
                LectureColor.Custom.Default.foreground to LectureColor.Custom.Default.background
            } else {
                val entry = palette[color.colorIndex.coerceIn(palette.indices)]
                entry.foreground to entry.background
            }
        }
    }

    private fun scheduleNextUpdate(
        context: Context,
        target: TodayLectureSession?,
        now: LocalDateTime,
    ) {
        val nextUpdateAt = target?.let { now.with(it.nextChangeAt) }
            ?: LocalDate.from(now).plusDays(1).atStartOfDay()
        val triggerAtMillis = nextUpdateAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        context.getSystemService(AlarmManager::class.java)
            .setWindow(AlarmManager.RTC, triggerAtMillis, UPDATE_WINDOW_MILLIS, updatePendingIntent(context))
    }

    private fun createCatWithHalo(context: Context): Bitmap {
        val drawable = requireNotNull(ContextCompat.getDrawable(context, R.drawable.ic_cat_complete))
        val width = drawable.intrinsicWidth
        val height = drawable.intrinsicHeight
        val padding = (HALO_RADIUS_DP * context.resources.displayMetrics.density).toInt()

        val cat = createBitmap(width, height)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(Canvas(cat))

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = HALO_ALPHA
            maskFilter = BlurMaskFilter(padding.toFloat(), BlurMaskFilter.Blur.NORMAL)
        }

        return createBitmap(width + padding * 2, height + padding * 2).also { result ->
            val canvas = Canvas(result)
            canvas.drawBitmap(cat.extractAlpha(), padding.toFloat(), padding.toFloat(), haloPaint)
            canvas.drawBitmap(cat, padding.toFloat(), padding.toFloat(), null)
        }
    }

    companion object {
        private const val HALO_RADIUS_DP = 4
        private const val HALO_ALPHA = 0x99
        private const val UPDATE_WINDOW_MILLIS = 60_000L
        private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")

        private fun updateIntent(context: Context): Intent {
            val ids = AppWidgetManager.getInstance(context)
                .getAppWidgetIds(ComponentName(context, NextLectureWidgetProvider::class.java))
            return Intent(context, NextLectureWidgetProvider::class.java)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }

        private fun updatePendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            updateIntent(context),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        fun refreshWidget(context: Context) {
            context.sendBroadcast(updateIntent(context))
        }
    }
}
