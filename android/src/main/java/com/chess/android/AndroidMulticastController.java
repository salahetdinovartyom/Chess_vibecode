package com.chess.android;

import android.content.Context;
import android.net.wifi.WifiManager;
import com.chess.network.MulticastController;

public class AndroidMulticastController implements MulticastController {
    private final WifiManager wifiManager;
    private WifiManager.MulticastLock multicastLock;

    public AndroidMulticastController(Context context) {
        wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
    }

    @Override
    public void acquireMulticastLock() {
        if (wifiManager != null && multicastLock == null) {
            multicastLock = wifiManager.createMulticastLock("ChessGameDiscovery");
            multicastLock.setReferenceCounted(true);
            multicastLock.acquire();
            System.out.println("Android: MulticastLock acquired");
        }
    }

    @Override
    public void releaseMulticastLock() {
        if (multicastLock != null && multicastLock.isHeld()) {
            multicastLock.release();
            multicastLock = null;
            System.out.println("Android: MulticastLock released");
        }
    }
}
