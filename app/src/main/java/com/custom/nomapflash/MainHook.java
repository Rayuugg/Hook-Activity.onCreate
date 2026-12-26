package com.custom.nomapflash;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.SurfaceView;
import android.view.View;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    // 采用与高德/百度地图底图一致的柔和米灰色，消除突兀的纯白刺眼感
    private static final int MAP_BASE_COLOR = Color.parseColor("#F2F1ED");
    // 吞掉地图引擎初始化纯白第一帧的时间窗口（毫秒）
    private static final long WHITE_FRAME_MASK_MS = 240L;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if ("android".equals(lpparam.packageName) || "com.android.systemui".equals(lpparam.packageName)) {
            return;
        }

        // 1. 消除打开订单瞬间的 Window 灰屏底色跳变
        XposedHelpers.findAndHookMethod(Activity.class, "onCreate", Bundle.class, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                Activity activity = (Activity) param.thisObject;
                if (activity.getWindow() != null) {
                    activity.getWindow().setBackgroundDrawable(new ColorDrawable(MAP_BASE_COLOR));
                    View decor = activity.getWindow().getDecorView();
                    if (decor != null) {
                        decor.setBackgroundColor(MAP_BASE_COLOR);
                    }
                }
            }
        });

        // 2. 拦截 SurfaceView 地图容器初始化瞬间的纯白帧穿透
        XposedBridge.hookAllConstructors(SurfaceView.class, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                final SurfaceView sv = (SurfaceView) param.thisObject;
                sv.setAlpha(0f);
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    if (sv.isAttachedToWindow()) {
                        sv.setAlpha(1f);
                    }
                }, WHITE_FRAME_MASK_MS);
            }
        });
    }
}
