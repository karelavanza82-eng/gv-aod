package com.gv.afterglow;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;

/** A deliberately small state store: an AOD should be quiet, predictable and cheap to render. */
public final class AodState {
    private static final String FILE = "afterglow_state";
    public static final String TEMPLATE_CUSTOM = "custom";
    public static final String TEMPLATE_GSCREEN = "gscreen";
    public static final String TEMPLATE_STACKED = "stacked";
    public static final String TEMPLATE_DEPTH = "depth";
    public static final String[] TEMPLATES = {TEMPLATE_CUSTOM, TEMPLATE_GSCREEN, TEMPLATE_STACKED, TEMPLATE_DEPTH};
    public static final String[] SCENES = {"DOTLINE", "SILENT", "ORBIT"};
    public static SharedPreferences prefs(Context c) { return c.getSharedPreferences(FILE, Context.MODE_PRIVATE); }
    public static String scene(Context c) { return prefs(c).getString("scene", SCENES[0]); }
    public static int brightness(Context c) { return prefs(c).getInt("brightness", 34); }
    public static boolean shift(Context c) { return prefs(c).getBoolean("shift", true); }
    public static boolean glyph(Context c) { return prefs(c).getBoolean("glyph", true); }
    public static boolean enabled(Context c) { return prefs(c).getBoolean("enabled", false); }
    public static boolean pocket(Context c) { return prefs(c).getBoolean("pocket", true); }
    public static int timeout(Context c) { return prefs(c).getInt("timeout", 30); }
    public static String template(Context c) {
        String saved = prefs(c).getString("template", TEMPLATE_CUSTOM);
        if(TEMPLATE_GSCREEN.equals(saved))return TEMPLATE_GSCREEN;
        if(TEMPLATE_STACKED.equals(saved))return TEMPLATE_STACKED;
        return TEMPLATE_DEPTH.equals(saved) ? TEMPLATE_DEPTH : TEMPLATE_CUSTOM;
    }
    public static void setTemplate(Context c, String template) {
        String saved=TEMPLATE_GSCREEN.equals(template)?TEMPLATE_GSCREEN:TEMPLATE_STACKED.equals(template)?TEMPLATE_STACKED:TEMPLATE_DEPTH.equals(template)?TEMPLATE_DEPTH:TEMPLATE_CUSTOM;
        prefs(c).edit().putString("template", saved).apply();
    }
    public static int gScreenColor(Context c) { return prefs(c).getInt("gscreen_color", 0xffffffff); }
    public static int stackedBackground(Context c) { return prefs(c).getInt("stacked_background", 0xffa2e5e2); }
    public static int stackedAccent(Context c) { return prefs(c).getInt("stacked_accent", 0xff0c6277); }
    public static int stackedScale(Context c) { return prefs(c).getInt("stacked_scale", 100); }
    public static int stackedGap(Context c) { return prefs(c).getInt("stacked_gap", -12); }
    public static boolean stacked24Hour(Context c) { return prefs(c).getBoolean("stacked_24_hour", false); }
    public static boolean stackedDate(Context c) { return prefs(c).getBoolean("stacked_date", true); }
    public static boolean stackedWeather(Context c) { return prefs(c).getBoolean("stacked_weather", true); }
    public static boolean stackedFooter(Context c) { return prefs(c).getBoolean("stacked_footer", true); }
    public static boolean stackedFahrenheit(Context c) { return prefs(c).getBoolean("stacked_fahrenheit", true); }
    public static int stackedTemperature(Context c) { return prefs(c).getInt("stacked_temperature", 80); }
    public static float infoScale(Context c,String key) { return Math.max(50,Math.min(150,prefs(c).getInt(key,100)))/100f; }
    public static String depthOriginal(Context c) { return prefs(c).getString("depth_original", ""); }
    public static String depthSubject(Context c) { return prefs(c).getString("depth_subject", ""); }
    public static int depthClockColor(Context c) { return prefs(c).getInt("depth_clock_color", 0xfff5f5f7); }
    public static int depthSubjectScale(Context c) { return prefs(c).getInt("depth_subject_scale", 125); }
    public static int depthSubjectX(Context c) { return prefs(c).getInt("depth_subject_x", 50); }
    public static int depthSubjectY(Context c) { return prefs(c).getInt("depth_subject_y", 61); }
    public static int depthClockScale(Context c) { return prefs(c).getInt("depth_clock_scale", 100); }
    public static int depthClockHeight(Context c) { return prefs(c).getInt("depth_clock_height", 100); }
    public static int depthHourOffset(Context c) { return prefs(c).getInt("depth_hour_offset", 0); }
    public static int depthMinuteOffset(Context c) { return prefs(c).getInt("depth_minute_offset", 0); }
    public static int depthClockSpacing(Context c) { return prefs(c).getInt("depth_clock_spacing", 0); }
    public static int depthClockY(Context c) { return prefs(c).getInt("depth_clock_y", 35); }
    public static int depthBackdropDim(Context c) { return prefs(c).getInt("depth_backdrop_dim", 58); }
    public static int depthFont(Context c) { return prefs(c).getInt("depth_font", 0); }
    public static boolean depthOutline(Context c) { return prefs(c).getBoolean("depth_outline", true); }
    public static boolean depthDate(Context c) { return prefs(c).getBoolean("depth_date", true); }
    public static boolean depthShortcuts(Context c) { return prefs(c).getBoolean("depth_shortcuts", true); }
    public static List<DesignLayer> layers(Context c) {
        List<DesignLayer> result = new ArrayList<>(); String raw = prefs(c).getString("layers", null);
        if (raw != null) {
            try { JSONArray a = new JSONArray(raw); for (int i=0; i<a.length(); i++) result.add(DesignLayer.from(a.getJSONObject(i))); return result; }
            catch (JSONException ignored) { /* Recover with the default design. */ }
        }
        DesignLayer clock = new DesignLayer("clock", "Digital"); clock.size=.19f; clock.y=.38f; clock.font="monospace"; result.add(clock);
        DesignLayer date = new DesignLayer("date", "Date"); date.size=.04f; date.y=.47f; result.add(date); return result;
    }
    public static void saveLayers(Context c, List<DesignLayer> layers) {
        JSONArray a = new JSONArray();
        try { for (DesignLayer layer : layers) a.put(layer.json()); }
        catch (JSONException e) { throw new IllegalArgumentException("Invalid layout", e); }
        prefs(c).edit().putString("layers", a.toString()).apply();
    }
    public static void saveImageResult(Context c, List<DesignLayer> layers) {
        saveLayers(c,layers);
        prefs(c).edit().putLong("asset_revision",System.nanoTime()).apply();
    }
    public static void save(Context c, String scene, int brightness, boolean shift, boolean glyph) {
        prefs(c).edit().putString("scene", scene).putInt("brightness", brightness).putBoolean("shift", shift).putBoolean("glyph", glyph).apply();
    }
    private AodState() { }
}
