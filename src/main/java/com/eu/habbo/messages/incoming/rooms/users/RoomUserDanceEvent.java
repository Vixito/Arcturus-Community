package com.eu.habbo.messages.incoming.rooms.users;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.users.DanceType;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.habbohotel.wired.WiredTriggerType;
import com.eu.habbo.messages.incoming.MessageHandler;
import com.eu.habbo.messages.outgoing.rooms.users.RoomUserDanceComposer;
import com.eu.habbo.plugin.events.users.UserIdleEvent;

public class RoomUserDanceEvent extends MessageHandler {
    @Override
    public void handle() throws Exception {
        if (this.client.getHabbo().getHabboInfo().getCurrentRoom() == null)
            return;

        int danceId = this.packet.readInt();
        if (danceId >= 0 && danceId < DanceType.values().length) {
            if (this.client.getHabbo().getRoomUnit().isInRoom()) {

                Habbo habbo = this.client.getHabbo();

                if (this.client.getHabbo().getRoomUnit().getCacheable().get("control") != null) {
                    habbo = (Habbo) this.client.getHabbo().getRoomUnit().getCacheable().get("control");

                    if (habbo.getHabboInfo().getCurrentRoom() != this.client.getHabbo().getHabboInfo().getCurrentRoom()) {
                        habbo.getRoomUnit().getCacheable().remove("controller");
                        this.client.getHabbo().getRoomUnit().getCacheable().remove("control");
                        habbo = this.client.getHabbo();
                    }
                }

                UserIdleEvent event = new UserIdleEvent(this.client.getHabbo(), UserIdleEvent.IdleReason.DANCE, false);
                Emulator.getPluginManager().fireEvent(event);

                if (!event.isCancelled()) {
                    if (!event.idle) {
                        this.client.getHabbo().getHabboInfo().getCurrentRoom().unIdle(habbo);
                    }
                }

                if (danceId >= 5 && !habbo.isRoleplaySession() && !habbo.getHabboStats().hasActiveClub()) {
                    habbo.whisper("Este baile es exclusivo para miembros VIP.", com.eu.habbo.habbohotel.rooms.RoomChatMessageBubbles.ALERT);
                    return;
                }

                if (danceId > 0 && habbo.isRoleplaySession()) {
                    com.eu.habbo.habbohotel.rooms.RoleplaySeparation.RpCharState st =
                        com.eu.habbo.habbohotel.rooms.RoleplaySeparation.getCharacterState(habbo.getHabboInfo().getId());
                    if (st != null) {
                        if (st.isCuffed()) {
                            habbo.whisper("No puedes bailar estando esposado.", com.eu.habbo.habbohotel.rooms.RoomChatMessageBubbles.ALERT);
                            return;
                        }
                        if (st.energy < 5) {
                            habbo.whisper("Estás demasiado agotado para bailar (" + st.energy + " de Energía). Descansa o come algo.", com.eu.habbo.habbohotel.rooms.RoomChatMessageBubbles.ALERT);
                            return;
                        }
                    }
                }

                this.client.getHabbo().getHabboInfo().getCurrentRoom().dance(habbo, DanceType.values()[danceId]);
                if (danceId > 0) {
                    WiredHandler.handle(WiredTriggerType.USER_PERFORMS_ACTION, habbo.getRoomUnit(), this.client.getHabbo().getHabboInfo().getCurrentRoom(), new Object[]{ 8 });
                }
            }
        }
    }
}
