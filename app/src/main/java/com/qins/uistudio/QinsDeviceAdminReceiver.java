package com.qins.uistudio;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/**
 * Minimal API-19 DeviceAdminReceiver (force-lock policy only) enabling 0ms instant screen-off
 * when pressing the Red Hang-Up key on the QINS Home screen.
 */
public class QinsDeviceAdminReceiver extends DeviceAdminReceiver {
    @Override
    public void onEnabled(Context context, Intent intent) {
        Toast.makeText(context, "כיבוי מסך מיידי במקש ניתוק הופעל ✓", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDisabled(Context context, Intent intent) {
        Toast.makeText(context, "כיבוי מסך מהיר עבר למצב אוטומטי רגיל", Toast.LENGTH_SHORT).show();
    }
}
