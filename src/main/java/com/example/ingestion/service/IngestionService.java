package com.example.ingestion.service;

import com.example.ingestion.client.ApiClient;
import com.example.ingestion.config.SourceDefinition;
import com.example.ingestion.config.SourcesConfig;
import com.example.ingestion.model.IngestedRecord;
import com.example.ingestion.repository.IngestedRecordRepository;
import com.example.ingestion.controller.dto.IngestResult;
import com.jayway.jsonpath.JsonPath;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

@Service
public class IngestionService {

    private final SourcesConfig sourcesConfig;
    private final ApiClient apiClient;
    private final IngestedRecordRepository repository;

    public IngestionService(SourcesConfig sourcesConfig, ApiClient apiClient, IngestedRecordRepository repository) {
        this.sourcesConfig = sourcesConfig;
        this.apiClient = apiClient;
        this.repository = repository;
    }

    @Transactional
    public IngestResult ingest(String sourceId) {
        SourceDefinition def = sourcesConfig.getSources().get(sourceId);
        if (def == null) {
            throw new NoSuchElementException("Unknown source id: " + sourceId
                    + ". Configured sources: " + sourcesConfig.getSources().keySet());
        }

        List<String> records = apiClient.fetchAll(def);
        int inserted = 0;
        int updated = 0;

        for (String recordJson : records) {
            String externalId = extractExternalId(def, recordJson);
            Optional<IngestedRecord> existing = repository.findBySourceIdAndExternalId(sourceId, externalId);
            if (existing.isPresent()) {
                IngestedRecord rec = existing.get();
                rec.setPayload(recordJson);
                rec.setFetchedAt(Instant.now());
                repository.save(rec);
                updated++;
            } else {
                IngestedRecord rec = new IngestedRecord();
                rec.setSourceId(sourceId);
                rec.setExternalId(externalId);
                rec.setPayload(recordJson);
                rec.setFetchedAt(Instant.now());
                repository.save(rec);
                inserted++;
            }
        }

        return new IngestResult(sourceId, records.size(), inserted, updated);
    }

    private String extractExternalId(SourceDefinition def, String recordJson) {
        try {
            Object id = JsonPath.read(recordJson, def.getIdPath());
            return String.valueOf(id);
        } catch (Exception e) {
            // Source doesn't expose a stable id at idPath - fall back to a random id.
            // This means re-ingesting will duplicate rather than update; flagged in README.
            return UUID.randomUUID().toString();
        }
    }
}
