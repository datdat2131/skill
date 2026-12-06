package com.astrax.skillweapon.effect;

/** Mo hinh 3D gan voi boss (BossModelEffect, BossShapeEffect): co the gio tay/vo canh khi ra chieu va go bo khi thuc tinh. */
public interface BossVisual {

    /** Tao dang tan cong (gio tay, mo ham, rung canh...) trong so tick. */
    void raise(int ticks);

    /** Go mo hinh nay (vd. de thay bang dang thuc tinh). */
    void retire();
}
