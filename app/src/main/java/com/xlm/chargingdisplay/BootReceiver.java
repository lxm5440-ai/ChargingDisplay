package com.xlm.chargingdisplay;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 开机/应用更新后拉起监听服务（BOOT_COMPLETED 是隐式广播豁免项，manifest 可收）。 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        WatchService.start(ctx, true);
    }
}
