package com.zamcan.codelab;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Isometric terminal and lesson folios, drawn in a shared 100-unit grid. */
final class StudioArt extends View {
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final boolean terminal;
    StudioArt(Context context, boolean terminal) {
        super(context);
        this.terminal = terminal;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    private void face(Canvas canvas, int color, float... xy) {
        path.reset();
        path.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2) path.lineTo(xy[i],xy[i+1]);
        path.close();
        ink.setStyle(Paint.Style.FILL);
        ink.setColor(color);
        canvas.drawPath(path,ink);
    }
    @Override protected void onDraw(Canvas c) {
        c.save();
        c.scale(getWidth()/100f,getHeight()/100f);
        if(terminal) {
            face(c,0xff19776c, 6,27,77,12,94,23,94,78,23,94,6,83);
            face(c,0xff93f5d9, 6,27,77,12,94,23,23,39);
            face(c,0xff45c7ad, 6,27,23,39,23,94,6,83);
            face(c,0xff10283a, 23,39,94,23,94,78,23,94);
            face(c,0xffbaffdf, 34,50,51,59,51,64,34,80,34,72,45,62,34,57);
            face(c,0xffffce67, 57,68,81,63,81,69,57,74);
            face(c,0xffffd975, 14,3,17,11,25,14,17,17,14,25,11,17,3,14,11,11);
        } else {
            face(c,0xff6851b1, 4,56,53,35,96,54,96,73,49,94,4,75);
            face(c,0xffad94ff, 4,56,53,35,96,54,49,76);
            face(c,0xfff5eeff, 49,80,92,61,92,69,49,88);
            face(c,0xff8c6bed, 4,39,53,18,96,37,96,44,49,66,4,46);
            face(c,0xffdccfff, 4,39,53,18,96,37,49,59);
            face(c,0xffffbf64, 30,50,44,56,44,77,37,69,30,71);
            face(c,0xff6243be, 24,36,53,24,78,35,49,48);
            face(c,0xffffcc66, 77,2,80,11,89,14,80,17,77,26,74,17,65,14,74,11);
        }
        c.restore();
    }
}
