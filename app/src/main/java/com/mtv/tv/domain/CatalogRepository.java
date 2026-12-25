package com.mtv.tv.domain;

import java.io.IOException;
import java.util.List;

public interface CatalogRepository {
    List<Channel> load(String countryCode) throws IOException;
}
