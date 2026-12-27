package com.vanam.pencildrive.Config;


import io.jsonwebtoken.security.Keys;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "app.crypto")
public class CryptoProperties {

    private String activeKeyVersion;
    private Map<String, String> keys;

    public String getActiveKeyVersion() { return activeKeyVersion; }
    public void setActiveKeyVersion(String activeKeyVersion) { this.activeKeyVersion = activeKeyVersion; }

    public Map<String, String> getKeys() { return keys; }
    public void setKeys(Map<String, String> keys) { this.keys = keys; }
}
