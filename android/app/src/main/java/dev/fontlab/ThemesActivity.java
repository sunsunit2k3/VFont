package dev.fontlab;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/** Local native themes with a persistent full-theme backup and Restore. */
public final class ThemesActivity extends LocalizedActivity {
  private static final int PICK=51;
  private final ExecutorService worker=Executors.newSingleThreadExecutor();
  private JSONObject colors,theme,fullState;
  private boolean busy,themeChanged,componentsOnly;
  private TextView status,recoveryStatus;
  private Button applyButton,restoreButton;
  private JSONArray availableParts=new JSONArray();
  private final java.util.Set<String> sourceParts=new java.util.LinkedHashSet<>();
  private final java.util.Set<String> selectedParts=new java.util.LinkedHashSet<>();
  private final java.util.Map<String,CheckBox> partChecks=new java.util.LinkedHashMap<>();
  private SquigglyProgress progress;
  private AlertDialog activeDialog;
  private LinearLayout root,content;
  private final List<View> controls=new ArrayList<>();
  private final android.os.Handler connectionHandler=new android.os.Handler(android.os.Looper.getMainLooper());
  private IFontService observedService;
  private final Runnable connectionCheck=new Runnable(){public void run(){if(!busy&&!MainActivity.operationActive()&&observedService!=MainActivity.iconsService())load();connectionHandler.postDelayed(this,750);}};
  private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
  private int color(String key){return (int)colors.optLong(key);}
  private GradientDrawable shape(String key,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color(key));d.setCornerRadius(dp(radius));return d;}
  private LinearLayout column(){LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);return layout;}
  private TextView text(String value,int size){TextView view=new TextView(this);view.setText(value);view.setTextSize(size);view.setTextColor(color("text"));return view;}
  private void add(LinearLayout parent,View child,int margin){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(margin);parent.addView(child,p);}
  private Button button(String title,boolean primary,Runnable action){
    Button view=new Button(this);view.setText(title);view.setAllCaps(false);view.setTextSize(15);view.setTypeface(null,Typeface.BOLD);view.setMinHeight(dp(52));view.setPadding(dp(16),dp(12),dp(16),dp(12));view.setStateListAnimator(null);
    view.setTextColor(color(primary?"on_primary":"on_secondary"));view.setBackground(new RippleDrawable(ColorStateList.valueOf((color("primary")&0xffffff)|0x20000000),shape(primary?"primary":"secondary",26),null));
    ToolUi.buttonStyle(view,colors,primary);view.setOnClickListener(v->action.run());ToolUi.bind(view,this,componentsOnly?"components":"themes");ToolUi.press(view);controls.add(view);return view;
  }
  @Override public void onCreate(Bundle state){
    super.onCreate(state);componentsOnly=getIntent().getBooleanExtra("components_only",false);if(state!=null)selectedParts.addAll(state.getStringArrayList("parts")==null?List.of():state.getStringArrayList("parts"));colors=MainActivity.palette(this);try{colors.put("background",ToolUi.background(colors)&0xffffffffL);}catch(Exception impossible){throw new AssertionError(impossible);}MainActivity.styleSystemBars(getWindow(),colors);
    root=column();root.setBackgroundColor(color("background"));
    root.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets safe=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());root.setPadding(dp(20)+safe.left,dp(8)+safe.top,dp(20)+safe.right,dp(12)+safe.bottom);return insets;});
    status=text(getString(R.string.appearance_loading_theme),14);status.setTextColor(color("muted"));add(root,status,12);
    status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    progress=new SquigglyProgress(this,color("primary"));root.addView(progress,new LinearLayout.LayoutParams(-1,dp(20)));progress.setVisibility(View.GONE);
    ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);content=column();scroll.addView(content);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    recoveryStatus=text(getString(R.string.appearance_checking_recovery_backup),13);recoveryStatus.setTextColor(color("muted"));add(root,recoveryStatus,8);
    LinearLayout actionRow=new LinearLayout(this);applyButton=button(getString(R.string.appearance_choose_theme),true,()->{if(theme==null)pick();else if(componentsOnly)confirmParts();else confirmFull();});applyButton.setTag("theme-primary");
    restoreButton=button(componentsOnly?getString(R.string.appearance_restore_selected):getString(R.string.appearance_restore),false,this::confirmRestore);restoreButton.setContentDescription(componentsOnly?getString(R.string.appearance_restore_selected_parts):getString(R.string.appearance_restore_previous_setup));restoreButton.setTag("theme-restore");
    LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(0,-2,1);ap.setMarginEnd(dp(8));actionRow.addView(applyButton,ap);actionRow.addView(restoreButton,new LinearLayout.LayoutParams(0,-2,1));add(root,actionRow,8);
    root.addView(ToolUi.navigation(this,colors,componentsOnly?getString(R.string.appearance_theme_components):getString(R.string.appearance_full_themes),()->{if(!busy)finish();},componentsOnly?"components":"themes"));
    setContentView(root);root.requestApplyInsets();
    if(android.os.Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,()->{if(!busy)finish();});
    load();
  }
  @Override public void onBackPressed(){if(!busy)super.onBackPressed();}
  private void submit(Runnable task,Runnable onRejected){
    try{worker.execute(task);}catch(java.util.concurrent.RejectedExecutionException rejected){if(onRejected!=null)onRejected.run();}
  }
  private void updatePrimary(){
    if(applyButton==null)return;boolean archive=false;try{archive=theme!=null&&ThemeImports.archive(this,theme.getString("id")).isFile();}catch(Exception ignored){}
    applyButton.setText(theme==null?getString(R.string.appearance_choose_theme):componentsOnly?(selectedParts.isEmpty()?getString(R.string.appearance_select_components):getString(R.string.appearance_review_selected_parts_count,selectedParts.size())):getString(R.string.appearance_apply_full_theme));
    boolean canApply=MainActivity.iconsService()!=null&&fullState!=null&&fullState.optBoolean("ok")&&fullState.optBoolean("can_apply");
    applyButton.setEnabled(!busy&&(theme==null||archive&&canApply&&(!componentsOnly||!selectedParts.isEmpty()&&sourceParts.containsAll(selectedParts))));applyButton.setAlpha(1);
    if(restoreButton!=null){
      boolean backup=fullState!=null&&fullState.optBoolean("active");
      restoreButton.setEnabled(!busy&&MainActivity.iconsService()!=null&&backup&&(!componentsOnly||!selectedParts.isEmpty()));
      String paperHint="";
      if(fullState!=null&&fullState.optBoolean("ok")&&!componentsOnly&&theme!=null&&!fullState.optBoolean("wallpaper_can_backup",true)){
        paperHint=detailMessage(R.string.appearance_wallpaper_backup_reason,fullState.optString("wallpaper_reason"));
      }else if(fullState!=null&&fullState.optBoolean("ok")&&componentsOnly){
        if(selectedParts.contains("home")&&!fullState.optBoolean("home_wallpaper_static",true))paperHint=getString(R.string.appearance_home_wallpaper_must_static);
        else if(selectedParts.contains("lockpaper")&&!fullState.optBoolean("lock_wallpaper_static",true))paperHint=getString(R.string.appearance_lock_wallpaper_must_static);
      }
      recoveryStatus.setText(busy?getString(R.string.appearance_keep_app_open):fullState==null?getString(R.string.appearance_connect_to_check_backup):!paperHint.isEmpty()?paperHint:backup?componentsOnly?getString(R.string.appearance_restore_checked_parts):getString(R.string.appearance_previous_setup_backed_up):getString(R.string.appearance_apply_creates_backup));
    }
  }
  private void setBusy(boolean value,String message){busy=value;status.setText(message);status.setVisibility(message.isEmpty()?View.GONE:View.VISIBLE);progress.progress(-1);progress.setVisibility(value?View.VISIBLE:View.GONE);for(View view:controls){view.setEnabled(!value);view.setAlpha(1);}updatePrimary();}
  private void reportProgress(String message,Float fraction){runOnUiThread(()->{if(!isDestroyed()&&busy){status.setText(message);status.setVisibility(View.VISIBLE);progress.progress(fraction);}});}
  private void load(){
    if(isDestroyed()||worker.isShutdown())return;
    observedService=MainActivity.iconsService();fullState=null;
    setBusy(true,getString(R.string.appearance_loading_theme));
    submit(()->{try{ThemeImports.cleanup(this);JSONObject current=ThemeImports.current(this);JSONArray parts=componentsOnly&&current!=null?ThemeParts.available(ThemeImports.archive(this,current.getString("id"))):new JSONArray();
      String warning="";
      if(MainActivity.iconsService()!=null&&MainActivity.beginOperation())try{fullState=FullThemeJobs.run(this,"check",null);if(!fullState.optBoolean("ok"))warning=detailMessage(R.string.appearance_theme_check_problem,fullState.optString("message"));}catch(Exception error){fullState=new JSONObject();warning=detailMessage(R.string.appearance_theme_check_problem,error.getLocalizedMessage());}finally{MainActivity.endOperation();}
      String outcome=warning;runOnUiThread(()->{if(!isDestroyed()){theme=current;availableParts=parts;refreshParts();showTheme();setBusy(false,outcome);}});
    }catch(Exception error){runOnUiThread(()->{if(!isDestroyed()){theme=null;showTheme();setBusy(false,detailMessage(R.string.appearance_theme_contents_problem,error.getLocalizedMessage()));}});}},()->setBusy(false,""));
  }
  private void showTheme(){
    content.removeAllViews();controls.clear();controls.add(applyButton);controls.add(restoreButton);partChecks.clear();
    LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);TextView name=text(componentsOnly?getString(R.string.appearance_theme_components):getString(R.string.appearance_full_themes),26);name.setTypeface(null,Typeface.BOLD);heading.addView(name,new LinearLayout.LayoutParams(0,-2,1));
    android.widget.ImageButton more=ToolUi.iconButton(this,colors,R.drawable.vf_rounded_settings_24,getString(R.string.appearance_theme_options),this::themeOptions);controls.add(more);heading.addView(more,new LinearLayout.LayoutParams(dp(48),dp(48)));add(content,heading,8);
    if(theme==null){add(content,text(componentsOnly?getString(R.string.appearance_import_components_hint):getString(R.string.appearance_import_itz_hint),16),24);if(componentsOnly)showComponents();updatePrimary();return;}
    try {
      String id=theme.getString("id");LinearLayout summary=new LinearLayout(this);summary.setGravity(Gravity.CENTER_VERTICAL);summary.setPadding(dp(16),dp(16),dp(16),dp(16));summary.setBackground(shape("surface",24));
      if(theme.optInt("previews")>0){ImageView thumbnail=previewImage(0);thumbnail.setContentDescription(getString(R.string.appearance_open_theme_previews));thumbnail.setOnClickListener(v->showPreviews());thumbnail.setFocusable(true);summary.addView(thumbnail,new LinearLayout.LayoutParams(dp(72),dp(100)));}
      LinearLayout labels=column();labels.setPadding(dp(16),0,0,0);TextView title=text(theme.getString("title"),21);title.setTypeface(null,Typeface.BOLD);labels.addView(title);TextView author=text(theme.optString("author"),13);author.setTextColor(color("muted"));labels.addView(author);
      Button change=button(getString(R.string.appearance_change_theme),false,this::pick);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(12);labels.addView(change,cp);summary.addView(labels,new LinearLayout.LayoutParams(0,-2,1));add(content,summary,16);
      if(theme.optInt("previews")>0)add(content,button(getResources().getQuantityString(R.plurals.appearance_view_theme_previews,theme.getInt("previews"),theme.getInt("previews")),false,this::showPreviews),12);
      if(componentsOnly){showComponents();}else {
        TextView label=text(getString(R.string.appearance_included_in_theme),18);label.setTypeface(null,Typeface.BOLD);add(content,label,24);JSONArray parts=theme.getJSONArray("components");List<String> names=new ArrayList<>();for(int i=0;i<parts.length();i++)names.add(archiveComponentLabel(parts.getString(i)));add(content,text(String.join(" / ",names),15),8);
        TextView recovery=text(getString(R.string.appearance_theme_backup_hint),14);recovery.setTextColor(color("muted"));add(content,recovery,18);
        TextView fontScope=text(theme.getJSONArray("components").toString().contains("\"Fonts\"")?getString(R.string.appearance_bundled_font_hint):getString(R.string.appearance_no_bundled_font_hint),14);fontScope.setTextColor(color("muted"));add(content,fontScope,8);
      }
      if(theme.getJSONArray("icons").length()>0){
        boolean supported=fullState==null||fullState.optBoolean("adjustable_icons_supported",true);
        CheckBox adjustable=new CheckBox(this);adjustable.setText(getString(R.string.appearance_use_native_icon_controls));adjustable.setTextSize(16);adjustable.setTextColor(color("text"));adjustable.setButtonTintList(ColorStateList.valueOf(color("primary")));adjustable.setMinHeight(dp(56));
        adjustable.setChecked(supported&&getSharedPreferences("themes",0).getBoolean("adjustable_icons",true));
        if(supported){
          adjustable.setOnCheckedChangeListener((button,on)->getSharedPreferences("themes",0).edit().putBoolean("adjustable_icons",on).apply());
          controls.add(adjustable);
        }else{
          adjustable.setEnabled(false);adjustable.setAlpha(0.55f);
        }
        add(content,adjustable,18);
        String scopeText=supported?getString(R.string.appearance_native_icon_controls_hint):detailMessage(R.string.appearance_native_icon_controls_unsupported,fullState.optString("adjustable_icons_reason"));
        TextView scope=text(scopeText,14);scope.setTextColor(color("muted"));add(content,scope,4);
      }
      if(MainActivity.iconsService()==null)add(content,button(getString(R.string.appearance_connect_shizuku),false,()->{MainActivity owner=MainActivity.owner();if(owner!=null)owner.openTool("connection");finish();}),16);
      updatePrimary();
    }catch(Exception error){status.setText(detailMessage(R.string.appearance_theme_contents_problem,error.getLocalizedMessage()));}
  }
  private void refreshParts(){
    sourceParts.clear();for(int i=0;i<availableParts.length();i++)sourceParts.add(availableParts.optString(i));
  }
  private String partLabel(String part){
    return getString(switch(part){
      case "status"->R.string.appearance_status_icons;
      case "system"->R.string.appearance_system_ui_with_quick_settings;
      case "home"->R.string.appearance_home_wallpaper;
      case "lockpaper"->R.string.appearance_lock_wallpaper;
      case "lock"->R.string.appearance_lock_screen;
      case "icons"->R.string.appearance_app_icons;
      case "launcher"->R.string.appearance_launcher_style;
      case "apps"->R.string.appearance_shared_styling;
      default->throw new IllegalArgumentException("Unknown theme component: "+part);
    });
  }
  private String archiveComponentLabel(String component){
    return switch(component){
      case "Wallpaper"->getString(R.string.appearance_wallpaper);
      case "Lock screen"->getString(R.string.appearance_lock_screen);
      case "System UI"->getString(R.string.appearance_system_ui);
      case "Fonts"->getString(R.string.appearance_fonts);
      case "Static icons"->getString(R.string.appearance_static_icons);
      default->component;
    };
  }
  private void showComponents(){
    TextView hint=text(getString(R.string.appearance_select_what_changes),18);hint.setTypeface(null,Typeface.BOLD);add(content,hint,24);add(content,text(getString(R.string.appearance_apply_restore_checked_parts),14),6);
    java.util.Set<String> choices=new java.util.LinkedHashSet<>();if(fullState!=null&&fullState.optBoolean("active"))choices.addAll(ThemeParts.KEYS);else choices.addAll(sourceParts);
    selectedParts.retainAll(choices);
    for(String key:choices){
      CheckBox option=new CheckBox(this);option.setText(sourceParts.contains(key)?partLabel(key):getString(R.string.appearance_part_restore_only,partLabel(key)));option.setTextSize(16);option.setTextColor(color("text"));option.setPadding(dp(12),dp(12),dp(12),dp(12));option.setMinHeight(dp(56));option.setBackground(shape("surface",18));option.setButtonTintList(ColorStateList.valueOf(color("primary")));option.setChecked(selectedParts.contains(key));option.setTag("part:"+key);partChecks.put(key,option);controls.add(option);add(content,option,4);
      option.setOnCheckedChangeListener((v,on)->{if(on){selectedParts.add(key);String other=key.equals("status")?"system":key.equals("system")?"status":"";CheckBox conflict=partChecks.get(other);if(conflict!=null)conflict.setChecked(false);}else selectedParts.remove(key);updatePrimary();});
    }
    if(choices.isEmpty())add(content,text(getString(R.string.appearance_import_for_backup_hint),15),16);
  }
  private ImageView previewImage(int index)throws Exception {ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setImageDrawable(android.graphics.drawable.Drawable.createFromPath(new File(ThemeImports.folder(this,theme.getString("id")),"preview-"+index+".png").getPath()));return image;}
  private void showPreviews(){
    if(busy||theme==null)return;try{HorizontalScrollView gallery=new HorizontalScrollView(this);gallery.setHorizontalScrollBarEnabled(false);LinearLayout images=new LinearLayout(this);images.setPadding(dp(12),dp(8),dp(12),dp(8));int height=Math.min(dp(420),Math.round(getResources().getDisplayMetrics().heightPixels*.55f));
      for(int i=0;i<theme.optInt("previews");i++){ImageView image=previewImage(i);image.setContentDescription(getString(R.string.appearance_theme_preview_number,i+1));LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(Math.round(height*.55f),height);cell.setMarginEnd(dp(12));images.addView(image,cell);}gallery.addView(images);
      activeDialog=ToolUi.dialog(this).setTitle(getString(R.string.appearance_swipe_theme_previews)).setView(gallery).setPositiveButton(getString(R.string.appearance_done),null).show();
    }catch(Exception error){status.setText(getString(R.string.appearance_open_previews_error));}
  }
  private void themeOptions(){if(busy||theme==null)return;activeDialog=ToolUi.dialog(this).setTitle(getString(R.string.appearance_theme_options)).setItems(new String[]{getString(R.string.appearance_theme_details),getString(R.string.appearance_remove_imported_theme)},(d,i)->{if(i==1)confirmRemove();else{ScrollView scroll=new ScrollView(this);TextView details=text(theme.optString("description",getString(R.string.appearance_no_extra_theme_details)),15);details.setPadding(dp(20),dp(12),dp(20),dp(20));scroll.addView(details);activeDialog=ToolUi.dialog(this).setTitle(getString(R.string.appearance_theme_details)).setView(scroll).setPositiveButton(getString(R.string.appearance_done),null).show();}}).show();}
  private void confirmRestore(){
    if(busy||fullState==null||!fullState.optBoolean("active")||componentsOnly&&selectedParts.isEmpty())return;
    JSONArray chosen=componentsOnly?new JSONArray(selectedParts):null;List<String> names=new ArrayList<>();for(String key:selectedParts)names.add(partLabel(key));
    activeDialog=ToolUi.dialog(this).setTitle(componentsOnly?getString(R.string.appearance_confirm_restore_theme_parts):getString(R.string.appearance_confirm_restore_theme)).setMessage(componentsOnly?getString(R.string.appearance_restore_parts_hint,String.join("\n",names)):getString(R.string.appearance_restore_theme_hint)).setNegativeButton(getString(R.string.appearance_cancel),null).setPositiveButton(getString(R.string.appearance_restore),(d,w)->runFull("restore",chosen)).show();
  }
  private void confirmParts(){
    if(busy||theme==null||selectedParts.isEmpty())return;JSONArray chosen=new JSONArray();List<String> names=new ArrayList<>();for(String key:selectedParts){chosen.put(key);names.add(partLabel(key));}
    activeDialog=ToolUi.dialog(this).setTitle(getString(R.string.appearance_confirm_apply_theme_parts)).setMessage(getString(R.string.appearance_apply_parts_hint,String.join("\n",names))).setNegativeButton(getString(R.string.appearance_keep_editing),null).setPositiveButton(getString(R.string.appearance_apply),(d,w)->runFull("apply",chosen)).show();
  }
  private void confirmFull(){
    if(busy||MainActivity.operationActive()||theme==null)return;
    activeDialog=ToolUi.dialog(this).setTitle(getString(R.string.appearance_confirm_apply_full_theme)).setMessage(getString(R.string.appearance_apply_full_theme_hint))
        .setNegativeButton(getString(R.string.appearance_cancel),null).setPositiveButton(getString(R.string.appearance_apply),(d,w)->runFull("apply")).show();
  }
  private String detailMessage(int headline,String detail){
    String title=getString(headline);
    return detail==null||detail.isEmpty()?title:getString(R.string.appearance_details_with_reason,title,detail);
  }
  private String themeResult(JSONObject result,String operation,boolean partial){
    if(!result.optBoolean("ok"))return detailMessage(R.string.appearance_theme_operation_error,result.optString("message"));
    if(!operation.equals("restore"))return getString(partial?R.string.appearance_theme_parts_applied_result:R.string.appearance_theme_applied_result);
    String message=getString(partial?R.string.appearance_theme_parts_restored_result:R.string.appearance_theme_restored_result);
    String warning=result.optString("restore_warning");
    if(!warning.isEmpty())message=getString(R.string.appearance_details_with_reason,message,detailMessage(R.string.appearance_theme_rom_restore_warning,warning));
    return message;
  }
  private void runFull(String operation){
    runFull(operation,null);
  }
  private void runFull(String operation,JSONArray parts){
    if(busy||isDestroyed()||worker.isShutdown()||!MainActivity.beginOperation())return;
    String id=theme==null?null:theme.optString("id");setBusy(true,operation.equals("restore")?parts==null?getString(R.string.appearance_restoring_previous_setup):getString(R.string.appearance_restoring_theme_parts):getString(R.string.appearance_backing_up_and_applying_theme));getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    submit(()->{
      String message;boolean ok=false;String log=SupportLog.begin(this,"full_theme_"+operation);long started=android.os.SystemClock.uptimeMillis();
      try{
        JSONObject result=FullThemeJobs.run(this,operation,id,this::reportProgress,parts);SupportLog.result(this,log,result,android.os.SystemClock.uptimeMillis()-started);ok=result.optBoolean("ok");message=themeResult(result,operation,parts!=null);
        fullState=FullThemeJobs.run(this,"check",null);
      }catch(Exception error){ok=false;SupportLog.failure(this,log,error,"full-theme",android.os.SystemClock.uptimeMillis()-started);message=detailMessage(R.string.appearance_theme_operation_error,error.getLocalizedMessage());try{fullState=FullThemeJobs.run(this,"check",null);}catch(Exception ignored){}
      }finally{MainActivity.endOperation();}
      String outcome=message;boolean success=ok;
      runOnUiThread(()->{if(!isDestroyed()){getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);showTheme();setBusy(false,outcome);activeDialog=ToolUi.dialog(this).setTitle(success?(operation.equals("restore")?parts==null?getString(R.string.appearance_previous_setup_restored):getString(R.string.appearance_theme_parts_restored):getString(R.string.appearance_theme_applied)):getString(R.string.appearance_theme_needs_attention)).setMessage(outcome).setPositiveButton(getString(R.string.appearance_done),(d,w)->{if(themeChanged){themeChanged=false;recreate();}}).show();}});
    },()->{MainActivity.endOperation();getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);setBusy(false,"");});
  }
  private void pick(){if(busy||MainActivity.operationActive())return;startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),PICK);}
  private void confirmRemove(){
    if(busy||MainActivity.operationActive())return;
    activeDialog=ToolUi.dialog(this).setTitle(getString(R.string.appearance_confirm_remove_theme)).setMessage(getString(R.string.appearance_remove_theme_hint))
        .setNegativeButton(getString(R.string.appearance_cancel),null).setPositiveButton(getString(R.string.appearance_remove),(d,w)->{
          if(isDestroyed()||worker.isShutdown()||!MainActivity.beginOperation())return;
          setBusy(true,getString(R.string.appearance_removing_imported_theme));
          submit(()->{try{ThemeImports.clear(this);runOnUiThread(()->{if(!isDestroyed()){theme=null;showTheme();setBusy(false,"");}});}catch(Exception error){runOnUiThread(()->{if(!isDestroyed())setBusy(false,detailMessage(R.string.appearance_theme_remove_problem,error.getLocalizedMessage()));});}finally{MainActivity.endOperation();}},()->{MainActivity.endOperation();setBusy(false,"");});
        }).show();
  }
  @Override protected void onActivityResult(int request,int result,Intent data){
    super.onActivityResult(request,result,data);if(request!=PICK||result!=RESULT_OK||data==null||data.getData()==null)return;
    if(busy||isDestroyed()||worker.isShutdown()||!MainActivity.beginOperation()){status.setText(getString(R.string.appearance_wait_for_operation));return;}
    setBusy(true,getString(R.string.appearance_reading_theme_previews));getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    submit(()->{String message="";try{JSONObject imported=ThemeImports.importTheme(this,data.getData(),this::reportProgress);theme=imported;selectedParts.clear();availableParts=componentsOnly?ThemeParts.available(ThemeImports.archive(this,imported.getString("id"))):new JSONArray();refreshParts();}
      catch(Throwable error){message=getString(R.string.appearance_theme_import_error,error.getMessage()==null?getString(R.string.appearance_unsupported_damaged_file):error.getMessage());}
      finally{MainActivity.endOperation();String outcome=message;runOnUiThread(()->{if(!isDestroyed()){getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);showTheme();setBusy(false,outcome);if(themeChanged)recreate();}});}},()->{MainActivity.endOperation();getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);setBusy(false,"");});
  }
  @Override protected void onResume(){super.onResume();connectionHandler.post(connectionCheck);}
  @Override protected void onPause(){connectionHandler.removeCallbacks(connectionCheck);super.onPause();}
  @Override protected void onSaveInstanceState(Bundle state){state.putStringArrayList("parts",new ArrayList<>(selectedParts));super.onSaveInstanceState(state);}
  @Override public void onConfigurationChanged(Configuration configuration){super.onConfigurationChanged(configuration);if(busy)themeChanged=true;else recreate();}
  @Override protected void onDestroy(){connectionHandler.removeCallbacks(connectionCheck);ToolUi.closeHelp(this);if(activeDialog!=null&&activeDialog.isShowing())activeDialog.dismiss();worker.shutdown();super.onDestroy();}
}
