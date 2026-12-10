package io.lanzao.artemisaudiofix;

import java.util.concurrent.atomic.AtomicBoolean;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Remaps {@code AudioAttributes.USAGE_GAME} (14) to {@code USAGE_MEDIA} (1) in scoped apps.
 *
 * <p>On devices using MediaTek's software-encoded A2DP HAL where
 * {@code AudioAttributes.USAGE_GAME} triggers a low-latency session reconfiguration
 * ({@code endSession} -> {@code BTA_AvReconfig} -> {@code startSession}), the HAL proxy may
 * become stuck in {@code DISABLED} state and silently drop all Bluetooth audio until the
 * headset reconnects. Remapping {@code USAGE_GAME} to {@code USAGE_MEDIA} avoids triggering
 * that reconfiguration path.
 */
public class MainHook implements IXposedHookLoadPackage {
    private static final String TAG = "ArtemisAudioFix";
    private static final int USAGE_MEDIA = 1;
    private static final int USAGE_GAME = 14;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        final String packageName = lpparam.packageName;
        final AtomicBoolean loggedRemap = new AtomicBoolean(false);

        try {
            XposedHelpers.findAndHookMethod(
                    "android.media.AudioAttributes$Builder",
                    lpparam.classLoader,
                    "setUsage",
                    int.class,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (param.args == null || param.args.length == 0) {
                                return;
                            }
                            Object arg0 = param.args[0];
                            if (arg0 instanceof Integer && ((Integer) arg0) == USAGE_GAME) {
                                param.args[0] = USAGE_MEDIA;
                                if (loggedRemap.compareAndSet(false, true)) {
                                    XposedBridge.log(TAG + ": remapped USAGE_GAME (14) -> USAGE_MEDIA (1) in " + packageName);
                                }
                            }
                        }
                    }
            );
            XposedBridge.log(TAG + ": hooked AudioAttributes$Builder.setUsage in " + packageName);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": failed to hook AudioAttributes$Builder.setUsage in " + packageName);
            XposedBridge.log(t);
        }
    }
}
