package com.kairo.studytracker;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "FocusNotification")
public class FocusNotificationPlugin extends Plugin {
    private static final int REQ_POST_NOTIF = 4199;

    @PluginMethod
    public void requestPermission(PluginCall call) {
        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(getContext(), Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                if (getActivity() != null) {
                    ActivityCompat.requestPermissions(
                        getActivity(),
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        REQ_POST_NOTIF
                    );
                }
            }
        }
        call.resolve();
    }

    @PluginMethod
    public void start(PluginCall call) {
        Intent intent = new Intent(getContext(), FocusTimerService.class);
        intent.setAction(FocusTimerService.ACTION_START);
        intent.putExtra("mode", call.getString("mode", "pomodoro"));
        Number rem = call.getDouble("remainingMs");
        Number elap = call.getDouble("elapsedMs");
        intent.putExtra("remainingMs", rem != null ? rem.longValue() : 25L * 60L * 1000L);
        intent.putExtra("elapsedMs", elap != null ? elap.longValue() : 0L);
        intent.putExtra("note", call.getString("note", ""));
        ContextCompat.startForegroundService(getContext(), intent);
        call.resolve();
    }

    @PluginMethod
    public void pause(PluginCall call) {
        Intent intent = new Intent(getContext(), FocusTimerService.class);
        intent.setAction(FocusTimerService.ACTION_PAUSE);
        intent.putExtra("mode", call.getString("mode", "pomodoro"));
        intent.putExtra("formatted", call.getString("formatted", ""));
        getContext().startService(intent);
        call.resolve();
    }

    @PluginMethod
    public void stop(PluginCall call) {
        Intent intent = new Intent(getContext(), FocusTimerService.class);
        intent.setAction(FocusTimerService.ACTION_STOP);
        getContext().startService(intent);
        call.resolve();
    }

    @PluginMethod
    public void complete(PluginCall call) {
        Intent intent = new Intent(getContext(), FocusTimerService.class);
        intent.setAction(FocusTimerService.ACTION_COMPLETE);
        intent.putExtra("title", call.getString("title", "Focus Session Complete"));
        intent.putExtra("body", call.getString("body", "Recorded to today's Kairo graph."));
        getContext().startService(intent);
        call.resolve();
    }
}
