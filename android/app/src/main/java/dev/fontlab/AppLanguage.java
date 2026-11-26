package dev.fontlab;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.widget.Toast;
import java.util.Locale;

final class AppLanguage {
  private static final String ENGLISH = "en";
  private static final String VIETNAMESE = "vi";
  private static final String LANGUAGE = "language";

  private AppLanguage() {}

  private static SharedPreferences preferences(Context context) {
    return context.getSharedPreferences("vfont_settings", Context.MODE_PRIVATE);
  }

  static String selected(Context context) {
    return VIETNAMESE.equals(preferences(context).getString(LANGUAGE, ENGLISH))
        ? VIETNAMESE : ENGLISH;
  }

  static Context context(Context base) {
    Locale locale = Locale.forLanguageTag(selected(base));
    if (locale.equals(base.getResources().getConfiguration().getLocales().get(0))) return base;
    Configuration override = new Configuration();
    override.setLocale(locale);
    return base.createConfigurationContext(override);
  }

  static String selectedName(Context context) {
    return context.getString(VIETNAMESE.equals(selected(context))
        ? R.string.language_vietnamese : R.string.language_english);
  }

  static void showPicker(Activity owner) {
    String previous = selected(owner);
    Context localized = context(owner);
    CharSequence[] names = {localized.getText(R.string.language_english),
        localized.getText(R.string.language_vietnamese)};
    ToolUi.dialog(owner)
        .setTitle(localized.getText(R.string.language_title))
        .setSingleChoiceItems(names, VIETNAMESE.equals(previous) ? 1 : 0, (dialog, index) -> {
          dialog.dismiss();
          String language = index == 1 ? VIETNAMESE : ENGLISH;
          if (previous.equals(language) || owner.isFinishing() || owner.isDestroyed()) return;
          MainActivity main = MainActivity.owner();
          if (main != null && main.uiBusy()) {
            Toast.makeText(owner, R.string.language_wait_for_operation, Toast.LENGTH_SHORT).show();
            return;
          }
          preferences(owner).edit().putString(LANGUAGE, language).apply();
          if (main != null) main.onLanguageChanged();
          owner.recreate();
        })
        .show();
  }
}
