package dev.fontlab;

import android.app.Activity;
import android.content.Context;

abstract class LocalizedActivity extends Activity {
  @Override protected void attachBaseContext(Context base) {
    super.attachBaseContext(AppLanguage.context(base));
  }
}
