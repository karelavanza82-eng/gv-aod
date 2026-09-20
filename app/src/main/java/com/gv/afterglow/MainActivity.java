package com.gv.afterglow;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public final class MainActivity extends Activity {
    private static final int PAPER=0xfff4f4f0,MUTED=0xff999da7,ACCENT=0xffff6b55,SURFACE=0xff1b1d23;
    private static final String[] FONT_NAMES={"Modern","Thin","Light","Medium","Black","Condensed","Condensed light","Small caps","Serif","Monospace","Handwritten","Casual"};
    private static final String[] FONTS={"sans-serif","sans-serif-thin","sans-serif-light","sans-serif-medium","sans-serif-black","sans-serif-condensed","sans-serif-condensed-light","sans-serif-smallcaps","serif","monospace","cursive","casual"};
    private AodCanvas canvas;
    private LinearLayout editor,display,properties,layerList;
    private View customToolbar,editHint,layerStrip;
    private TextView status,selectionTitle;
    private Button designTab,displayTab,customTemplateButton,gScreenTemplateButton,stackedTemplateButton,depthTemplateButton;
    private java.util.List<DesignLayer> layers;
    private final Set<String> expanded=new HashSet<>();
    private String selectedId="";
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private boolean busy;
    private ProgressDialog imageProgress;
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener assetListener=(prefs,key)->{
        if("asset_revision".equals(key)&&canvas!=null&&!isDestroyed())reloadLayers();
    };
    private final Runnable tick=new Runnable(){public void run(){canvas.invalidate();updateStatus();handler.postDelayed(this,1000);}};
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout column(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
    private TextView label(String text,int size,int color){TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);v.setPadding(0,dp(5),0,dp(5));return v;}
    private GradientDrawable surface(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private Button button(String title,Runnable action){Button b=new Button(this);b.setText(title);b.setTextSize(13);b.setTextColor(PAPER);b.setAllCaps(false);b.setMinWidth(0);b.setMinimumWidth(0);b.setBackground(surface(SURFACE,12));b.setPadding(dp(12),0,dp(12),0);b.setOnClickListener(v->action.run());return b;}
    private void button(LinearLayout parent,String title,Runnable action){Button b=button(title,action);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(46));lp.setMargins(0,dp(3),0,dp(3));parent.addView(b,lp);}
    private void rowButton(LinearLayout row,String title,Runnable action){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(44),1);lp.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(button(title,action),lp);}

    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);layers=AodState.layers(this);AodState.prefs(this).registerOnSharedPreferenceChangeListener(assetListener);
        if(saved!=null){selectedId=saved.getString("selected","");ArrayList<String> groups=saved.getStringArrayList("groups");if(groups!=null)expanded.addAll(groups);}
        LinearLayout root=column();root.setBackgroundColor(0xff101116);root.setPadding(dp(14),dp(8),dp(14),dp(8));setContentView(root);
        if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,insets)->{Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(14)+bars.left,dp(8)+bars.top,dp(14)+bars.right,dp(8)+bars.bottom);return insets;});
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(label("AFTERGLOW",19,PAPER),new LinearLayout.LayoutParams(0,dp(42),1));
        TextView savedLabel=label("●  Auto-saved",11,ACCENT);header.addView(savedLabel);root.addView(header);
        LinearLayout tabs=new LinearLayout(this);
        designTab=button("Design",()->showTab(false));displayTab=button("Lock screen",()->showTab(true));
        tabs.addView(designTab,new LinearLayout.LayoutParams(0,dp(40),1));tabs.addView(displayTab,new LinearLayout.LayoutParams(0,dp(40),1));root.addView(tabs);
        editor=column();root.addView(editor,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout templates=new LinearLayout(this);templates.setGravity(Gravity.CENTER_VERTICAL);templates.setPadding(0,dp(4),0,0);
        TextView templateLabel=label("TEMPLATE",11,MUTED);templates.addView(templateLabel,new LinearLayout.LayoutParams(0,dp(40),.7f));
        customTemplateButton=button("Custom",()->chooseTemplate(AodState.TEMPLATE_CUSTOM));gScreenTemplateButton=button("gScreen",()->chooseTemplate(AodState.TEMPLATE_GSCREEN));stackedTemplateButton=button("Stacked",()->chooseTemplate(AodState.TEMPLATE_STACKED));depthTemplateButton=button("Depth",()->chooseTemplate(AodState.TEMPLATE_DEPTH));
        LinearLayout.LayoutParams templateButtonParams=new LinearLayout.LayoutParams(0,dp(38),1);templateButtonParams.setMargins(dp(3),0,dp(3),0);
        templates.addView(customTemplateButton,templateButtonParams);templates.addView(gScreenTemplateButton,new LinearLayout.LayoutParams(templateButtonParams));templates.addView(stackedTemplateButton,new LinearLayout.LayoutParams(templateButtonParams));templates.addView(depthTemplateButton,new LinearLayout.LayoutParams(templateButtonParams));editor.addView(templates);
        HorizontalScrollView toolbarScroll=new HorizontalScrollView(this);toolbarScroll.setHorizontalScrollBarEnabled(false);LinearLayout toolbar=new LinearLayout(this);toolbarScroll.addView(toolbar);editor.addView(toolbarScroll);
        customToolbar=toolbarScroll;
        addTool(toolbar,"+ Text",()->editText(null,"text"));addTool(toolbar,"+ Clock",()->chooseClock(null));addTool(toolbar,"+ Sticker",this::stickers);addTool(toolbar,"+ Image",this::pickImage);
        addTool(toolbar,"+ Info",()->new AlertDialog.Builder(this).setTitle("Add information").setItems(new String[]{"Date","Battery"},(d,i)->{if(i==1){chooseBattery(null);return;}DesignLayer l=new DesignLayer("date","Date");l.size=.05f;add(l);}).show());
        canvas=new AodCanvas(this);
        float ratio=getResources().getDisplayMetrics().widthPixels/(float)getResources().getDisplayMetrics().heightPixels;
        FrameLayout stage=new FrameLayout(this){@Override protected void onMeasure(int ws,int hs){super.onMeasure(ws,hs);int h=Math.max(1,getMeasuredHeight()-dp(12));int w=Math.min(getMeasuredWidth()-dp(12),Math.round(h*ratio));canvas.measure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(h,MeasureSpec.EXACTLY));}};
        stage.setBackground(surface(0xff08090c,16));stage.addView(canvas,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
        editor.addView(stage,new LinearLayout.LayoutParams(-1,0,1.05f));
        TextView hint=label("Drag to move  ·  Tap × to remove  ·  First-letter rotation",11,MUTED);hint.setGravity(Gravity.CENTER);editor.addView(hint);editHint=hint;
        HorizontalScrollView strip=new HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);layerList=new LinearLayout(this);strip.addView(layerList);editor.addView(strip,new LinearLayout.LayoutParams(-1,dp(48)));
        layerStrip=strip;
        ScrollView inspector=new ScrollView(this);inspector.setFillViewport(true);properties=column();inspector.addView(properties);editor.addView(inspector,new LinearLayout.LayoutParams(-1,0,1));
        display=column();root.addView(display,new LinearLayout.LayoutParams(-1,0,1));buildDisplay();
        canvas.setDesign(layers,true,this::save,this::selectionChanged,this::deleteLayer);
        canvas.setTemplate(AodState.template(this));
        for(DesignLayer l:layers)if(l.id.equals(selectedId))canvas.select(l);
        refreshTemplateUi();showTab(saved!=null&&saved.getBoolean("display",false));
    }
    private void addTool(LinearLayout row,String title,Runnable action){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(84),dp(42));lp.setMargins(dp(2),dp(6),dp(2),dp(6));row.addView(button(title,action),lp);}
    private void showTab(boolean lock){editor.setVisibility(lock?View.GONE:View.VISIBLE);display.setVisibility(lock?View.VISIBLE:View.GONE);designTab.setTextColor(lock?MUTED:ACCENT);displayTab.setTextColor(lock?ACCENT:MUTED);canvas.setAnimationActive(!lock);updateStatus();}
    private void chooseTemplate(String template){AodState.setTemplate(this,template);canvas.setTemplate(template);refreshTemplateUi();}
    private void refreshTemplateUi(){
        String template=AodState.template(this);boolean custom=AodState.TEMPLATE_CUSTOM.equals(template),gScreen=AodState.TEMPLATE_GSCREEN.equals(template),stacked=AodState.TEMPLATE_STACKED.equals(template),depth=AodState.TEMPLATE_DEPTH.equals(template);
        customTemplateButton.setTextColor(custom?ACCENT:MUTED);gScreenTemplateButton.setTextColor(gScreen?ACCENT:MUTED);stackedTemplateButton.setTextColor(stacked?ACCENT:MUTED);depthTemplateButton.setTextColor(depth?ACCENT:MUTED);
        customTemplateButton.setSelected(custom);gScreenTemplateButton.setSelected(gScreen);stackedTemplateButton.setSelected(stacked);depthTemplateButton.setSelected(depth);
        customToolbar.setVisibility(custom?View.VISIBLE:View.GONE);editHint.setVisibility(custom?View.VISIBLE:View.GONE);layerStrip.setVisibility(custom?View.VISIBLE:View.GONE);
        if(custom){renderLayers();showProperties();}
        else {canvas.select(null);if(gScreen)showGScreenProperties();else if(stacked)showStackedProperties();else showDepthProperties();}
    }
    private void showGScreenProperties(){
        properties.removeAllViews();properties.addView(label("gScreen",20,PAPER));properties.addView(label("Live charging rail, milestones, current level, clock, and charging state.",13,MUTED));
        colorSample(properties,"Foreground",AodState.gScreenColor(this));button(properties,"Choose foreground color",()->pickColor(AodState.gScreenColor(this),color->{AodState.prefs(this).edit().putInt("gscreen_color",color).apply();canvas.invalidate();showGScreenProperties();}));
        if(AodState.gScreenColor(this)!=Color.WHITE)button(properties,"Reset to white",()->{AodState.prefs(this).edit().putInt("gscreen_color",Color.WHITE).apply();canvas.invalidate();showGScreenProperties();});
        infoScaleControl("Battery percentage scale","gscreen_battery_scale");
        properties.addView(label("White is the default. The OLED background and muted rail stay black and gray for contrast.",12,MUTED));
    }
    private void showStackedProperties(){
        properties.removeAllViews();properties.addView(label("Stacked clock",20,PAPER));properties.addView(label("Chunky two-row clock with a customizable background and accent.",13,MUTED));
        colorSample(properties,"Background",AodState.stackedBackground(this));button(properties,"Choose background color",()->pickColor(AodState.stackedBackground(this),color->{AodState.prefs(this).edit().putInt("stacked_background",color).apply();canvas.invalidate();showStackedProperties();}));
        colorSample(properties,"Clock & accent",AodState.stackedAccent(this));button(properties,"Choose clock & accent color",()->pickColor(AodState.stackedAccent(this),color->{AodState.prefs(this).edit().putInt("stacked_accent",color).apply();canvas.invalidate();showStackedProperties();}));
        properties.addView(label("THEMES",11,MUTED));String[] names={"Mint teal","OLED stealth","Solar amber","Lavender","Matcha","Cyber neon"};int[] backgrounds={0xffa2e5e2,0xff000000,0xff1a1816,0xffe8e2f2,0xffe7eedd,0xff0f1016};int[] accents={0xff0c6277,0xfff3e8ee,0xffff9e2c,0xff463863,0xff2e4a28,0xff00ffa3};
        for(int i=0;i<names.length;i+=2){LinearLayout row=new LinearLayout(this);properties.addView(row);for(int j=i;j<Math.min(i+2,names.length);j++){final int index=j;rowButton(row,names[j],()->applyStackedTheme(backgrounds[index],accents[index]));}}
        slider(properties,"Clock scale",80,140,AodState.stackedScale(this),"%",n->{AodState.prefs(this).edit().putInt("stacked_scale",n).apply();canvas.invalidate();});
        slider(properties,"Row gap",-20,10,AodState.stackedGap(this),"",n->{AodState.prefs(this).edit().putInt("stacked_gap",n).apply();canvas.invalidate();});
        toggle(properties,"Use 24-hour time",AodState.stacked24Hour(this),on->{AodState.prefs(this).edit().putBoolean("stacked_24_hour",on).apply();canvas.invalidate();});
        infoScaleControl("Date scale","stacked_date_scale");infoScaleControl("Battery footer scale","stacked_battery_scale");
        toggle(properties,"Show date",AodState.stackedDate(this),on->{AodState.prefs(this).edit().putBoolean("stacked_date",on).apply();canvas.invalidate();});
        toggle(properties,"Show weather",AodState.stackedWeather(this),on->{AodState.prefs(this).edit().putBoolean("stacked_weather",on).apply();canvas.invalidate();showStackedProperties();});
        if(AodState.stackedWeather(this)){boolean fahrenheit=AodState.stackedFahrenheit(this);slider(properties,"Manual temperature",fahrenheit?-40:-40,fahrenheit?130:55,AodState.stackedTemperature(this),fahrenheit?"°F":"°C",n->{AodState.prefs(this).edit().putInt("stacked_temperature",n).apply();canvas.invalidate();});toggle(properties,"Use Fahrenheit",fahrenheit,on->convertStackedTemperature(on));properties.addView(label("Weather is a manual display value; Android does not provide a built-in live weather feed.",11,MUTED));}
        toggle(properties,"Show charging footer",AodState.stackedFooter(this),on->{AodState.prefs(this).edit().putBoolean("stacked_footer",on).apply();canvas.invalidate();});
    }
    private void showDepthProperties(){
        properties.removeAllViews();boolean hasPhoto=!AodState.depthOriginal(this).isEmpty(),hasSubject=!AodState.depthSubject(this).isEmpty();
        properties.addView(label("Depth",20,PAPER));properties.addView(label("Minute digits sit behind the photo cutout while hour digits stay in front; the original photo becomes a dimmed, vignetted backdrop.",13,MUTED));
        button(properties,hasPhoto?"Replace photo":"Choose photo",this::pickDepthImage);
        if(hasPhoto){button(properties,busy?"Preparing cutout…":hasSubject?"Refresh subject cutout":"Create subject cutout",this::removeDepthBackground);properties.addView(label("Background removal uses on-device ML Kit. A transparent PNG can also be used as-is.",11,MUTED));}
        colorSample(properties,"Clock color",AodState.depthClockColor(this));button(properties,"Choose clock color",()->pickColor(AodState.depthClockColor(this),color->{AodState.prefs(this).edit().putInt("depth_clock_color",color).apply();canvas.invalidate();showDepthProperties();}));
        properties.addView(label("CLOCK",11,MUTED));String[] fontNames={"Condensed bold","Heavy","Condensed light","Monospace"};Spinner font=new Spinner(this);font.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,fontNames));font.setSelection(AodState.depthFont(this));properties.addView(font);font.setContentDescription("Depth clock font");font.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> v){}public void onItemSelected(AdapterView<?> v,View child,int position,long id){AodState.prefs(MainActivity.this).edit().putInt("depth_font",position).apply();canvas.invalidate();}});
        slider(properties,"Clock scale",70,140,AodState.depthClockScale(this),"%",n->{AodState.prefs(this).edit().putInt("depth_clock_scale",n).apply();canvas.invalidate();});
        slider(properties,"Clock vertical position",18,55,AodState.depthClockY(this),"%",n->{AodState.prefs(this).edit().putInt("depth_clock_y",n).apply();canvas.invalidate();});
        slider(properties,"Clock height (fixed width)",50,200,AodState.depthClockHeight(this),"%",n->{AodState.prefs(this).edit().putInt("depth_clock_height",n).apply();canvas.invalidate();});
        slider(properties,"Hours vertical offset",-30,30,AodState.depthHourOffset(this),"%",n->{AodState.prefs(this).edit().putInt("depth_hour_offset",n).apply();canvas.invalidate();});
        slider(properties,"Minutes vertical offset",-30,30,AodState.depthMinuteOffset(this),"%",n->{AodState.prefs(this).edit().putInt("depth_minute_offset",n).apply();canvas.invalidate();});
        slider(properties,"Hour / minute spacing",-30,30,AodState.depthClockSpacing(this),"%",n->{AodState.prefs(this).edit().putInt("depth_clock_spacing",n).apply();canvas.invalidate();});
        properties.addView(label("Height stretches the digits without widening them. Negative vertical offsets move up; positive offsets move down. Spacing moves hours and minutes closer together or farther apart horizontally.",11,MUTED));
        button(properties,"Reset clock composition",()->{AodState.prefs(this).edit().putInt("depth_clock_scale",100).putInt("depth_clock_y",35).putInt("depth_clock_height",100).putInt("depth_hour_offset",0).putInt("depth_minute_offset",0).putInt("depth_clock_spacing",0).apply();canvas.invalidate();showDepthProperties();});
        toggle(properties,"Outline minute digits",AodState.depthOutline(this),on->{AodState.prefs(this).edit().putBoolean("depth_outline",on).apply();canvas.invalidate();});
        properties.addView(label("PHOTO",11,MUTED));slider(properties,"Backdrop dim",20,85,AodState.depthBackdropDim(this),"%",n->{AodState.prefs(this).edit().putInt("depth_backdrop_dim",n).apply();canvas.invalidate();});
        slider(properties,"Subject scale",50,250,AodState.depthSubjectScale(this),"%",n->{AodState.prefs(this).edit().putInt("depth_subject_scale",n).apply();canvas.invalidate();});
        slider(properties,"Subject horizontal",0,100,AodState.depthSubjectX(this),"%",n->{AodState.prefs(this).edit().putInt("depth_subject_x",n).apply();canvas.invalidate();});
        slider(properties,"Subject vertical",15,95,AodState.depthSubjectY(this),"%",n->{AodState.prefs(this).edit().putInt("depth_subject_y",n).apply();canvas.invalidate();});
        infoScaleControl("Date scale","depth_date_scale");
        toggle(properties,"Show date",AodState.depthDate(this),on->{AodState.prefs(this).edit().putBoolean("depth_date",on).apply();canvas.invalidate();});
        toggle(properties,"Show corner shortcuts",AodState.depthShortcuts(this),on->{AodState.prefs(this).edit().putBoolean("depth_shortcuts",on).apply();canvas.invalidate();});properties.addView(label("Corner icons are visual lock-screen details; tapping the display still reveals Android's secure keyguard.",11,MUTED));
        if(hasPhoto)button(properties,"Remove depth photo",()->{AodState.prefs(this).edit().remove("depth_original").remove("depth_subject").putLong("asset_revision",System.nanoTime()).apply();});
    }
    private void infoScaleControl(String title,String key){slider(properties,title,50,150,Math.round(AodState.infoScale(this,key)*100),"%",n->{AodState.prefs(this).edit().putInt(key,n).apply();canvas.invalidate();});}
    private void colorSample(LinearLayout parent,String title,int color){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.addView(label(title,13,PAPER),new LinearLayout.LayoutParams(0,dp(42),1));View sample=new View(this);sample.setBackground(surface(color,9));sample.setContentDescription(title+" color sample");LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(56),dp(32));lp.setMargins(dp(8),dp(4),0,dp(4));row.addView(sample,lp);parent.addView(row);}
    private void applyStackedTheme(int background,int accent){AodState.prefs(this).edit().putInt("stacked_background",background).putInt("stacked_accent",accent).apply();canvas.invalidate();showStackedProperties();}
    private void convertStackedTemperature(boolean fahrenheit){int value=AodState.stackedTemperature(this);int converted=fahrenheit?Math.round(value*9/5f+32):Math.round((value-32)*5/9f);AodState.prefs(this).edit().putBoolean("stacked_fahrenheit",fahrenheit).putInt("stacked_temperature",converted).apply();canvas.invalidate();showStackedProperties();}
    private void buildDisplay(){
        ScrollView scroll=new ScrollView(this);LinearLayout p=column();p.setPadding(dp(4),dp(12),dp(4),0);scroll.addView(p);display.addView(scroll);
        p.addView(label("Your design, after locking",22,PAPER));p.addView(label("Lock your phone → tap the design → unlock with Android.",14,MUTED));
        toggle(p,"Show after locking",AodState.enabled(this),on->{AodState.prefs(this).edit().putBoolean("enabled",on).apply();updateStatus();if(on&&!LockScreenService.isConnected())accessibilityGuide();});
        status=label("",13,ACCENT);p.addView(status);button(p,"Set up lock-screen access",this::accessibilityGuide);
        slider(p,"Ambient brightness",1,100,AodState.brightness(this),"%",n->AodState.prefs(this).edit().putInt("brightness",n).apply());
        toggle(p,"Pixel shift every minute",AodState.shift(this),on->AodState.prefs(this).edit().putBoolean("shift",on).apply());
        toggle(p,"Pocket protection",AodState.pocket(this),on->AodState.prefs(this).edit().putBoolean("pocket",on).apply());
        p.addView(label("Display duration",14,PAPER));Spinner timeout=new Spinner(this);int[] seconds={15,30,60,300,0};String[] choices={"15 seconds","30 seconds","1 minute","5 minutes","Until I tap"};timeout.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,choices));for(int i=0;i<seconds.length;i++)if(seconds[i]==AodState.timeout(this))timeout.setSelection(i);p.addView(timeout);
        timeout.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> v){}public void onItemSelected(AdapterView<?> v,View child,int pos,long id){AodState.prefs(MainActivity.this).edit().putInt("timeout",seconds[pos]).apply();}});
        slider(p,"Home-screen widget date scale",50,150,Math.round(AodState.infoScale(this,"widget_date_scale")*100),"%",n->{AodState.prefs(this).edit().putInt("widget_date_scale",n).apply();android.appwidget.AppWidgetManager manager=android.appwidget.AppWidgetManager.getInstance(this);new AfterglowWidget().onUpdate(this,manager,manager.getAppWidgetIds(new android.content.ComponentName(this,AfterglowWidget.class)));});
        p.addView(label("This display uses more power than native AOD. Short timeouts and static gradients use less battery. Pocket protection requires a proximity sensor.",13,MUTED));
    }
    private void updateStatus(){if(status!=null)status.setText(!AodState.enabled(this)?"Off":LockScreenService.isConnected()?"Ready · lock your phone":"Enable Afterglow in Accessibility");}
    private void accessibilityGuide(){new AlertDialog.Builder(this).setTitle("Lock-screen access").setMessage("Enable Afterglow in Accessibility, then turn on Show after locking. It uses screen changes to show your design and turn the screen off at the timeout or in a pocket. It does not read screen content or enter your PIN.\n\nFor sideloaded apps, Android may require App info → menu → Allow restricted settings first.").setPositiveButton("Open settings",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("Cancel",null).show();}
    private interface NumberChange{void set(int value);} private interface BoolChange{void set(boolean value);}
    private void slider(LinearLayout parent,String title,int min,int max,int current,String unit,NumberChange change){TextView value=label(title+"  "+current+unit,13,PAPER);parent.addView(value);SeekBar bar=new SeekBar(this);bar.setMin(min);bar.setMax(max);bar.setProgress(current);bar.setContentDescription(title);parent.addView(bar,new LinearLayout.LayoutParams(-1,dp(32)));bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}public void onProgressChanged(SeekBar s,int n,boolean user){if(user){value.setText(title+"  "+n+unit);change.set(n);}}});}
    private void toggle(LinearLayout parent,String title,boolean checked,BoolChange change){Switch s=new Switch(this);s.setText(title);s.setTextSize(13);s.setTextColor(PAPER);s.setChecked(checked);s.setMinHeight(dp(44));parent.addView(s,new LinearLayout.LayoutParams(-1,-2));s.setOnCheckedChangeListener((b,on)->change.set(on));}
    private LinearLayout section(String name,boolean defaultOpen){
        String key=selectedId+":"+name;boolean open=expanded.contains(key)||defaultOpen;
        LinearLayout wrap=column();wrap.setPadding(dp(12),dp(2),dp(12),dp(6));wrap.setBackground(surface(SURFACE,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(4),0,dp(4));properties.addView(wrap,lp);
        Button heading=button((open?"▾  ":"▸  ")+name,()->{});heading.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);wrap.addView(heading,new LinearLayout.LayoutParams(-1,dp(42)));
        LinearLayout body=column();body.setVisibility(open?View.VISIBLE:View.GONE);wrap.addView(body);
        heading.setOnClickListener(v->{boolean show=body.getVisibility()!=View.VISIBLE;body.setVisibility(show?View.VISIBLE:View.GONE);if(show)expanded.add(key);else expanded.remove(key);heading.setText((show?"▾  ":"▸  ")+name);});return body;
    }
    private void save(){AodState.saveLayers(this,layers);canvas.setDesign(layers,true,this::save,this::selectionChanged,this::deleteLayer);}
    private void add(DesignLayer l){layers.add(l);canvas.select(l);save();selectionChanged();}
    private void deleteLayer(DesignLayer l){int index=layers.indexOf(l);if(index<0)return;layers.remove(index);canvas.select(null);save();selectionChanged();
        android.widget.Toast.makeText(this,"Layer removed",Toast.LENGTH_SHORT).show();}
    private void selectionChanged(){DesignLayer l=canvas.selected();selectedId=l==null?"":l.id;renderLayers();showProperties();}
    private void renderLayers(){if(layerList==null)return;layerList.removeAllViews();if(layers.isEmpty())layerList.addView(label("Add your first layer above",13,MUTED));
        for(int i=layers.size()-1;i>=0;i--){DesignLayer l=layers.get(i);String name=l.type.equals("image")?"Image":l.text.replace('\n',' ');if(name.length()>16)name=name.substring(0,16)+"…";Button b=button(name,()->{canvas.select(l);selectionChanged();});if(l==canvas.selected())b.setTextColor(ACCENT);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(40));lp.setMargins(dp(3),dp(4),dp(3),dp(4));layerList.addView(b,lp);}}
    private void showProperties(){
        if(properties==null)return;properties.removeAllViews();DesignLayer l=canvas.selected();if(l==null){properties.addView(label("Select a layer",20,PAPER));properties.addView(label("Tap an element on the canvas or a layer chip. Its controls appear here.",13,MUTED));return;}
        LinearLayout heading=new LinearLayout(this);selectionTitle=label(l.type.toUpperCase(Locale.ROOT),12,ACCENT);heading.addView(selectionTitle,new LinearLayout.LayoutParams(0,-2,1));heading.addView(label("Edit your selection",11,MUTED));properties.addView(heading);
        if(l.type.equals("text")||l.type.equals("sticker"))button(properties,"Edit "+l.type,()->editText(l,l.type));
        slider(properties,l.type.equals("date")?"Date size":l.type.equals("battery")?"Battery size":"Size",l.type.equals("image")?1:3,l.type.equals("image")?500:60,Math.round(l.size*100),"%",n->{l.size=n/100f;save();});
        if(l.type.equals("battery"))button(properties,"Battery style · "+l.text,()->chooseBattery(l));
        if(l.type.equals("clock")&&(ClockFaces.bikeStyle(l.text)>=0||l.text.equals("Petal")))slider(properties,"Date scale",50,200,l.dateScale,"%",n->{l.dateScale=n;save();});
        if(HorizonClock.style(l.text)>=0)properties.addView(label("Photo fill: minutes rise from 1% at :00 to 100% at :59. Hours rise from 1% at 00 to 100% at 23. The fill resets at the next hour or day.",12,MUTED));
        if(l.type.equals("image")){button(properties,"Set exact image size",()->editImageSize(l));properties.addView(label("Use the slider up to 500%, or enter any size up to 10,000%.",11,MUTED));}
        LinearLayout transform=section("Transform",false);
        slider(transform,"Rotation",0,360,Math.round(l.rotation)+180,"°",n->{l.rotation=n-180;save();});
        // Replace the generic offset slider labels with signed degrees for the user.
        TextView rotationLabel=(TextView)transform.getChildAt(0);rotationLabel.setText("Rotation  "+Math.round(l.rotation)+"°");SeekBar rotation=(SeekBar)transform.getChildAt(1);
        rotation.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int p,boolean user){if(user){l.rotation=p-180;rotationLabel.setText("Rotation  "+Math.round(l.rotation)+"°");save();}}});
        transform.addView(label(l.type.equals("text")?"Pivot: center of the first visible letter":"Pivot: layer anchor",11,MUTED));
        LinearLayout flips=new LinearLayout(this);transform.addView(flips);rowButton(flips,(l.flipHorizontal?"✓ ":"")+"Flip horizontal",()->{l.flipHorizontal=!l.flipHorizontal;save();showProperties();});rowButton(flips,(l.flipVertical?"✓ ":"")+"Flip vertical",()->{l.flipVertical=!l.flipVertical;save();showProperties();});
        button(transform,"Reset transform",()->{l.rotation=0;l.flipHorizontal=false;l.flipVertical=false;save();showProperties();});
        if(l.type.equals("clock")){LinearLayout clock=section("Clock face · "+l.text,false);button(clock,"Choose clock face",()->chooseClock(l));}
        if(!l.type.equals("image")){
            LinearLayout colors=section("Color & gradient",false);
            toggle(colors,"Use gradient",l.gradient,on->{l.gradient=on;save();showProperties();});
            if(l.gradient){toggle(colors,"Animate gradient",l.animateGradient,on->{l.animateGradient=on;save();});LinearLayout endpoints=new LinearLayout(this);colors.addView(endpoints);rowButton(endpoints,"Start color",()->pickColor(l.gradientStart,n->{l.gradientStart=n;save();}));rowButton(endpoints,"End color",()->pickColor(l.gradientEnd,n->{l.gradientEnd=n;save();}));}
            else button(colors,"Pick color",()->pickColor(l.color,n->{l.color=n;save();}));
            LinearLayout font=section("Font & alignment",false);button(font,"Choose font",()->chooseFont(l));LinearLayout align=new LinearLayout(this);font.addView(align);for(String a:new String[]{"left","center","right"})rowButton(align,a,()->{l.align=a;save();});
        }else{
            LinearLayout image=section("Image tools",false);button(image,busy?"Processing image…":"Remove background",()->removeBackground(l));
            image.addView(label("Isolate a person, pet, or object. The first use may download a model. Your original stays available.",12,MUTED));
            if(!l.originalImage.isEmpty())button(image,"Restore original image",()->{l.text=l.originalImage;save();});
        }
        LinearLayout arrange=section("Arrange",false);LinearLayout order=new LinearLayout(this);arrange.addView(order);rowButton(order,"Bring forward",()->{int i=layers.indexOf(l);if(i<layers.size()-1)Collections.swap(layers,i,i+1);save();renderLayers();});rowButton(order,"Send backward",()->{int i=layers.indexOf(l);if(i>0)Collections.swap(layers,i,i-1);save();renderLayers();});button(arrange,"Center horizontally",()->{l.x=.5f;save();});
    }
    private void editText(DesignLayer existing,String type){EditText input=new EditText(this);input.setTextColor(PAPER);input.setHint(type.equals("sticker")?"Emoji or symbol":"Your text");input.setMinLines(2);if(existing!=null)input.setText(existing.text);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Edit "+type).setView(input).setPositiveButton("Save",null).setNegativeButton("Cancel",null).create();dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String text=input.getText().toString();if(text.trim().isEmpty()){input.setError("Enter some text");return;}if(existing==null){DesignLayer l=new DesignLayer(type,text);l.y=.6f;add(l);}else{existing.text=text;save();renderLayers();}dialog.dismiss();}));dialog.show();}
    private void editImageSize(DesignLayer layer){EditText input=new EditText(this);input.setTextColor(PAPER);input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);input.setText(String.format(Locale.ROOT,"%.1f",layer.size*100));input.setSelectAllOnFocus(true);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Image size (%)").setView(input).setPositiveButton("Apply",null).setNegativeButton("Cancel",null).create();dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{float percent=Float.parseFloat(input.getText().toString());if(!Float.isFinite(percent)||percent<1||percent>10000){input.setError("Enter a value from 1 to 10,000");return;}layer.size=percent/100f;save();showProperties();dialog.dismiss();}catch(NumberFormatException e){input.setError("Enter a valid percentage");}}));dialog.show();}
    private void chooseBattery(DesignLayer existing){
        new AlertDialog.Builder(this).setTitle("Battery design").setItems(BatteryFaces.NAMES,(dialog,index)->{
            if(existing==null){DesignLayer layer=new DesignLayer("battery",BatteryFaces.NAMES[index]);layer.size=index==0?.05f:.16f;layer.y=.7f;add(layer);}
            else{boolean oldGraphic=BatteryFaces.style(existing.text)>0;existing.text=BatteryFaces.NAMES[index];if(oldGraphic!=(index>0))existing.size=index==0?.05f:.16f;save();showProperties();renderLayers();}
        }).show();
    }
    private void stickers(){String[] stickers={"♡","✦","☾","☀","✿","☺","🌻","🦋","✨","Type my own…"};new AlertDialog.Builder(this).setTitle("Stickers").setItems(stickers,(d,i)->{if(i==stickers.length-1)editText(null,"sticker");else{DesignLayer l=new DesignLayer("sticker",stickers[i]);l.size=.18f;l.y=.7f;add(l);}}).show();}
    private void chooseFont(DesignLayer l){LinearLayout body=column();ScrollView scroll=new ScrollView(this);scroll.addView(body);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Font library").setView(scroll).setNegativeButton("Close",null).create();
        for(int i=0;i<FONTS.length;i++){final String font=FONTS[i];Button b=button(FONT_NAMES[i]+"  ·  Aa 012",()->{l.font=font;save();dialog.dismiss();});b.setTypeface(Typeface.create(font,Typeface.NORMAL));body.addView(b,new LinearLayout.LayoutParams(-1,dp(48)));}dialog.show();}
    private void chooseClock(DesignLayer existing){ScrollView scroll=new ScrollView(this);LinearLayout body=column();scroll.addView(body);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Clock faces").setView(scroll).setNegativeButton("Close",null).create();
        for(String face:ClockFaces.NAMES){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(4),dp(12),dp(4));AodCanvas preview=new AodCanvas(this);DesignLayer sample=new DesignLayer("clock",face);sample.y=.5f;sample.size=.24f;if(ClockFaces.bikeStyle(face)>=0)sample.color=ClockFaces.bikeAccent(ClockFaces.bikeStyle(face));preview.setDesign(Collections.singletonList(sample),true,null,null);row.addView(preview,new LinearLayout.LayoutParams(dp(100),dp(80)));TextView title=label(face,16,PAPER);title.setPadding(dp(16),0,0,0);row.addView(title,new LinearLayout.LayoutParams(0,-1,1));row.setContentDescription(face+" clock face");row.setOnClickListener(v->{if(existing==null){DesignLayer l=new DesignLayer("clock",face);l.size=ClockFaces.bikeStyle(face)>=0?.23f:HorizonClock.style(face)>=0?.44f:.18f;if(ClockFaces.bikeStyle(face)>=0)l.color=ClockFaces.bikeAccent(ClockFaces.bikeStyle(face));l.y=.35f;add(l);}else{existing.text=face;save();showProperties();renderLayers();}dialog.dismiss();});preview.setOnTouchListener((v,e)->{if(e.getActionMasked()==MotionEvent.ACTION_UP)row.performClick();return true;});body.addView(row);}
        dialog.show();}
    private void pickColor(int initial,NumberChange result){
        LinearLayout body=column();body.setPadding(dp(18),dp(12),dp(18),dp(8));ScrollView scroll=new ScrollView(this);scroll.addView(body);
        View sample=new View(this);sample.setBackground(surface(initial,12));body.addView(sample,new LinearLayout.LayoutParams(-1,dp(44)));float[] hsv=new float[3];Color.colorToHSV(initial,hsv);int[] chosen={initial};
        SeekBar[] bars=new SeekBar[3];String[] titles={"Hue","Saturation","Brightness"};for(int i=0;i<3;i++){body.addView(label(titles[i],13,PAPER));bars[i]=new SeekBar(this);bars[i].setMax(i==0?360:100);bars[i].setProgress(Math.round(hsv[i]*(i==0?1:100)));bars[i].setContentDescription(titles[i]);body.addView(bars[i]);}
        Runnable refresh=()->{chosen[0]=Color.HSVToColor(new float[]{bars[0].getProgress(),bars[1].getProgress()/100f,bars[2].getProgress()/100f});sample.setBackground(surface(chosen[0],12));};
        for(SeekBar bar:bars)bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int n,boolean user){refresh.run();}});
        int[] palette={0xfff4f4f0,0xffff6b55,0xffffd166,0xff78d64b,0xff35d0ba,0xff5b8dff,0xff8b6cff,0xffe66cff};String[] names={"White","Coral","Gold","Green","Teal","Blue","Purple","Pink"};
        for(int r=0;r<2;r++){LinearLayout row=new LinearLayout(this);body.addView(row);for(int col=0;col<4;col++){int i=r*4+col;View chip=new View(this);chip.setBackground(surface(palette[i],8));chip.setContentDescription(names[i]+" color");LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(42),1);lp.setMargins(dp(3),dp(4),dp(3),dp(4));row.addView(chip,lp);chip.setOnClickListener(v->{float[] picked=new float[3];Color.colorToHSV(palette[i],picked);for(int j=0;j<3;j++)bars[j].setProgress(Math.round(picked[j]*(j==0?1:100)));chosen[0]=palette[i];sample.setBackground(surface(chosen[0],12));});}}
        new AlertDialog.Builder(this).setTitle("Pick a color").setView(scroll).setPositiveButton("Save",(d,w)->result.set(chosen[0])).setNegativeButton("Cancel",null).show();
    }
    private void pickImage(){if(busy){Toast.makeText(this,"An image is still processing",Toast.LENGTH_SHORT).show();return;}startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),40);}
    private void pickDepthImage(){if(busy){Toast.makeText(this,"An image is still processing",Toast.LENGTH_SHORT).show();return;}startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),41);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;if(request==41){importDepthImage(data.getData());return;}if(request!=40)return;
        android.net.Uri uri=data.getData();Context app=getApplicationContext();busy=true;Toast.makeText(this,"Importing image…",Toast.LENGTH_SHORT).show();worker.execute(()->{try{String name=ImageAssets.importImage(app,uri);handler.post(()->{busy=false;DesignLayer l=new DesignLayer("image",name);l.originalImage=name;l.size=.4f;if(isDestroyed()){java.util.List<DesignLayer> latest=AodState.layers(app);latest.add(l);AodState.saveImageResult(app,latest);return;}add(l);expanded.add(l.id+":Image tools");showProperties();new AlertDialog.Builder(this).setTitle("Image added").setMessage("Keep the image as it is, or remove its background to make a sticker.").setPositiveButton("Remove background",(d,w)->removeBackground(l)).setNegativeButton("Keep image",null).show();});}catch(Exception e){handler.post(()->{busy=false;if(!isDestroyed())imageError("Could not import this image. Try a PNG, JPEG, or WebP.");});}});
    }
    private void importDepthImage(android.net.Uri uri){
        Context app=getApplicationContext();busy=true;Toast.makeText(this,"Importing depth photo…",Toast.LENGTH_SHORT).show();worker.execute(()->{try{String name=ImageAssets.importImage(app,uri);boolean transparent=ImageAssets.hasTransparency(app,name);AodState.prefs(app).edit().putString("depth_original",name).putString("depth_subject",transparent?name:"").putLong("asset_revision",System.nanoTime()).apply();handler.post(()->{busy=false;if(isDestroyed())return;canvas.refreshTemplateAssets();showDepthProperties();AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle("Depth photo added");if(transparent)dialog.setMessage("The transparent image is ready above the live clock; its full frame also forms the backdrop.").setPositiveButton("Done",null);else dialog.setMessage("The original now forms the backdrop. Create a subject cutout for the full clock-overlap effect.").setPositiveButton("Create cutout",(d,w)->removeDepthBackground()).setNegativeButton("Not now",null);dialog.show();});}catch(Exception e){handler.post(()->{busy=false;if(!isDestroyed())imageError("Could not import this image. Try a PNG, JPEG, or WebP.");});}});
    }
    private void removeDepthBackground(){
        if(busy){Toast.makeText(this,"An image is still processing",Toast.LENGTH_SHORT).show();return;}String original=AodState.depthOriginal(this);if(original.isEmpty()){Toast.makeText(this,"Choose a photo first",Toast.LENGTH_SHORT).show();return;}busy=true;Context app=getApplicationContext();ProgressDialog progress=new ProgressDialog(this);imageProgress=progress;progress.setTitle("Creating depth subject");progress.setMessage("Separating the foreground. First use may download a model through Google Play services.");progress.setCancelable(false);progress.show();
        worker.execute(()->{try{String cutout=ImageAssets.removeBackground(app,original);AodState.prefs(app).edit().putString("depth_subject",cutout).putLong("asset_revision",System.nanoTime()).apply();handler.post(()->{busy=false;if(isDestroyed())return;progress.dismiss();canvas.refreshTemplateAssets();showDepthProperties();Toast.makeText(this,"Depth subject ready. Original backdrop kept.",Toast.LENGTH_SHORT).show();});}catch(Exception e){handler.post(()->{busy=false;if(!isDestroyed()){progress.dismiss();imageError(e instanceof java.io.IOException?e.getMessage():"Background removal needs updated Google Play services and an internet connection for the first model download. The original photo is unchanged.");}});}});
    }
    private void removeBackground(DesignLayer layer){
        if(busy){Toast.makeText(this,"An image is still processing",Toast.LENGTH_SHORT).show();return;}busy=true;
        Context app=getApplicationContext();String id=layer.id,original=layer.originalImage.isEmpty()?layer.text:layer.originalImage;
        ProgressDialog progress=new ProgressDialog(this);imageProgress=progress;progress.setTitle("Removing background");progress.setMessage("Preparing your cutout. First use may download a model through Google Play services.");progress.setCancelable(false);progress.show();
        worker.execute(()->{try{String cutout=ImageAssets.removeBackground(app,original);handler.post(()->{busy=false;if(!isDestroyed())progress.dismiss();java.util.List<DesignLayer> target=isDestroyed()?AodState.layers(app):layers;for(DesignLayer l:target)if(l.id.equals(id)){l.text=cutout;l.originalImage=original;break;}AodState.saveImageResult(app,target);if(!isDestroyed()){save();showProperties();Toast.makeText(this,"Background removed. Original image kept.",Toast.LENGTH_SHORT).show();}});}catch(Exception e){handler.post(()->{busy=false;if(!isDestroyed()){progress.dismiss();imageError(e instanceof java.io.IOException?e.getMessage():"Background removal needs updated Google Play services and an internet connection for the first model download. Your original image is still available; try again shortly.");}});}});
    }
    private void imageError(String message){new AlertDialog.Builder(this).setTitle("Image not changed").setMessage(message).setPositiveButton("OK",null).show();}
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putString("selected",selectedId);out.putStringArrayList("groups",new ArrayList<>(expanded));out.putBoolean("display",display.getVisibility()==View.VISIBLE);}
    private void reloadLayers(){layers=AodState.layers(this);canvas.select(null);canvas.setDesign(layers,true,this::save,this::selectionChanged,this::deleteLayer);canvas.setTemplate(AodState.template(this));for(DesignLayer l:layers)if(l.id.equals(selectedId))canvas.select(l);refreshTemplateUi();}
    @Override protected void onResume(){super.onResume();if(canvas!=null){reloadLayers();canvas.setAnimationActive(editor.getVisibility()==View.VISIBLE);handler.post(tick);}}
    @Override protected void onPause(){handler.removeCallbacks(tick);canvas.setAnimationActive(false);super.onPause();}
    @Override protected void onDestroy(){AodState.prefs(this).unregisterOnSharedPreferenceChangeListener(assetListener);if(imageProgress!=null)imageProgress.dismiss();worker.shutdown();super.onDestroy();}
}
