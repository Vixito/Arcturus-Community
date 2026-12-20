package com.eu.habbo.habbohotel.items.interactions.wired.conditions;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.wired.WiredConditionType;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredConditionUiNotOpen extends WiredConditionUiOpen {
    public static final WiredConditionType type = WiredConditionType.UI_NOT_OPEN;

    public WiredConditionUiNotOpen(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredConditionUiNotOpen(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    protected boolean isNegated() {
        return true;
    }

    @Override
    public WiredConditionType getType() {
        return type;
    }
}
