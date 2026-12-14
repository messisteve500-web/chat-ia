package com.chatia.overlay;

import android.content.Intent;
import android.os.Build;
import org.apache.cordova.*;
import org.json.JSONArray;

public class OverlayPlugin extends CordovaPlugin {
    @Override
    public boolean execute(String action, JSONArray args, CallbackContext cb) {
        if (!action.equals("show") && !action.equals("hide")) {
            return false;
        }

        Intent intent = new Intent(
            cordova.getActivity(),
            OverlayService.class
        );
        intent.setAction(action);

        if (Build.VERSION.SDK_INT >= 26) {
            cordova.getActivity().startForegroundService(intent);
        } else {
            cordova.getActivity().startService(intent);
        }

        cb.success();
        return true;
    }
}
