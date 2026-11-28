package com.catchaos.game.view;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

import com.catchaos.game.engine.Breed;
import com.catchaos.game.engine.Hat;

/** A small animated portrait of a cat (shop, settings). */
public final class CatPreview extends View {
    private final CatPainter painter = new CatPainter();
    private Breed breed = Breed.GINGER;
    private Hat hat = Hat.NONE;
    private boolean locked;
    private final long start = System.nanoTime();

    public CatPreview(Context c) { super(c); }

    public void set(Breed b, Hat h, boolean locked) {
        breed = b;
        hat = h;
        this.locked = locked;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float t = (System.nanoTime() - start) / 1e9f;
        float s = Math.min(getWidth() / 200f, getHeight() / 210f);
        painter.t = t;
        painter.tail = t * 2f;
        painter.blink = (t % 3.5f) > 3.35f;
        painter.squash = 0;
        if (locked) setAlpha(0.45f);
        else setAlpha(1f);
        painter.draw(c, getWidth() / 2f - 6 * s, getHeight() - 12 * s, s * 0.95f, 1, CatPainter.STARE, breed, hat);
        postInvalidateDelayed(40);
    }
}
