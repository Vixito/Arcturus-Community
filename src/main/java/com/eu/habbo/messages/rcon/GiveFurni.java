package com.eu.habbo.messages.rcon;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.users.HabboItem;
import com.eu.habbo.messages.outgoing.inventory.AddHabboItemComposer;
import com.eu.habbo.messages.outgoing.inventory.InventoryRefreshComposer;
import com.google.gson.Gson;

public class GiveFurni extends RCONMessage<GiveFurni.JSON> {
    public GiveFurni() {
        super(JSON.class);
    }

    @Override
    public void handle(Gson gson, JSON json) {
        if (json.user_id <= 0 || json.item_id <= 0) {
            this.status = RCONMessage.STATUS_ERROR;
            this.message = "invalid_params";
            return;
        }

        Item baseItem = Emulator.getGameEnvironment().getItemManager().getItem(json.item_id);
        if (baseItem == null) {
            this.status = RCONMessage.STATUS_ERROR;
            this.message = "item_not_found";
            return;
        }

        int amount = Math.max(1, Math.min(20, json.count > 0 ? json.count : 1));
        String extra = json.extradata != null ? json.extradata : "";
        Habbo habbo = Emulator.getGameEnvironment().getHabboManager().getHabbo(json.user_id);

        for (int i = 0; i < amount; i++) {
            HabboItem created = Emulator.getGameEnvironment().getItemManager().createItem(json.user_id, baseItem, 0, 0, extra);
            if (created != null && habbo != null) {
                habbo.getInventory().getItemsComponent().addItem(created);
                habbo.getClient().sendResponse(new AddHabboItemComposer(created));
            }
        }

        if (habbo != null) {
            habbo.getClient().sendResponse(new InventoryRefreshComposer());
        }

        this.message = "ok";
    }

    static class JSON {
        public int user_id = -1;
        public int item_id = -1;
        public int count = 1;
        public String extradata = "";
    }
}
