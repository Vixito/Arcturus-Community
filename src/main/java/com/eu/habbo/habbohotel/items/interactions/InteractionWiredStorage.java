package com.eu.habbo.habbohotel.items.interactions;

import com.eu.habbo.habbohotel.gameclients.GameClient;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomChatMessageBubbles;
import com.eu.habbo.habbohotel.wired.WiredChestManager;

import java.sql.ResultSet;
import java.sql.SQLException;

public class InteractionWiredStorage extends InteractionDefault {
    public InteractionWiredStorage(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public InteractionWiredStorage(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    public void onClick(GameClient client, Room room, Object[] objects) throws Exception {
        if (client == null || client.getHabbo() == null || room == null) {
            return;
        }
        if (room.getOwnerId() == client.getHabbo().getHabboInfo().getId()) {
            int coins = WiredChestManager.getCoins(this);
            int itemsCount = WiredChestManager.getStoredCount(this);
            client.getHabbo().whisper(
                    "Cofre Wired #" + this.getId() + " | Créditos: " + coins + " | Objetos: " + itemsCount,
                    RoomChatMessageBubbles.ALERT
            );
        }
    }
}
