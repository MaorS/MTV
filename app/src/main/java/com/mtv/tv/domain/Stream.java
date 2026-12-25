package com.mtv.tv.domain;

import java.io.Serializable;

public final class Stream implements Serializable {
    public final String url;
    public final String userAgent;
    public final String referrer;

    public Stream(String url, String userAgent, String referrer) {
        this.url = url;
        this.userAgent = userAgent;
        this.referrer = referrer;
    }
}
