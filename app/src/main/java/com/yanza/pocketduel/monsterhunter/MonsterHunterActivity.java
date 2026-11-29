package com.yanza.pocketduel.monsterhunter;

import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.Window;
import android.view.WindowManager;

/** Native Android entry point for the Monster Hunter rebuild. No touch controls. */
public final class MonsterHunterActivity extends Activity {
    private MonsterHunterEngine engine;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        engine = new MonsterHunterEngine(this);
        setContentView(engine);
        try {
            MonsterHunterAssetCatalog catalog = new MonsterHunterAssetCatalog(getAssets());
            catalog.load();
            engine.setResourceStatus("ORIGINAL DATA LOADED: " + catalog.size() + " FILES");
        } catch (java.io.IOException error) {
            engine.setResourceStatus("RESOURCE LOAD ERROR");
        }
        engine.start();
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (engine != null && engine.onPhysicalKey(keyCode, true)) return true;
        return super.onKeyDown(keyCode, event);
    }

    @Override public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (engine != null && engine.onPhysicalKey(keyCode, false)) return true;
        return super.onKeyUp(keyCode, event);
    }

    @Override protected void onPause() {
        if (engine != null) engine.pause();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (engine != null) engine.resume();
    }

    @Override protected void onDestroy() {
        if (engine != null) engine.stop();
        super.onDestroy();
    }
}
