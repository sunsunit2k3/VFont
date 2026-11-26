package dev.fontlab;

import android.content.Context;
import android.content.res.AssetManager;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;

enum FontCatalog {
  HONOR(R.string.font_catalog_honor, "honor", 31, "HONORSans-Regular.ttf"),
  HARMONY(R.string.font_catalog_harmony, "harmony", 32, "HarmonyOS_Sans_Regular.ttf"),
  SAMSUNG(R.string.font_catalog_samsung, "samsung", 33, "SamsungOne-400.woff"),
  GOOGLE(R.string.font_catalog_google, "google", 34, "GoogleSans.ttf");

  private static final String ASSET_DIRECTORY = "fonts";

  final int name;
  final int pickerRequest;
  private final String id;
  private final String assetFile;

  FontCatalog(int name, String id, int pickerRequest, String assetFile) {
    this.name = name;
    this.id = id;
    this.pickerRequest = pickerRequest;
    this.assetFile = assetFile;
  }

  static FontCatalog forPicker(int request) {
    for (FontCatalog font : values()) {
      if (font.pickerRequest == request) return font;
    }
    return null;
  }

  static List<String> bundledFiles(AssetManager assets) {
    try {
      String[] files = assets.list(ASSET_DIRECTORY);
      return files == null ? List.of() : List.of(files);
    } catch (IOException ignored) {
      return List.of();
    }
  }

  boolean isBundled(List<String> files) {
    return files.contains(assetFile);
  }

  String assetPath() {
    return ASSET_DIRECTORY + "/" + assetFile;
  }

  File savedFont(Context context) {
    return new File(context.getFilesDir(), "font-catalog-" + id + ".ttf");
  }

  void save(Context context, File prepared) throws IOException {
    File temporary = File.createTempFile("prepared-font-", ".tmp", context.getCacheDir());
    try {
      Files.copy(prepared.toPath(), temporary.toPath(), StandardCopyOption.REPLACE_EXISTING);
      Files.move(temporary.toPath(), savedFont(context).toPath(),
          StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } finally {
      temporary.delete();
    }
  }
}
