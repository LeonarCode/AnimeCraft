package com.leonard.animecraft.sword;

/** Mga istilo ng espada. windup = ticks ng pag-iipon bago ang signature move; cooldown = ticks. */
public enum SwordStyle {
    GETSUGA(9, 70),  // Ichigo: Getsuga Tensho
    WATER(4, 90),    // Tanjiro: Constant Flux (water dragon)
    FLAME(8, 80),    // Rengoku: Flame Tiger
    LIGHTNING(6, 70), // Sasuke: Chidori sa espada
    HAGOROMO(6, 60), // Boruto: ihahagis ang espada at lilipat sa binagsakan
    FLASH(0, 0);     // Minato: hiwa lang ng Twin Fang Kunai; nasa KunaiItem at KunaiEntity ang hagis

    public final int windup;
    public final int cooldown;

    SwordStyle(int windup, int cooldown) {
        this.windup = windup;
        this.cooldown = cooldown;
    }

    /** Kidlat ang effect: asul sa Kusanagi, purple sa Hagoromo. */
    public boolean electric() {
        return this == LIGHTNING || this == HAGOROMO;
    }
}
