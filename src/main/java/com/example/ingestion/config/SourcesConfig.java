package com.example.ingestion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "ingestion")
public class SourcesConfig {

    /** sourceId -> definition, populated from ingestion.sources.* in application.yml */
    private Map<String, SourceDefinition> sources = new HashMap<>();

    public Map<String, SourceDefinition> getSources() { return sources; }
    public void setSources(Map<String, SourceDefinition> sources) { this.sources = sources; }
}
