package com.nordsheets.stage4.ui.theme

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateBottomPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Нижний инсет системной навигации (жест-бар / кнопки), измеренный по окну Activity.
 *
 * Почему не `Modifier.navigationBarsPadding()`:
 * - внутри `Scaffold` Compose «съедает» системные инсеты — они уже учтены в `innerPadding`,
 *   поэтому в докбаре главного экрана `navigationBarsPadding()` возвращает `0`;
 * - во full-screen `Dialog` (`decorFitsSystemWindows = false`) окно диалога не сообщает
 *   нижний инсет вообще, из-за чего футер с кнопками («Тест MIDI» / «Сохранить») уезжал
 *   за нижнюю границу экрана (OnePlus 15, жест-навигация).
 *
 * `WindowManager.currentWindowMetrics` у Activity-контекста (он же контекст диалога)
 * отдаёт инсеты именно окна Activity, поэтому значение корректно и на главном экране,
 * и внутри диалогов. На Android 8–10 (до API 30) остаётся штатный путь через Compose.
 */
@Composable
fun rememberScreenBottomInset(): Dp {
    val context = LocalContext.current
    val density = LocalDensity.current
    val composeInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return remember(context, density, composeInset) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val px = runCatching {
                context.getSystemService(WindowManager::class.java)
                    ?.currentWindowMetrics
                    ?.windowInsets
                    ?.getInsets(android.view.WindowInsets.Type.navigationBars())
                    ?.bottom
            }.getOrNull() ?: 0
            if (px > 0) with(density) { px.toDp() } else composeInset
        } else {
            composeInset
        }
    }
}

/** Отступ снизу для футеров диалогов и докбара: инсет навигации, но не меньше 8 dp. */
@Composable
fun screenBottomPadding(): Dp = rememberScreenBottomInset().coerceAtLeast(8.dp)
