package com.wardanger.relicsofthefallen.content.boss;

/** Synced combat poses understood by both the server AI and client model. */
public enum FallenKingAnimation {
    NONE(0, 1),
    SLASH(1, 18),
    DASH_WINDUP(2, 10),
    DASH(3, 8),
    LEAP_WINDUP(4, 10),
    LEAP(5, 36),
    SLAM(6, 12),
    CRESCENT_SLASH(7, 28),
    GROUND_STAB(8, 48);

    private final int id;
    private final int duration;

    FallenKingAnimation(int id, int duration) {
        this.id = id;
        this.duration = duration;
    }

    public int id() {
        return id;
    }

    public int duration() {
        return duration;
    }

    public static FallenKingAnimation byId(int id) {
        for (FallenKingAnimation animation : values()) {
            if (animation.id == id) {
                return animation;
            }
        }
        return NONE;
    }
}
