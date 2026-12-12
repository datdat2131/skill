package com.astrax.skillweapon.skill;

/** Skill tu lam: dung ma thuc thi cua mot skill co san nhung co id va cau hinh (chi so, mau, khoi) rieng. */
public final class AliasSkill implements Skill {

    private final String id;
    private final Skill delegate;

    public AliasSkill(String id, Skill delegate) {
        this.id = id;
        this.delegate = delegate;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public boolean cast(CastContext ctx) {
        return delegate.cast(ctx);
    }
}
