package com.gv.afterglow;

import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;

/** Geometry shared by drawing, hit testing and transformation tests. */
public final class LayerGeometry {
    private LayerGeometry() {}
    public static Matrix transform(DesignLayer layer, float pivotX, float pivotY) {
        Matrix matrix = new Matrix();
        matrix.setScale(layer.flipHorizontal ? -1 : 1, layer.flipVertical ? -1 : 1, pivotX, pivotY);
        matrix.postRotate(layer.rotation, pivotX, pivotY);
        return matrix;
    }
    public static float[] firstLetterCenter(Paint paint, String firstLine, float drawX, float baseline) {
        float width = paint.measureText(firstLine);
        float left = drawX - (paint.getTextAlign() == Paint.Align.CENTER ? width / 2 : paint.getTextAlign() == Paint.Align.RIGHT ? width : 0);
        int offset = 0;
        while (offset < firstLine.length() && Character.isWhitespace(firstLine.codePointAt(offset))) offset += Character.charCount(firstLine.codePointAt(offset));
        if (offset == firstLine.length()) return new float[]{left, baseline};
        int end = offset + Character.charCount(firstLine.codePointAt(offset));
        Rect glyph = new Rect(); paint.getTextBounds(firstLine, offset, end, glyph);
        return new float[]{left + paint.measureText(firstLine.substring(0, offset)) + glyph.exactCenterX(), baseline + glyph.exactCenterY()};
    }
}
