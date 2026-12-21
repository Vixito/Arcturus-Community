package com.eu.habbo.habbohotel.items.interactions.wired.extra;

import com.eu.habbo.habbohotel.items.Item;
import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredExtraVarFxBoss extends WiredExtraVarFx {
    public WiredExtraVarFxBoss(ResultSet set, Item baseItem) throws SQLException { super(set, baseItem); }
    public WiredExtraVarFxBoss(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) { super(id, userId, item, extradata, limitedStack, limitedSells); }
    @Override public String getFxMode() { return "boss"; }
}
