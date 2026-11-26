package dev.fontlab;

import android.content.Context;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** One catalog supplies routes, search and the explanation attached to every tool. */
final class ToolCatalog {
  record Category(String id,int title,int summary,int icon,int hue) {}
  record Tool(String id,String category,int title,int summary,int what,int how,int needs,int restore,int icon,int hue) {}
  static final List<Category> CATEGORIES=List.of(
      new Category("fonts",R.string.catalog_category_fonts_title,R.string.catalog_category_fonts_summary,R.drawable.vf_rounded_format_size_24,270),
      new Category("themes",R.string.catalog_category_themes_title,R.string.catalog_category_themes_summary,R.drawable.vf_rounded_palette_24,95),
      new Category("icons",R.string.catalog_category_icons_title,R.string.catalog_category_icons_summary,R.drawable.vf_rounded_grid_view_24,40),
      new Category("system",R.string.catalog_category_system_title,R.string.catalog_category_system_summary,R.drawable.vf_rounded_shield_24,190),
      new Category("support",R.string.catalog_category_support_title,R.string.catalog_category_support_summary,R.drawable.vf_rounded_help_24,320));
  static final List<Tool> TOOLS=List.of(
      new Tool("fonts","fonts",
          R.string.catalog_fonts_title, R.string.catalog_fonts_summary,
          R.string.catalog_fonts_what, R.string.catalog_fonts_how,
          R.string.catalog_fonts_needs, R.string.catalog_fonts_restore,
          R.drawable.vf_rounded_format_size_24,270),
      new Tool("themes","themes",
          R.string.catalog_themes_title, R.string.catalog_themes_summary,
          R.string.catalog_themes_what, R.string.catalog_themes_how,
          R.string.catalog_themes_needs, R.string.catalog_themes_restore,
          R.drawable.vf_rounded_palette_24,95),
      new Tool("components","themes",
          R.string.catalog_components_title, R.string.catalog_components_summary,
          R.string.catalog_components_what, R.string.catalog_components_how,
          R.string.catalog_components_needs, R.string.catalog_components_restore,
          R.drawable.vf_rounded_wallpaper_24,185),
      new Tool("icons","icons",
          R.string.catalog_icons_title, R.string.catalog_icons_summary,
          R.string.catalog_icons_what, R.string.catalog_icons_how,
          R.string.catalog_icons_needs, R.string.catalog_icons_restore,
          R.drawable.vf_rounded_grid_view_24,40),
      new Tool("icon_packs","icons",
          R.string.catalog_icon_packs_title, R.string.catalog_icon_packs_summary,
          R.string.catalog_icon_packs_what, R.string.catalog_icon_packs_how,
          R.string.catalog_icon_packs_needs, R.string.catalog_icon_packs_restore,
          R.drawable.vf_rounded_brush_24,15),
      new Tool("connection","system",
          R.string.catalog_connection_title, R.string.catalog_connection_summary,
          R.string.catalog_connection_what, R.string.catalog_connection_how,
          R.string.catalog_connection_needs, R.string.catalog_connection_restore,
          R.drawable.vf_rounded_phone_android_24,190),
      new Tool("recovery","system",
          R.string.catalog_recovery_title, R.string.catalog_recovery_summary,
          R.string.catalog_recovery_what, R.string.catalog_recovery_how,
          R.string.catalog_recovery_needs, R.string.catalog_recovery_restore,
          R.drawable.vf_rounded_shield_24,155),
      new Tool("support","support",
          R.string.catalog_support_title, R.string.catalog_support_summary,
          R.string.catalog_support_what, R.string.catalog_support_how,
          R.string.catalog_support_needs, R.string.catalog_support_restore,
          R.drawable.vf_rounded_help_24,320),
      new Tool("about","support",
          R.string.catalog_about_title, R.string.catalog_about_summary,
          R.string.catalog_about_what, R.string.catalog_about_how,
          R.string.catalog_about_needs, R.string.catalog_about_restore,
          R.drawable.vf_rounded_info_24,220));
  static Tool tool(String id){return TOOLS.stream().filter(t->t.id().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown tool"));}
  static Category category(String id){return CATEGORIES.stream().filter(c->c.id().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown category"));}
  private static final Pattern MARKS=Pattern.compile("\\p{M}+");

  static List<Tool> search(Context context,String query) {
    String[] words=searchable(query.trim()).split("\\s+");
    return TOOLS.stream().filter(tool->{
      String text=searchable(String.join(" ",
          context.getString(tool.title()),context.getString(tool.summary()),
          context.getString(tool.what()),context.getString(category(tool.category()).title())));
      for(String word:words)if(!text.contains(word))return false;
      return true;
    }).collect(Collectors.toList());
  }

  private static String searchable(String value) {
    String decomposed=Normalizer.normalize(value.toLowerCase(Locale.ROOT),Normalizer.Form.NFD);
    return MARKS.matcher(decomposed).replaceAll("").replace('đ','d');
  }
}
