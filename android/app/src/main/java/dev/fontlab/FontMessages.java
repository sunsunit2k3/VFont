package dev.fontlab;

import android.content.Context;
import java.util.List;

/** Maps existing font result text for display while preserving the stored and native messages. */
final class FontMessages {
  private record Detail(String prefix, int resource) {}

  private static final List<Detail> DETAILS = List.of(
      new Detail("Could not connect: ", R.string.connection_failed),
      new Detail("Device check failed: ", R.string.font_check_failed),
      new Detail("Font was not imported: ", R.string.font_import_failed),
      new Detail("Choose the font again: ", R.string.font_choose_again),
      new Detail("Could not start the operation: ", R.string.font_start_operation_failed),
      new Detail("Webfont decompression failed: ", R.string.font_webfont_decompression_failed),
      new Detail("Cannot read font: ", R.string.font_read_failed),
      new Detail("Cannot inspect current font: ", R.string.font_inspect_failed));

  private FontMessages() {}

  static String localized(Context context, String message) {
    if (message == null || !"vi".equals(AppLanguage.selected(context))) return message;
    return translate(AppLanguage.context(context), message, true);
  }

  private static String translate(Context context, String message, boolean includeDetails) {
    int resource = switch (message) {
      case "Shizuku is running. Connect to authorize VFont." -> R.string.connection_available;
      case "Shizuku stopped. Start it again to apply or restore fonts." -> R.string.connection_stopped;
      case "Shizuku access was denied permanently. Allow VFont inside the Shizuku app, then tap Connect." -> R.string.connection_denied_permanently;
      case "Shizuku access was not granted." -> R.string.connection_denied;
      case "Shizuku connection ended. Connect again." -> R.string.connection_ended;
      case "Shizuku is not installed. Install Shizuku, start it with Wireless debugging or ADB, then tap Connect." -> R.string.connection_missing;
      case "Shizuku is installed, but not running. Start Shizuku with Wireless debugging or ADB, then tap Connect." -> R.string.connection_not_running;
      case "Shizuku is running as root (UID 0). Start Shizuku with Wireless debugging or ADB (UID 2000), then reconnect." -> R.string.connection_root;
      case "Use Shizuku 13+ started with Wireless debugging or ADB (UID 2000)." -> R.string.connection_shell;
      case "Shizuku is running. Tap Connect and allow VFont when prompted." -> R.string.connection_allow;
      case "Connecting to Shizuku…" -> R.string.connection_connecting;
      case "Shizuku connected (UID 2000)." -> R.string.connection_uid;
      case "Shizuku is authorized. Tap Connect to check this phone." -> R.string.connection_authorized;
      case "Connect Shizuku to check this phone." -> R.string.connection_check_phone;
      case "Start Shizuku via Wireless debugging or ADB first, then tap Connect." -> R.string.connection_start_first;
      case "Allow VFont when Shizuku prompts for access." -> R.string.connection_grant_prompt;
      case "Shizuku did not respond in time. Restart Shizuku and tap Connect again." -> R.string.connection_timeout;
      case "Shizuku connection interrupted. Reconnecting..." -> R.string.connection_interrupted;
      case "An operation is still running. Wait for it to finish." -> R.string.font_wait_running;
      case "Wait for the current operation to finish." -> R.string.language_wait_for_operation;
      case "No system file picker was found on this device." -> R.string.font_picker_missing;
      case "Preparing font…" -> R.string.font_preparing;
      case "Could not open the chosen file" -> R.string.font_open_chosen;
      case "Choose a font smaller than 64 MiB" -> R.string.font_choose_size;
      case "Checking font format..." -> R.string.font_checking_format;
      case "Collection selection canceled." -> R.string.font_collection_canceled;
      case "Drawing native preview..." -> R.string.font_drawing_preview;
      case "Preview ready" -> R.string.font_preview_ready;
      case "Could not remove the app's selected copy. Try again." -> R.string.font_remove_failed;
      case "Selection removed" -> R.string.font_selection_removed;
      case "Android could not load this font" -> R.string.font_load_failed;
      case "Connect Shizuku first." -> R.string.font_connect_first;
      case "Choose a font first." -> R.string.font_choose_first;
      case "Checking native access..." -> R.string.operation_checking_access;
      case "Restoring system default font..." -> R.string.operation_restoring_font;
      case "Applying font..." -> R.string.operation_applying_font;
      case "Operation interrupted." -> R.string.font_operation_interrupted;
      case "Connected. Native font transport checked." -> R.string.font_native_checked;
      case "Experimental device support. Test native access before applying a font." -> R.string.font_experimental;
      case "Native font test passed." -> R.string.font_native_test_passed;
      case "Font already applied." -> R.string.font_already_applied;
      case "System default font restored." -> R.string.font_default_restored;
      case "Font applied." -> R.string.font_applied;
      case "Requires a compatible Vivo/iQOO ROM and the main user." -> R.string.font_compatibility_user;
      case "Current font changed during the read-only test. Check it before applying." -> R.string.font_current_changed_test;
      case "Current font changed during refresh; inspect it before retrying." -> R.string.font_current_changed_refresh;
      case "Current font path is not supported; no changes made." -> R.string.font_current_path;
      case "Selected file changed after preview. Choose it again." -> R.string.font_changed_after_preview;
      case "Native access verification failed. Check the connection and save a support report." -> R.string.font_native_test_failed;
      case "System components changed during the test. Check native access again" -> R.string.font_native_check_again;
      case "Invalid collection face." -> R.string.font_invalid_collection_face;
      case "Cannot open font." -> R.string.font_open_failed;
      case "Cannot open selected font." -> R.string.font_open_selection_failed;
      case "Cannot create prepared font." -> R.string.font_prepare_failed;
      case "Unsupported font. Use OpenType/TrueType, TTC/OTC, WOFF or WOFF2." -> R.string.font_unsupported;
      case "Choose a font between 12 bytes and 64 MiB (also after decompression)." -> R.string.font_invalid_size;
      case "Truncated font data." -> R.string.font_truncated;
      case "OpenType parsing failed." -> R.string.font_parse_failed;
      case "The font decoder rejected malformed input." -> R.string.font_font_decoder_rejected;
      case "Invalid font collection or face index (maximum 64 faces)." -> R.string.font_invalid_collection;
      case "Collection face was not found." -> R.string.font_collection_face_missing;
      case "The font has no glyphs." -> R.string.font_no_glyphs;
      case "The font is missing required OpenType tables." -> R.string.font_bad_tables;
      case "Invalid font table directory." -> R.string.font_invalid_table_directory;
      case "Invalid OpenType header." -> R.string.font_invalid_opentype_header;
      case "Choose a font first" -> R.string.font_choose_first;
      case "Native font changes currently require Android 14 or later. You can still export a Device Support report." -> R.string.font_requires_android_14;
      case "This ROM uses a different native font layout. No changes were made." -> R.string.font_layout_unsupported;
      case "Test native access before applying or restoring fonts on this software." -> R.string.font_test_before_changes;
      case "Native font receipt did not match the active font. Restore is available." -> R.string.font_receipt_mismatch;
      case "Native modifications require an ARM64 Vivo/iQOO phone; previews and Device Support reports remain available" -> R.string.font_requires_arm64;
      case "Requires a compatible Vivo/iQOO ROM on Android 14 or later" -> R.string.font_requires_vivo_rom;
      case "Native modifications currently require Android 14 or later; you can still export a Device Support report" -> R.string.font_requires_supported_android;
      case "Stock enabled, persistent UpSlide running as system UID 1000 is required" -> R.string.font_requires_stock_upslide;
      case "UpSlide declares a different backup agent; send a device support report" -> R.string.font_upslide_agent_unsupported;
      case "This ROM has no stock UpSlide package for the native transport" -> R.string.font_upslide_missing;
      case "This ROM's native backup protocol is unavailable or incompatible; save a support report" -> R.string.font_protocol_unsupported;
      case "Vivo's native backup service is unavailable" -> R.string.font_backup_service_missing;
      default -> 0;
    };
    if (resource != 0) return context.getString(resource);
    if (!includeDetails) return message;

    String interruptedPrefix = "Operation interrupted: ";
    String interruptedSuffix = ". Reconnect and check the current font before retrying.";
    if (message.startsWith(interruptedPrefix) && message.endsWith(interruptedSuffix)) {
      String detail = message.substring(interruptedPrefix.length(), message.length() - interruptedSuffix.length());
      return context.getString(R.string.font_operation_interrupted_detail, translate(context, detail, false));
    }
    String unavailable = "Android font bridge failed: dev.fontlab.NativeTransport$Unavailable: ";
    if (message.startsWith(unavailable)) {
      return translate(context, message.substring(unavailable.length()), false);
    }
    for (Detail detail : DETAILS) {
      if (message.startsWith(detail.prefix())) {
        String reason = message.substring(detail.prefix().length());
        return context.getString(detail.resource(), translate(context, reason, false));
      }
    }
    return message;
  }
}
