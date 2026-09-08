package com.gv.afterglow;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

/** 13x13 companion preview. The frame intentionally never lights more than 16 dots. */
public final class MatrixView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String scene = "DOTLINE";
    public MatrixView(Context context) { super(context); setContentDescription("13 by 13 Glyph Matrix preview"); }
    public void setScene(String value) { scene = value; invalidate(); }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c); c.drawColor(Color.TRANSPARENT);
        float cell = Math.min(getWidth(), getHeight()) / 13f, radius = cell * .19f;
        boolean[][] on = new boolean[13][13];
        if ("SILENT".equals(scene)) { for (int i=3;i<10;i++) { on[i][i]=true; on[i][12-i]=true; } }
        else if ("ORBIT".equals(scene)) { int[][] dots={{3,5},{3,7},{4,4},{4,8},{5,3},{5,9},{7,3},{7,9},{8,4},{8,8},{9,5},{9,7}}; for(int[] d:dots)on[d[0]][d[1]]=true; on[6][6]=true; }
        else { for (int y=3;y<10;y++) { on[y][4]=true; on[y][8]=true; } on[6][6]=true; on[4][6]=true; }
        for(int y=0;y<13;y++) for(int x=0;x<13;x++) { p.setColor(on[y][x] ? 0xfff4f4f0 : 0xff373737); c.drawCircle((x+.5f)*cell,(y+.5f)*cell,radius,p); }
    }
}
