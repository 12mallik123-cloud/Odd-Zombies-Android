package com.oddzombies.game;
import android.app.Activity;
import android.os.Bundle;
import android.view.View;
public class MainActivity extends Activity {
 @Override public void onCreate(Bundle b){super.onCreate(b); getWindow().addFlags(128); getWindow().getDecorView().setSystemUiVisibility(5894|1024|512); setContentView(new ZombieGameView(this));}
 @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f); if(f)getWindow().getDecorView().setSystemUiVisibility(5894|1024|512);}
}
