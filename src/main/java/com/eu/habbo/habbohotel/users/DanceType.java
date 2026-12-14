package com.eu.habbo.habbohotel.users;

public enum DanceType {
    NONE(0),
    HAB_HOP(1),
    POGO_MOGO(2),
    DUCK_FUNK(3),
    THE_ROLLIE(4),
    DESLIZ(5),
    HOMBROS(6),
    REBOTE(7),
    GIRO(8),
    FLEX(9),
    PALMAS_ARRIBA(10),
    MACARENA(11),
    SIX_SEVEN(12),
    PALMAS(13),
    PASO_JAMAL(14),
    ONE_D(15),
    JOHN_CENA(16),
    LA_OLA(17);

    private final int type;

    DanceType(int type) {
        this.type = type;
    }

    public int getType() {
        return this.type;
    }
}
