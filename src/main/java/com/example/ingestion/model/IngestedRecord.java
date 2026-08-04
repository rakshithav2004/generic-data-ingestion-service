package com.example.ingestion.model;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Storage is intentionally source-agnostic: we keep the raw JSON payload
 * rather than mapping into per-source columns/tables. This is what lets one
 * schema hold products from fakestoreapi and issues from GitHub side by
 * side. Downstream consumers that need typed access can parse `payload`
 * with the same JsonPath expressions used at ingest time.
 */
@Entity
@Table(
    name = "ingested_record",
    uniqueConstraints = @UniqueConstraint(columnNames = {"source_id", "external_id"})
)
public class IngestedRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "source_id", nullable = false)
    private String sourceId;

    @Column(name = "external_id", nullable = false)
    private String externalId;

    @Lob
    @Column(name = "payload", columnDefinition = "TEXT", nullable = false)
    private String payload;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSourceId() { return sourceId; }
    public void setSourceId(String sourceId) { this.sourceId = sourceId; }

    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }

    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }

    public Instant getFetchedAt() { return fetchedAt; }
    public void setFetchedAt(Instant fetchedAt) { this.fetchedAt = fetchedAt; }
}
