package com.example.englishreader.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import com.example.englishreader.MainActivity
import com.example.englishreader.data.DailyWord
import com.example.englishreader.data.DictionaryRepository
import com.example.englishreader.data.ReaderSettings
import com.example.englishreader.data.ReaderSettingsStore
import com.example.englishreader.data.VocabularyStore
import com.example.englishreader.tts.Speaker
import com.example.englishreader.ui.DictationBall
import com.example.englishreader.ui.DictationCard
import com.example.englishreader.ui.EnglishReaderTheme
import com.example.englishreader.ui.OverlayLookup
import com.example.englishreader.ui.OverlayLookupPanel
import com.example.englishreader.ui.pickDictationQuestion
import com.example.englishreader.ui.toOverlayWordInfo
import kotlin.math.roundToInt

/**
 * 系统层悬浮默写窗：小球常驻，点击展开默写卡片，核对后可复用词典查词。
 * 所有窗口都由本服务统一增删，关闭开关或任务被移除时彻底释放。
 */
class OverlayDictationService : Service(), LifecycleOwner, SavedStateRegistryOwner {

    private class OverlayState {
        var question: DailyWord by mutableStateOf(pickDictationQuestion())
        var answer: String by mutableStateOf("")
        var revealed: Boolean by mutableStateOf(false)
        var favorited: Boolean by mutableStateOf(false)
        var lookup: OverlayLookup? by mutableStateOf(null)
        var settings: ReaderSettings by mutableStateOf(ReaderSettings())
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    private val state = OverlayState()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private lateinit var windowManager: WindowManager
    private lateinit var speaker: Speaker
    private lateinit var repository: DictionaryRepository
    private lateinit var vocabulary: VocabularyStore

    private var ballView: ComposeView? = null
    private var ballParams: WindowManager.LayoutParams? = null
    private var cardView: ComposeView? = null
    private var cardFullScreen = false

    private val ballSizePx: Int get() = dp(64)
    private val overlayType: Int
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    private val screenWidth: Int get() = resources.displayMetrics.widthPixels
    private val screenHeight: Int get() = resources.displayMetrics.heightPixels
    private val statusBar: Int
        get() = resources.getIdentifier("status_bar_height", "dimen", "android")
            .takeIf { it > 0 }
            ?.let { resources.getDimensionPixelSize(it) }
            ?: dp(24)

    override fun onCreate() {
        super.onCreate()
        startForegroundCompat()
        savedStateController.performRestore(null)
        savedStateController.performAttach()
        lifecycleRegistry.currentState = Lifecycle.State.CREATED

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        speaker = Speaker(this)
        repository = DictionaryRepository()
        vocabulary = VocabularyStore(this)
        state.settings = ReaderSettingsStore(this).load()

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        showBall()
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (ballView == null && cardView == null) showBall()
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val params = ballParams ?: return
        params.x = params.x.coerceIn(0, (screenWidth - ballSizePx).coerceAtLeast(0))
        params.y = params.y.coerceIn(0, (screenHeight - ballSizePx).coerceAtLeast(0))
        ballView?.let { windowManager.updateViewLayout(it, params) }
        if (!cardFullScreen) {
            cardView?.let { windowManager.updateViewLayout(it, cardParams(false)) }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        removeCard()
        removeBall()
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        speaker.shutdown()
        vocabulary.close()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun showBall() {
        if (ballView != null) {
            ballView?.visibility = View.VISIBLE
            return
        }
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val params = WindowManager.LayoutParams(
            ballSizePx,
            ballSizePx,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.getInt(KEY_X, screenWidth - ballSizePx - dp(8))
                .coerceIn(0, (screenWidth - ballSizePx).coerceAtLeast(0))
            y = prefs.getInt(KEY_Y, screenHeight / 3)
                .coerceIn(0, (screenHeight - ballSizePx).coerceAtLeast(0))
        }

        val view = composeView {
            DictationBall(
                onTap = { showCard() },
                onDrag = { dx, dy -> moveBall(dx, dy) },
                onDragEnd = { snapBall() },
            )
        }
        ballParams = params
        ballView = view
        windowManager.addView(view, params)
    }

    private fun removeBall() {
        ballView?.let { runCatching { windowManager.removeView(it) } }
        ballView = null
        ballParams = null
    }

    private fun moveBall(dx: Float, dy: Float) {
        val params = ballParams ?: return
        val view = ballView ?: return
        params.x = (params.x + dx).roundToInt().coerceIn(0, (screenWidth - ballSizePx).coerceAtLeast(0))
        params.y = (params.y + dy).roundToInt().coerceIn(0, (screenHeight - ballSizePx).coerceAtLeast(0))
        windowManager.updateViewLayout(view, params)
    }

    private fun snapBall() {
        val params = ballParams ?: return
        val view = ballView ?: return
        val center = params.x + ballSizePx / 2
        params.x = if (center < screenWidth / 2) dp(6) else screenWidth - ballSizePx - dp(6)
        windowManager.updateViewLayout(view, params)
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_X, params.x)
            .putInt(KEY_Y, params.y)
            .apply()
    }

    private fun showCard() {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        state.settings = ReaderSettingsStore(this).load()
        state.answer = ""
        state.revealed = false
        state.lookup = null
        state.favorited = vocabulary.contains(state.question.word)
        cardFullScreen = false
        ballView?.visibility = View.GONE
        showCardWindow()
    }

    private fun showCardWindow() {
        val view = cardView
        if (view == null) {
            val created = composeView { CardContent() }
            created.isFocusableInTouchMode = true
            created.setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    if (state.lookup != null) closeLookup() else closeCard()
                    true
                } else {
                    false
                }
            }
            cardView = created
            windowManager.addView(created, cardParams(false))
        } else {
            view.visibility = View.VISIBLE
            windowManager.updateViewLayout(view, cardParams(cardFullScreen))
        }
    }

    @Composable
    private fun CardContent() {
        val lookup = state.lookup
        if (lookup != null) {
            OverlayLookupPanel(
                lookup = lookup,
                settings = state.settings,
                repository = repository,
                speaker = speaker,
                vocabulary = vocabulary,
                onDismiss = { closeLookup() },
            )
        } else {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    DictationCard(
                        question = state.question,
                        answer = state.answer,
                        revealed = state.revealed,
                        favorited = state.favorited,
                        onAnswerChange = { state.answer = it },
                        onReveal = { state.revealed = true },
                        onToggleFavorite = { toggleFavorite() },
                        onWordClick = { openLookup() },
                        onClose = { closeCard() },
                    )
                }
            }
        }
    }

    private fun openLookup() {
        state.lookup = OverlayLookup(state.question.word, state.question.example)
        cardFullScreen = true
        cardView?.let { windowManager.updateViewLayout(it, cardParams(true)) }
    }

    private fun closeLookup() {
        state.lookup = null
        cardFullScreen = false
        state.favorited = vocabulary.contains(state.question.word)
        cardView?.let { windowManager.updateViewLayout(it, cardParams(false)) }
    }

    private fun toggleFavorite() {
        val key = state.question.word.lowercase()
        if (vocabulary.contains(key)) {
            vocabulary.remove(key)
            state.favorited = false
        } else {
            vocabulary.save(state.question.toOverlayWordInfo())
            state.favorited = true
        }
    }

    private fun closeCard() {
        removeCard()
        state.lookup = null
        cardFullScreen = false
        state.question = pickDictationQuestion(state.question.word)
        state.answer = ""
        state.revealed = false
        state.favorited = vocabulary.contains(state.question.word)
        showBall()
    }

    private fun removeCard() {
        cardView?.let {
            getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(it.windowToken, 0)
            runCatching { windowManager.removeView(it) }
        }
        cardView = null
    }

    private fun cardParams(fullScreen: Boolean): WindowManager.LayoutParams {
        val flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            if (fullScreen) WindowManager.LayoutParams.MATCH_PARENT else WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = if (fullScreen) 0 else statusBar + dp(8)
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
    }

    private fun composeView(content: @Composable () -> Unit): ComposeView =
        ComposeView(this).apply {
            OverlayViewOwners.attach(this, this@OverlayDictationService, this@OverlayDictationService)
            setContent {
                EnglishReaderTheme { content() }
            }
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private fun startForegroundCompat() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "悬浮默写", NotificationManager.IMPORTANCE_LOW),
            )
        }
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle("悬浮默写已开启")
            .setContentText("可拖动小球，点开看中文默写英文")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "floating_dictation"
        private const val NOTIFICATION_ID = 1201
        private const val PREFS = "overlay_dictation"
        private const val KEY_X = "ball_x"
        private const val KEY_Y = "ball_y"

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, OverlayDictationService::class.java),
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayDictationService::class.java))
        }
    }
}
