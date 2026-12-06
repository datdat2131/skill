package com.astrax.skillweapon.effect;

import org.bukkit.Color;
import org.bukkit.entity.Display;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Mot khoi trong mo hinh 3D (BlockDisplay hoac ItemDisplay) voi toa do cuc bo. */
public final class Part {

    final Model model;
    final Display display;
    final boolean block;
    final Vector3f center = new Vector3f();
    final Quaternionf rot = new Quaternionf();
    final Vector3f size = new Vector3f(1, 1, 1);
    boolean visible = true;

    Part(Model model, Display display, boolean block) {
        this.model = model;
        this.display = display;
        this.block = block;
    }

    public Part at(float x, float y, float z) {
        center.set(x, y, z);
        model.dirty = true;
        return this;
    }

    public Part at(Vector3f v) {
        return at(v.x, v.y, v.z);
    }

    public Part size(float x, float y, float z) {
        size.set(x, y, z);
        model.dirty = true;
        return this;
    }

    public Part size(float s) {
        return size(s, s, s);
    }

    public Part rot(Quaternionf q) {
        rot.set(q);
        model.dirty = true;
        return this;
    }

    public Part glow(Color color) {
        if (display != null) {
            display.setGlowing(true);
            display.setGlowColorOverride(color);
        }
        return this;
    }

    public Part show(boolean v) {
        visible = v;
        model.dirty = true;
        return this;
    }

    public Vector3f center() {
        return center;
    }

    public Quaternionf rot() {
        return rot;
    }

    public Vector3f size() {
        return size;
    }

    public boolean valid() {
        return display != null && display.isValid();
    }
}
