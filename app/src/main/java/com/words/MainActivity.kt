package com.words

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.OnBackInvokedDefaultInput
import androidx.navigationevent.setViewTreeNavigationEventDispatcherOwner
import com.words.ui.WordsAppRoot

/**
 * 唯一 Activity：承载 Compose 导航框架。
 *
 * MIUIX 的 OverlayBottomSheet / OverlayDialog 内部使用 NavigationBackHandler，
 * 它依赖 LocalNavigationEventDispatcherOwner（androidx.activity 1.9.0 尚未自动集成）。
 * 这里手动在窗口视图树挂一个 NavigationEventDispatcherOwner，并把系统返回事件接进来：
 * - 有启用的 handler（如弹窗打开时）→ 弹窗先消费返回手势，可关闭自身
 * - 无弹窗时输入自动注销，返回手势回到 onBackPressedDispatcher（预见式返回正常）
 */
class MainActivity : ComponentActivity() {

    private val navigationEventDispatcher = NavigationEventDispatcher()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // 挂到窗口视图树根，WindowNavigationEventScope / LocalNavigationEventDispatcherOwner 可解析
        window.decorView.setViewTreeNavigationEventDispatcherOwner(
            object : NavigationEventDispatcherOwner {
                override val navigationEventDispatcher = this@MainActivity.navigationEventDispatcher
            }
        )
        // 把系统返回手势流进 dispatcher（弹窗启用时自动注册，关闭时自动注销）
        navigationEventDispatcher.addInput(
            OnBackInvokedDefaultInput(window.onBackInvokedDispatcher)
        )

        setContent {
            WordsAppRoot()
        }
    }

    override fun onDestroy() {
        navigationEventDispatcher.dispose()
        super.onDestroy()
    }
}
