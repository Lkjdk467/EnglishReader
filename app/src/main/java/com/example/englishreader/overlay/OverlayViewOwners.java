package com.example.englishreader.overlay;

import android.view.View;

import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewTreeLifecycleOwner;
import androidx.savedstate.SavedStateRegistryOwner;
import androidx.savedstate.ViewTreeSavedStateRegistryOwner;

/**
 * ComposeView 不在 Activity 里时必须手动挂上生命周期与状态保存宿主。
 * 对应的 Kotlin 静态入口被标记隐藏，只能从 Java 调用。
 */
final class OverlayViewOwners {
    private OverlayViewOwners() {
    }

    static void attach(View view, LifecycleOwner lifecycleOwner, SavedStateRegistryOwner savedStateOwner) {
        ViewTreeLifecycleOwner.set(view, lifecycleOwner);
        ViewTreeSavedStateRegistryOwner.set(view, savedStateOwner);
    }
}
