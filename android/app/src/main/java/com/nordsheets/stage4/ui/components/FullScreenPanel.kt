package com.nordsheets.stage4.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.remember
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Полноэкранная панель редактора/настроек, которая живёт **в окне Activity**, а не в отдельном
 * окне `Dialog`.
 *
 * Почему не `Dialog`:
 * - окно `Dialog` с `decorFitsSystemWindows = false` на части устройств (OnePlus 15) не отдаёт
 *   в Compose системные инсеты, поэтому `statusBarsPadding()` / `navigationBarsPadding()` /
 *   `imePadding()` внутри такого окна возвращали `0` и кнопки футера («Тест MIDI»,
 *   «Сохранить») уезжали под жест-бар;
 * - из-за этого раньше приходилось вручную вытаскивать инсет из `WindowManager.currentWindowMetrics`
 *   (`screenBottomPadding()`), что давало устаревшее/заниженное значение и всё равно резало кнопки.
 *
 * Здесь панель — обычный сосед `Scaffold` в корневой композиции (`Box`): окно одно (окно
 * Activity, edge-to-edge через `enableEdgeToEdge()`), поэтому все [WindowInsets] приходят
 * корректно и реактивно. Панели применяют инсеты декларативно одним модификатором —
 * `Modifier.windowInsetsPadding(WindowInsets.safeDrawing)` (статус-бар + cutout + жест-бар + IME),
 * без ручной подгонки и магических отступов.
 *
 * `pointerInput` на контейнере гасит тапы по пустым местам панели, чтобы они не «проваливались»
 * в список песен под ней (дети панели получают события первыми и работают как обычно).
 * Системная кнопка «Назад» закрывает панель через [BackHandler] — как это делало окно `Dialog`.
 */
@Composable
fun FullScreenPanel(
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    BackHandler(enabled = true, onBack = onBack)
    // Плавное появление: лёгкий подъём снизу + fade.
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visibleState,
        enter = fadeIn() + slideInVertically { it / 14 }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { } }
        ) {
            content()
        }
    }
}

