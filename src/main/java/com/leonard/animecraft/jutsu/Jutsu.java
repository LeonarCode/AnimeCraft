package com.leonard.animecraft.jutsu;

/** Mga teknik na iniipon sa palad. windup = ticks ng pag-iipon; cooldown = ticks mula sa simula ng pag-iipon. */
public enum Jutsu {
    RASENGAN(14, 60),
    CHIDORI(16, 40),
    RASENSHURIKEN(24, 100);

    /** Bilis (blocks bawat tick) at tagal ng sugod; ginagamit ng server at client. */
    public static final double RASENGAN_SPEED = 1.0;
    public static final int RASENGAN_RUSH = 12;
    public static final int RASENGAN_GRIND = 10;
    public static final double CHIDORI_SPEED = 1.7;
    public static final int CHIDORI_RUSH = 9;

    public final int windup;
    public final int cooldown;

    Jutsu(int windup, int cooldown) {
        this.windup = windup;
        this.cooldown = cooldown;
    }
}
