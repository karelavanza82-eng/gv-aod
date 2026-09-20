package com.gv.afterglow;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;

/** One renderer for editing and the locked screen, including transformed hit targets. */
public final class AodCanvas extends View {
    public interface LayerAction { void run(DesignLayer layer); }
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Map<String, Bitmap> images = new HashMap<>();
    private final Map<String, RectF> bounds = new HashMap<>(), localBounds = new HashMap<>();
    private final Map<String, Matrix> inverses = new HashMap<>();
    private final RectF deleteBounds = new RectF();
    private List<DesignLayer> layers = new ArrayList<>();
    private DesignLayer selected;
    private boolean editing, shift, animationActive = true, deletePressed, moved;
    private String template = AodState.TEMPLATE_CUSTOM;
    private long templateAnimationStarted, batteryReadAt;
    private GScreenRenderer.BatteryInfo batteryInfo;
    private boolean fixedBatteryInfo;
    private String depthBackgroundFile="",depthSubjectFile="";
    private Bitmap depthBackground,depthSubject;
    private int brightness = 34;
    private float dragX, dragY, downX, downY;
    private Runnable change, selection;
    private LayerAction delete;
    private final Runnable frame = () -> { if(isShown() && animationActive) invalidate(); };

    public AodCanvas(Context c) { super(c); setContentDescription("Layout canvas. Tap a layer, drag to move, or tap its delete handle."); }
    public void setDesign(List<DesignLayer> design, boolean editor, Runnable onChange, Runnable onSelection) {
        setDesign(design,editor,onChange,onSelection,null);
    }
    public void setDesign(List<DesignLayer> design, boolean editor, Runnable onChange, Runnable onSelection, LayerAction onDelete) {
        layers=design; editing=editor; change=onChange; selection=onSelection; delete=onDelete;
        brightness=AodState.brightness(getContext()); shift=!editor && AodState.shift(getContext());
        Set<String> used=new HashSet<>();
        for(DesignLayer l:layers) if(l.type.equals("image")) {
            used.add(l.text);
            if(!images.containsKey(l.text)) images.put(l.text,BitmapFactory.decodeFile(new File(getContext().getFilesDir(),l.text).getPath()));
        }
        for(Iterator<Map.Entry<String,Bitmap>> it=images.entrySet().iterator();it.hasNext();) {
            Map.Entry<String,Bitmap> entry=it.next(); if(!used.contains(entry.getKey())) { if(entry.getValue()!=null)entry.getValue().recycle(); it.remove(); }
        }
        invalidate();
    }
    public void select(DesignLayer l) { selected=l; deleteBounds.setEmpty(); invalidate(); }
    public DesignLayer selected() { return selected; }
    public void setTemplate(String value) {
        String next=AodState.TEMPLATE_GSCREEN.equals(value)?AodState.TEMPLATE_GSCREEN:AodState.TEMPLATE_STACKED.equals(value)?AodState.TEMPLATE_STACKED:AodState.TEMPLATE_DEPTH.equals(value)?AodState.TEMPLATE_DEPTH:AodState.TEMPLATE_CUSTOM;
        if(!next.equals(template)){template=next;selected=null;templateAnimationStarted=SystemClock.uptimeMillis();batteryInfo=null;fixedBatteryInfo=false;}
        String description=AodState.TEMPLATE_GSCREEN.equals(template)?"gScreen live charging template preview":AodState.TEMPLATE_STACKED.equals(template)?"Stacked clock template preview":AodState.TEMPLATE_DEPTH.equals(template)?"Depth photo lock-screen template preview":"Custom layout canvas. Tap a layer, drag to move, or tap its delete handle.";
        setContentDescription(description);
        refreshDynamicData();refreshTemplateAssets();invalidate();
    }
    void setBatteryInfoForTest(GScreenRenderer.BatteryInfo value) { batteryInfo=value;fixedBatteryInfo=true;templateAnimationStarted=0; }
    public void refreshDynamicData() {
        if((!AodState.TEMPLATE_GSCREEN.equals(template)&&!AodState.TEMPLATE_STACKED.equals(template))||fixedBatteryInfo)return;
        long now=SystemClock.uptimeMillis();
        if(batteryInfo==null||now-batteryReadAt>=15000){batteryInfo=GScreenRenderer.BatteryInfo.read(getContext());batteryReadAt=now;}
    }
    public void setAnimationActive(boolean active) { animationActive=active; removeCallbacks(frame); if(active)invalidate(); }
    public boolean hasAnimatedLayers() {
        if((AodState.TEMPLATE_GSCREEN.equals(template)||AodState.TEMPLATE_STACKED.equals(template)) && SystemClock.uptimeMillis()-templateAnimationStarted<850)return true;
        for(DesignLayer l:layers) if(!l.type.equals("image") && l.gradient && l.animateGradient)return true;
        return false;
    }
    private String content(DesignLayer l) {
        switch(l.type) {
            case "clock": return new SimpleDateFormat(l.text.equals("12-hour")?"hh:mm a":"HH:mm",Locale.getDefault()).format(new Date());
            case "date": return new SimpleDateFormat("EEE, dd MMM",Locale.getDefault()).format(new Date());
            case "battery": return ((android.os.BatteryManager)getContext().getSystemService(Context.BATTERY_SERVICE)).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)+"%";
            default: return l.text;
        }
    }
    private void gradient(DesignLayer l, RectF box) {
        if(!l.gradient)return;
        float width=Math.max(1,box.width());
        float start=box.left, end=box.right;
        if(l.animateGradient) { float phase=(SystemClock.uptimeMillis()%6000L)/6000f; start-=width; start+=phase*width*2; end=start+width; }
        paint.setShader(new LinearGradient(start,0,Math.max(start+1,end),0,l.gradientStart,l.gradientEnd,Shader.TileMode.MIRROR));
    }
    @Override protected void onDraw(Canvas c) {
        c.drawColor(Color.BLACK); bounds.clear();localBounds.clear();inverses.clear();deleteBounds.setEmpty();
        float w=getWidth(),h=getHeight();
        float drift=shift?(System.currentTimeMillis()/60000%5)-2:0;
        c.save();c.translate(drift,-drift);
        if(AodState.TEMPLATE_GSCREEN.equals(template)) {
            refreshDynamicData();
            float elapsed=templateAnimationStarted==0?1f:Math.min(1f,(SystemClock.uptimeMillis()-templateAnimationStarted)/700f);
            float reveal=1-(float)Math.pow(1-elapsed,3);
            int alpha=editing?255:Math.max(12,brightness*255/100);
            GScreenRenderer.draw(c,w,h,paint,batteryInfo,alpha,reveal,AodState.gScreenColor(getContext()),AodState.infoScale(getContext(),"gscreen_battery_scale"));
            c.restore();
            scheduleFrame();
            return;
        }
        if(AodState.TEMPLATE_STACKED.equals(template)) {
            refreshDynamicData();
            float elapsed=templateAnimationStarted==0?1f:Math.min(1f,(SystemClock.uptimeMillis()-templateAnimationStarted)/700f);
            float reveal=1-(float)Math.pow(1-elapsed,3);
            StackedClockRenderer.draw(c,w,h,paint,StackedClockRenderer.Settings.read(getContext()),batteryInfo,reveal,AodState.infoScale(getContext(),"stacked_date_scale"),AodState.infoScale(getContext(),"stacked_battery_scale"));
            c.restore();
            scheduleFrame();
            return;
        }
        if(AodState.TEMPLATE_DEPTH.equals(template)) {
            DepthLockRenderer.draw(c,w,h,paint,depthBackground,depthSubject,DepthLockRenderer.Settings.read(getContext()),AodState.infoScale(getContext(),"depth_date_scale"));
            c.restore();
            scheduleFrame();
            return;
        }
        HorizonClock.load(getContext());
        for(DesignLayer l:layers) {
            paint.reset();paint.setAntiAlias(true);paint.setColor(l.color);paint.setAlpha(editing?255:Math.max(12,brightness*255/100));
            paint.setTypeface(Typeface.create(l.font,l.type.equals("clock")?Typeface.BOLD:Typeface.NORMAL));
            float x=l.x*w,y=l.y*h,size=l.size*w;
            RectF box; float[] pivot={x,y}; String[] lines=null;float top=0;
            Bitmap bitmap=images.get(l.text);
            boolean customBattery=l.type.equals("battery")&&BatteryFaces.style(l.text)>0;
            boolean customClock=l.type.equals("clock") && ClockFaces.custom(l.text);
            if(l.type.equals("image")) {
                float ih=bitmap==null?size:size*bitmap.getHeight()/bitmap.getWidth();
                box=new RectF(x-size/2,y-ih/2,x+size/2,y+ih/2);
            } else if(customBattery) box=BatteryFaces.bounds(x,y,size);
            else if(customClock) box=ClockFaces.bounds(l.text,x,y,size);
            else {
                paint.setTextSize(size);paint.setTextAlign(l.align.equals("left")?Paint.Align.LEFT:l.align.equals("right")?Paint.Align.RIGHT:Paint.Align.CENTER);
                lines=content(l).split("\n",-1);float max=0;
                for(String line:lines)max=Math.max(max,paint.measureText(line));
                float left=l.align.equals("left")?x:l.align.equals("right")?x-max:x-max/2;
                top=y-lines.length*size*1.2f/2;box=new RectF(left,top,left+Math.max(max,1),top+lines.length*size*1.2f);
                int first=0;while(first<lines.length-1 && lines[first].trim().isEmpty())first++;
                pivot=LayerGeometry.firstLetterCenter(paint,lines[first],x,top+size+first*size*1.2f);
            }
            Matrix transform=LayerGeometry.transform(l,pivot[0],pivot[1]);Matrix inverse=new Matrix();transform.invert(inverse);
            RectF transformed=new RectF(box);transform.mapRect(transformed);
            bounds.put(l.id,transformed);localBounds.put(l.id,box);inverses.put(l.id,inverse);
            c.save();c.concat(transform);
            if(l.type.equals("image")) {if(bitmap!=null){paint.setFilterBitmap(true);c.drawBitmap(bitmap,null,box,paint);}}
            else {
                gradient(l,box);
                if(customBattery)BatteryFaces.draw(c,x,y,size,paint,BatteryFaces.style(l.text),((android.os.BatteryManager)getContext().getSystemService(Context.BATTERY_SERVICE)).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY));
                else if(customClock)ClockFaces.draw(c,l.text,x,y,size,paint,l.dateScale/100f);
                else for(int i=0;i<lines.length;i++)c.drawText(lines[i],x,top+size+i*size*1.2f,paint);
            }
            c.restore();
            if(editing && selected==l && l.type.equals("text")) {
                paint.reset();paint.setColor(0xffff5b48);paint.setAntiAlias(true);c.drawCircle(pivot[0],pivot[1],3,paint);
            }
        }
        c.restore();
        // Handles are drawn above all layers and remain within the visible canvas.
        if(editing && selected!=null && bounds.containsKey(selected.id)) {
            RectF outline=new RectF(bounds.get(selected.id));outline.inset(-6,-6);
            paint.reset();paint.setAntiAlias(true);paint.setColor(0xffff5b48);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2);c.drawRoundRect(outline,5,5,paint);
            float r=16*getResources().getDisplayMetrics().density;
            float tx=DesignLayer.clamp(outline.right+r/2,r,w-r),ty=DesignLayer.clamp(outline.top-r/2,r,h-r);
            deleteBounds.set(tx-r,ty-r,tx+r,ty+r);paint.setStyle(Paint.Style.FILL);c.drawCircle(tx,ty,r,paint);
            paint.setColor(Color.WHITE);paint.setStrokeWidth(3);float d=r*.3f;c.drawLine(tx-d,ty-d,tx+d,ty+d,paint);c.drawLine(tx+d,ty-d,tx-d,ty+d,paint);
        }
        scheduleFrame();
    }
    private void scheduleFrame() {
        removeCallbacks(frame);
        if(animationActive && isShown() && hasAnimatedLayers())postDelayed(frame,50);
    }
    public void refreshTemplateAssets(){
        String background=AodState.TEMPLATE_DEPTH.equals(template)?AodState.depthOriginal(getContext()):"";
        String subject=AodState.TEMPLATE_DEPTH.equals(template)?AodState.depthSubject(getContext()):"";
        if(!background.equals(depthBackgroundFile)){if(depthBackground!=null)depthBackground.recycle();depthBackgroundFile=background;depthBackground=decodeSoftBackdrop(background);}
        if(!subject.equals(depthSubjectFile)){if(depthSubject!=null)depthSubject.recycle();depthSubjectFile=subject;depthSubject=decodePrivate(subject);}
    }
    private Bitmap decodePrivate(String name){return name.isEmpty()?null:BitmapFactory.decodeFile(new File(getContext().getFilesDir(),name).getPath());}
    private Bitmap decodeSoftBackdrop(String name){
        Bitmap original=decodePrivate(name);if(original==null)return null;int longest=Math.max(original.getWidth(),original.getHeight());if(longest<=72)return original;
        float scale=72f/longest;Bitmap softened=Bitmap.createScaledBitmap(original,Math.max(1,Math.round(original.getWidth()*scale)),Math.max(1,Math.round(original.getHeight()*scale)),true);original.recycle();return softened;
    }
    @Override protected void onDetachedFromWindow(){removeCallbacks(frame);if(depthBackground!=null)depthBackground.recycle();if(depthSubject!=null)depthSubject.recycle();depthBackground=null;depthSubject=null;depthBackgroundFile="";depthSubjectFile="";super.onDetachedFromWindow();}
    @Override public boolean onTouchEvent(MotionEvent e) {
        if(!editing || !AodState.TEMPLATE_CUSTOM.equals(template))return super.onTouchEvent(e);
        switch(e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX=e.getX();downY=e.getY();moved=false;
                deletePressed=selected!=null && delete!=null && !deleteBounds.isEmpty() && deleteBounds.contains(downX,downY);
                if(!deletePressed) {
                    selected=null;
                    for(int i=layers.size()-1;i>=0;i--) {
                        DesignLayer l=layers.get(i);Matrix inv=inverses.get(l.id);RectF b=localBounds.get(l.id);
                        if(inv==null || b==null)continue;
                        float[] pt={downX,downY};inv.mapPoints(pt);RectF hit=new RectF(b);hit.inset(-12,-12);
                        if(hit.contains(pt[0],pt[1])){selected=l;break;}
                    }
                    if(selected!=null){dragX=downX-selected.x*getWidth();dragY=downY-selected.y*getHeight();}
                    if(selection!=null)selection.run();
                }
                getParent().requestDisallowInterceptTouchEvent(true);invalidate();return true;
            case MotionEvent.ACTION_MOVE:
                if(Math.hypot(e.getX()-downX,e.getY()-downY)>ViewConfiguration.get(getContext()).getScaledTouchSlop())moved=true;
                if(!deletePressed && selected!=null && moved) {
                    selected.x=DesignLayer.clamp((e.getX()-dragX)/getWidth(),.08f,.92f);selected.y=DesignLayer.clamp((e.getY()-dragY)/getHeight(),.08f,.92f);invalidate();
                }return true;
            case MotionEvent.ACTION_UP:
                if(deletePressed && !moved && selected!=null && deleteBounds.contains(e.getX(),e.getY()))delete.run(selected);
                else if(!deletePressed && moved && change!=null)change.run();
                deletePressed=false;getParent().requestDisallowInterceptTouchEvent(false);performClick();return true;
            case MotionEvent.ACTION_CANCEL:
                if(moved && !deletePressed && change!=null)change.run();
                deletePressed=false;getParent().requestDisallowInterceptTouchEvent(false);return true;
            default:return true;
        }
    }
    @Override public boolean performClick(){super.performClick();return true;}
}
