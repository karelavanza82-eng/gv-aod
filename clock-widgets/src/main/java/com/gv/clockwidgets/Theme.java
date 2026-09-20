package com.gv.clockwidgets;
import android.content.*;
public final class Theme {
 public static final String[] NAMES={"Tube","Petal","Oval ribbon","Floral numerals","Orbit","Classic dial","Flower dial","Stacked blocks","Minimal","Motorcycle · Cruiser","Motorcycle · Bullet","Motorcycle · Café racer","Bicycle · City cycle","Bicycle · Mountain bike","Motorcycle · Chopper"};
 public static final int[][] PALETTES={{0xff222d36,0xffa3bdf0,0xffd2a6c5},{0xff5c8280,0xff99e4e5,0xff65bac5},{0xff076b78,0xffa9cad8,0xff163c40},{0xffd78878,0xffffdac0,0xff914d43},{0xffb7c6ef,0xff283c6b,0xffe4e6f3},{0xff203b29,0xffa6cd91,0xffe97859},{0xffa0cb9e,0xffd4f0ba,0xff7fbc8b},{0xff4b3022,0xffffd9b7,0xffd88673},{0xff143338,0xff8cd8dc,0xff5f9b9c},{0xff171c20,0xffe4d7bd,0xffffa34d},{0xff16261f,0xffe2dfc8,0xffb4d68a},{0xff24202a,0xffe5dde8,0xffef9b86},{0xff16252b,0xffffdfc0,0xffffad91},{0xff101e20,0xffbdd6cf,0xffb7f56a},{0xff211d2c,0xffd1c4e4,0xffc4a1ff}};
 public int face=0,bg=PALETTES[0][0],fg=PALETTES[0][1],accent=PALETTES[0][2]; public boolean hour24=false,date=true,transparent=false;
 public void preset(int n){face=n; bg=PALETTES[n][0];fg=PALETTES[n][1];accent=PALETTES[n][2];}
 public static Theme load(Context c,int id){android.content.SharedPreferences p=c.getSharedPreferences("widgets",0);String k=id+".";Theme t=new Theme();t.face=p.getInt(k+"face",0);t.bg=p.getInt(k+"bg",t.bg);t.fg=p.getInt(k+"fg",t.fg);t.accent=p.getInt(k+"accent",t.accent);t.hour24=p.getBoolean(k+"24",false);t.date=p.getBoolean(k+"date",true);t.transparent=p.getBoolean(k+"transparent",false);return t;}
 public void save(Context c,int id){String k=id+".";c.getSharedPreferences("widgets",0).edit().putInt(k+"face",face).putInt(k+"bg",bg).putInt(k+"fg",fg).putInt(k+"accent",accent).putBoolean(k+"24",hour24).putBoolean(k+"date",date).putBoolean(k+"transparent",transparent).apply();}
}
