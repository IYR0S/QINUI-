package com.qins.uistudio;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Restores Single-Launcher mode automatically after device reboot or APK update so the user
 * never has to re-enable anything or see a dual-launcher chooser.
 */
public class QinsBootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null) return;
        HomeModeManager.applyHomeAliasState(context);
        QinsHomeWatchService.sync(context);
    }
}
