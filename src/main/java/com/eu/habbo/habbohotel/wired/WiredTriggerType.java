package com.eu.habbo.habbohotel.wired;

public enum WiredTriggerType {
    SAY_SOMETHING(0),
    WALKS_ON_FURNI(1),
    WALKS_OFF_FURNI(2),
    AT_GIVEN_TIME(3),
    STATE_CHANGED(4),
    PERIODICALLY(6),
    ENTER_ROOM(7),
    GAME_STARTS(8),
    GAME_ENDS(9),
    SCORE_ACHIEVED(10),
    COLLISION(11),
    PERIODICALLY_LONG(12),
    BOT_REACHED_STF(13),
    BOT_REACHED_AVTR(14),
    VARIABLE_CHANGED(15),
    USER_PERFORMS_ACTION(16),
    ROOM_INITIALIZES(17),
    CLOCK_COUNTER(18),
    STUFF_STATE(20),
    RECEIVE_SIGNAL(21),
    PERIODICALLY_SHORT(22),
    CLICK_FURNI(4),
    CLICK_TILE(4),
    LEAVE_ROOM(7),
    SAY_COMMAND(0),
    IDLES(19),
    UNIDLES(11),
    CUSTOM(13),
    STARTS_DANCING(11),
    STOPS_DANCING(11),
    UI_INPUT(23),
    UI_CLOSED(24),
    CLICK_CONTEXT_MENU(25);

    public final int code;

    WiredTriggerType(int code) {
        this.code = code;
    }
}
