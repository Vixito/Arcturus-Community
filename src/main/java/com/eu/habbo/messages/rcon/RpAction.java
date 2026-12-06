package com.eu.habbo.messages.rcon;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomChatMessageBubbles;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.rooms.RoomUnitStatus;
import com.eu.habbo.habbohotel.rooms.RoomUserRotation;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.messages.outgoing.rooms.users.RoomUserStatusComposer;
import com.google.gson.Gson;

public class RpAction extends RCONMessage<RpAction.JSON> {
    public RpAction() {
        super(JSON.class);
    }

    @Override
    public void handle(Gson gson, JSON json) {
        Habbo habbo = Emulator.getGameEnvironment().getHabboManager().getHabbo(json.user_id);
        if (habbo == null) {
            this.status = HABBO_NOT_FOUND;
            this.message = "offline";
            return;
        }

        Room room = habbo.getHabboInfo().getCurrentRoom();
        RoomUnit unit = habbo.getRoomUnit();

        if (room != null && unit != null) {
            if (json.effect != null) {
                int duration = (json.effect_duration != null && json.effect_duration > 0) ? json.effect_duration : -1;
                room.giveEffect(habbo, json.effect, duration);
            }

            if (json.handitem != null) {
                room.giveHandItem(habbo, json.handitem);
            }

            if (json.posture != null && !json.posture.isEmpty()) {
                String p = json.posture.toLowerCase();
                if ("lay".equals(p)) {
                    unit.stopWalking();
                    unit.removeStatus(RoomUnitStatus.SIT);
                    unit.cmdLay = true;
                    unit.setBodyRotation(RoomUserRotation.values()[unit.getBodyRotation().getValue() - unit.getBodyRotation().getValue() % 2]);
                    unit.setStatus(RoomUnitStatus.LAY, "0.5");
                    room.sendComposer(new RoomUserStatusComposer(unit).compose());
                } else if ("sit".equals(p)) {
                    unit.stopWalking();
                    unit.removeStatus(RoomUnitStatus.LAY);
                    unit.cmdLay = false;
                    unit.cmdSit = true;
                    unit.setStatus(RoomUnitStatus.SIT, "0.5");
                    room.sendComposer(new RoomUserStatusComposer(unit).compose());
                } else if ("stand".equals(p)) {
                    unit.cmdLay = false;
                    unit.cmdSit = false;
                    unit.removeStatus(RoomUnitStatus.LAY);
                    unit.removeStatus(RoomUnitStatus.SIT);
                    room.sendComposer(new RoomUserStatusComposer(unit).compose());
                }
            }

            if (json.freeze_ms != null) {
                if (json.freeze_ms <= 0) {
                    unit.setCanWalk(true);
                } else {
                    unit.stopWalking();
                    unit.setCanWalk(false);
                    int delayMs = Math.min(300000, json.freeze_ms);
                    final Habbo targetHabbo = habbo;
                    Emulator.getThreading().run(() -> {
                        if (targetHabbo.getRoomUnit() != null) {
                            targetHabbo.getRoomUnit().setCanWalk(true);
                        }
                    }, delayMs);
                }
            }
        }

        if (json.message != null && !json.message.isEmpty()) {
            RoomChatMessageBubbles bubble = (json.bubble_id != null && json.bubble_id >= 0)
                ? RoomChatMessageBubbles.getBubble(json.bubble_id)
                : habbo.getHabboStats().chatColor;
            String type = json.talk_type != null ? json.talk_type.toLowerCase() : "talk";
            if ("shout".equals(type)) {
                habbo.shout(json.message, bubble);
            } else if ("whisper".equals(type)) {
                habbo.whisper(json.message, bubble);
            } else {
                habbo.talk(json.message, bubble);
            }
        }
    }

    static class JSON {
        public int user_id;
        public Integer effect;
        public Integer effect_duration;
        public Integer handitem;
        public String posture;
        public Integer freeze_ms;
        public String message;
        public String talk_type;
        public Integer bubble_id;
    }
}
