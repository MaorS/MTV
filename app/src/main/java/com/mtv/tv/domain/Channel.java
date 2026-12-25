package com.mtv.tv.domain;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public final class Channel implements Serializable {
    public final String id;
    public final String name;
    public final String sortName;
    public final List<String> categories;
    public final ArrayList<Stream> streams = new ArrayList<>();

    public Channel(String id, String name, List<String> categories) {
        this(id, name, categories, name);
    }

    public Channel(String id, String name, List<String> categories, String sortName) {
        this.id = id;
        this.name = name;
        this.sortName = sortName;
        this.categories = categories;
    }
}
