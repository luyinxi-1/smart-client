package com.upc.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@ConfigurationProperties(prefix = "proxy")
public class ProxyProperties {
    private String upstream;
    private List<String> whitelist = new ArrayList<>();
    private List<String> alwaysLocal = new ArrayList<>();

    public String getUpstream() { return upstream; }
    public void setUpstream(String upstream) { this.upstream = upstream; }

    public List<String> getWhitelist() { return whitelist; }
    public void setWhitelist(List<String> whitelist) { this.whitelist = whitelist; }

    public List<String> getAlwaysLocal() { return alwaysLocal; }
    public void setAlwaysLocal(List<String> alwaysLocal) { this.alwaysLocal = alwaysLocal; }
}