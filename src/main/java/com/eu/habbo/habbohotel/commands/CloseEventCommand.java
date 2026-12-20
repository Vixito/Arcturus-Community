package com.eu.habbo.habbohotel.commands;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.gameclients.GameClient;
import com.eu.habbo.habbohotel.rooms.RoomChatMessageBubbles;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.messages.ServerMessage;
import com.eu.habbo.messages.outgoing.generic.alerts.BubbleAlertComposer;
import gnu.trove.map.hash.THashMap;

import java.util.Map;

public class CloseEventCommand extends Command {
    public CloseEventCommand() {
        super("cmd_closeevent", Emulator.getTexts().getValue("commands.keys.cmd_closeevent", "closeevent;cerrarevento;endevent;finevento").split(";"));
    }

    @Override
    public boolean handle(GameClient gameClient, String[] params) throws Exception {
        if (gameClient.getHabbo().getHabboInfo().getCurrentRoom() == null) {
            gameClient.getHabbo().whisper("Debes estar dentro de la sala del evento para cerrarlo.", RoomChatMessageBubbles.ALERT);
            return true;
        }

        final int roomId = gameClient.getHabbo().getHabboInfo().getCurrentRoom().getId();
        final String roomName = gameClient.getHabbo().getHabboInfo().getCurrentRoom().getName();
        final int closedAt = (int) (System.currentTimeMillis() / 1000L);

        Emulator.getThreading().run(() -> {
            try (java.sql.Connection connection =
                         Emulator.getDatabase().getDataSource().getConnection();
                 java.sql.PreparedStatement statement = connection.prepareStatement(
                         "UPDATE cms_discord_event_queue SET closed_at = ? WHERE room_id = ? AND closed_at IS NULL")) {
                statement.setInt(1, closedAt);
                statement.setInt(2, roomId);
                statement.executeUpdate();
            } catch (Exception exception) {
                Emulator.getLogging().logErrorLine(exception);
            }
        });

        THashMap<String, String> codes = new THashMap<>();
        codes.put("ROOMID", String.valueOf(roomId));
        codes.put("ROOMNAME", roomName);
        ServerMessage msg = new BubbleAlertComposer("hotel.event.closed", codes).compose();

        for (Map.Entry<Integer, Habbo> set : Emulator.getGameEnvironment().getHabboManager().getOnlineHabbos().entrySet()) {
            Habbo habbo = set.getValue();
            if (habbo != null && habbo.getClient() != null) {
                habbo.getClient().sendResponse(msg);
            }
        }

        gameClient.getHabbo().whisper("Evento cerrado en \"" + roomName + "\". El aviso se ha retirado para todos los usuarios.", RoomChatMessageBubbles.ALERT);
        return true;
    }
}
