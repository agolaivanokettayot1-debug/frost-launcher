package com.frost.launcher;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** White line icons drawn on a 24 x 24 grid. */
public class Icons extends Drawable {
    private String name;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    public Icons(String name) {
        this.name = name;
        p.setColor(Color.WHITE);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.8f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    public void set(String next) {
        name = next;
        invalidateSelf();
    }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        float s = Math.min(b.width(), b.height()) / 24f;
        c.save();
        c.translate(b.exactCenterX() - 12 * s, b.exactCenterY() - 12 * s);
        c.scale(s, s);
        switch (name) {
            case "phone":
                path(c, 6,3, 9,3, 11,8, 8.5f,9.5f, 14.5f,15.5f, 16,13, 21,15, 21,18, 18,21, 12,19, 5,12, 3,6, 6,3); break;
            case "message": path(c, 4,5, 20,5, 20,16, 9,16, 4,20, 4,5); break;
            case "web":
                c.drawCircle(12, 12, 9, p); c.drawOval(8, 3, 16, 21, p); c.drawLine(3, 12, 21, 12, p); break;
            case "camera":
                path(c, 3,8, 7,8, 9,5, 15,5, 17,8, 21,8, 21,19, 3,19, 3,8); c.drawCircle(12, 13, 3.5f, p); break;
            case "photos":
                path(c, 3,5, 21,5, 21,19, 3,19, 3,5); path(c, 3,17, 9,11, 14,16, 17,13, 21,17); break;
            case "music":
                path(c, 9,18, 9,5, 20,3, 20,16); c.drawCircle(6, 18, 3, p); c.drawCircle(17, 16, 3, p); break;
            case "clock": c.drawCircle(12, 12, 9, p); path(c, 12,7, 12,12, 16,14); break;
            case "map": c.drawCircle(12, 9, 2.5f, p); path(c, 12,21, 6,12, 5,9, 7,4.5f, 12,2, 17,4.5f, 19,9, 18,12, 12,21); break;
            case "calendar":
                path(c, 4,5, 20,5, 20,21, 4,21, 4,5); path(c, 4,10, 20,10); path(c, 8,3, 8,7); path(c, 16,3, 16,7); break;
            case "mail": path(c, 3,6, 21,6, 21,18, 3,18, 3,6); path(c, 3,7, 12,14, 21,7); break;
            case "notes": path(c, 5,3, 19,3, 19,21, 5,21, 5,3); path(c, 8,8, 16,8); path(c, 8,12, 16,12); break;
            case "settings":
                path(c, 4,7, 20,7); path(c, 4,17, 20,17); c.drawCircle(9, 7, 2.5f, p); c.drawCircle(15, 17, 2.5f, p); break;
            case "play": path(c, 8,5, 19,12, 8,19, 8,5); break;
            case "pause": path(c, 9,5, 9,19); path(c, 15,5, 15,19); break;
            case "next": path(c, 6,6, 14,12, 6,18, 6,6); path(c, 18,6, 18,18); break;
            case "prev": path(c, 18,6, 10,12, 18,18, 18,6); path(c, 6,6, 6,18); break;
            case "torch": path(c, 7,3, 17,3, 17,7, 15,10, 15,21, 9,21, 9,10, 7,7, 7,3); path(c, 12,12, 12,15); break;
        }
        c.restore();
    }

    private void path(Canvas c, float... v) {
        Path line = new Path();
        line.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) line.lineTo(v[i], v[i + 1]);
        c.drawPath(line, p);
    }

    @Override public void setAlpha(int a) { p.setAlpha(a); }
    @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
