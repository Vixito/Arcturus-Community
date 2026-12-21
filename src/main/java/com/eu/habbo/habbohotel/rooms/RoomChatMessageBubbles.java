package com.eu.habbo.habbohotel.rooms;

public enum RoomChatMessageBubbles {
    NORMAL(0, "", true, true),
    ALERT(1, "", true, true),
    BOT(2, "", true, true),
    RED(3, "", true, true),
    BLUE(4, "", true, true),
    YELLOW(5, "", true, true),
    GREEN(6, "", true, true),
    BLACK(7, "", true, true),
    FORTUNE_TELLER(8, "", false, false),
    ZOMBIE_ARM(9, "", true, false),
    SKELETON(10, "", true, false),
    LIGHT_BLUE(11, "", true, true),
    PINK(12, "", true, true),
    PURPLE(13, "", true, true),
    DARK_YEWLLOW(14, "", true, true),
    DARK_BLUE(15, "", true, true),
    HEARTS(16, "", true, true),
    ROSES(17, "", true, true),
    UNUSED(18, "", true, true), //?
    PIG(19, "", true, true),
    DOG(20, "", true, true),
    BLAZE_IT(21, "", true, true),
    DRAGON(22, "", true, true),
    STAFF(23, "", false, true),
    BATS(24, "", true, false),
    MESSENGER(25, "", true, false),
    STEAMPUNK(26, "", true, false),
    THUNDER(27, "", true, true),
    PARROT(28, "", false, false),
    PIRATE(29, "", false, false),
    BOT_GUIDE(30, "", true, true),
    BOT_RENTABLE(31, "", true, true),
    SCARY_THING(32, "", true, false),
    FRANK(33, "", true, false),
    WIRED(34, "", false, true),
    GOAT(35, "", true, false),
    SANTA(36, "", true, false),
    AMBASSADOR(37, "acc_ambassador", false, true),
    RADIO(38, "", true, false),
    UNKNOWN_39(39, "", true, false),
    UNKNOWN_40(40, "", true, false),
    UNKNOWN_41(41, "", true, false),
    UNKNOWN_42(42, "", true, false),
    UNKNOWN_43(43, "", true, false),
    UNKNOWN_44(44, "", true, false),
    UNKNOWN_45(45, "", true, false),
    CUSTOM_101(101, "", true, true),
    CUSTOM_102(102, "", true, true),
    CUSTOM_103(103, "", true, true),
    CUSTOM_104(104, "", true, true),
    CUSTOM_105(105, "", true, true),
    CUSTOM_106(106, "", true, true),
    CUSTOM_107(107, "", true, true),
    CUSTOM_108(108, "", true, true),
    CUSTOM_109(109, "", true, true),
    CUSTOM_110(110, "", true, true),
    CUSTOM_111(111, "", true, true),
    CUSTOM_112(112, "", true, true),
    CUSTOM_113(113, "", true, true),
    CUSTOM_114(114, "", true, true),
    CUSTOM_115(115, "", true, true),
    CUSTOM_116(116, "", true, true),
    CUSTOM_117(117, "", true, true),
    CUSTOM_118(118, "", true, true),
    CUSTOM_119(119, "", true, true),
    CUSTOM_120(120, "", true, true),
    CUSTOM_121(121, "", true, true),
    CUSTOM_122(122, "", true, true),
    CUSTOM_123(123, "", true, true),
    CUSTOM_124(124, "", true, true),
    CUSTOM_125(125, "", true, true),
    CUSTOM_126(126, "", true, true),
    CUSTOM_127(127, "", true, true),
    CUSTOM_128(128, "", true, true),
    CUSTOM_129(129, "", true, true),
    CUSTOM_130(130, "", true, true),
    CUSTOM_131(131, "", true, true),
    CUSTOM_132(132, "", true, true),
    CUSTOM_133(133, "", true, true),
    CUSTOM_134(134, "", true, true),
    CUSTOM_135(135, "", true, true),
    CUSTOM_136(136, "", true, true),
    CUSTOM_137(137, "", true, true),
    CUSTOM_138(138, "", true, true),
    CUSTOM_139(139, "", true, true),
    CUSTOM_140(140, "", true, true),
    CUSTOM_141(141, "", true, true),
    CUSTOM_142(142, "", true, true),
    CUSTOM_143(143, "", true, true),
    CUSTOM_144(144, "", true, true),
    CUSTOM_145(145, "", true, true),
    CUSTOM_146(146, "", true, true),
    CUSTOM_147(147, "", true, true),
    CUSTOM_148(148, "", true, true),
    CUSTOM_149(149, "", true, true),
    CUSTOM_150(150, "", true, true);

    private final int type;
    private final String permission;
    private final boolean overridable;
    private final boolean triggersTalkingFurniture;

    RoomChatMessageBubbles(int type, String permission, boolean overridable, boolean triggersTalkingFurniture) {
        this.type = type;
        this.permission = permission;
        this.overridable = overridable;
        this.triggersTalkingFurniture = triggersTalkingFurniture;
    }

    private static final java.util.Map<Integer, RoomChatMessageBubbles> BY_TYPE = new java.util.HashMap<>();

    static {
        for (RoomChatMessageBubbles b : values()) {
            BY_TYPE.put(b.type, b);
        }
    }

    public static RoomChatMessageBubbles getBubble(int bubbleId) {
        return BY_TYPE.getOrDefault(bubbleId, NORMAL);
    }

    public int getType() {
        return this.type;
    }

    public String getPermission() {
        return this.permission;
    }

    public boolean isOverridable() {
        return this.overridable;
    }

    public boolean triggersTalkingFurniture() {
        return this.triggersTalkingFurniture;
    }
}
