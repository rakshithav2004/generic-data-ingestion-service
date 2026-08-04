package com.example.ingestion.repository;

import com.example.ingestion.model.IngestedRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IngestedRecordRepository extends JpaRepository<IngestedRecord, Long> {
    Optional<IngestedRecord> findBySourceIdAndExternalId(String sourceId, String externalId);
    List<IngestedRecord> findBySourceId(String sourceId);
}
