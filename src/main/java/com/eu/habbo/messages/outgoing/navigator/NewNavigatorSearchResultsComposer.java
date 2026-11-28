package com.eu.habbo.messages.outgoing.navigator;

import com.eu.habbo.habbohotel.navigation.SearchResultList;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.messages.ServerMessage;
import com.eu.habbo.messages.outgoing.MessageComposer;
import com.eu.habbo.messages.outgoing.Outgoing;

import java.util.ArrayList;
import java.util.List;

public class NewNavigatorSearchResultsComposer extends MessageComposer {
    private final String searchCode;
    private final String searchQuery;
    private final List<SearchResultList> resultList;
    private final Habbo viewer;

    public NewNavigatorSearchResultsComposer(String searchCode, String searchQuery, List<SearchResultList> resultList) {
        this(searchCode, searchQuery, resultList, null);
    }

    public NewNavigatorSearchResultsComposer(String searchCode, String searchQuery, List<SearchResultList> resultList, Habbo viewer) {
        this.searchCode = searchCode;
        this.searchQuery = searchQuery;
        this.resultList = resultList;
        this.viewer = viewer;
    }

    @Override
    protected ServerMessage composeInternal() {
        this.response.init(Outgoing.NewNavigatorSearchResultsComposer);
        this.response.appendString(this.searchCode);
        this.response.appendString(this.searchQuery);

        // Hotel clásico y Habbten RP no se mezclan: se omiten las listas que solo tenían salas del otro cliente
        List<SearchResultList> visibleLists = new ArrayList<>();
        for (SearchResultList item : this.resultList) {
            if (!item.isEmptiedByRoleplayFilter(this.viewer)) {
                visibleLists.add(item);
            }
        }

        this.response.appendInt(visibleLists.size()); //Count

        for (SearchResultList item : visibleLists) {
            item.serialize(this.response, this.viewer);
        }

        return this.response;
    }


}
