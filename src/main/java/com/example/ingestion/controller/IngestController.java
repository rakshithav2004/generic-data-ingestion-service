package com.example.ingestion.controller;

import com.example.ingestion.config.SourcesConfig;
import com.example.ingestion.model.IngestedRecord;
import com.example.ingestion.repository.IngestedRecordRepository;
import com.example.ingestion.service.IngestionService;
import com.example.ingestion.controller.dto.IngestResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

@RestController
@RequestMapping("/api/ingest")
@Tag(name = "Ingestion API", description = "Endpoints to trigger data ingestion")
public class IngestController {

    private final IngestionService ingestionService;
    private final SourcesConfig sourcesConfig;
    private final IngestedRecordRepository repository;

    public IngestController(IngestionService ingestionService,
                            SourcesConfig sourcesConfig,
                            IngestedRecordRepository repository) {
        this.ingestionService = ingestionService;
        this.sourcesConfig = sourcesConfig;
        this.repository = repository;
    }

    @Operation(
            summary = "List configured sources",
            description = "Returns all configured source IDs available for ingestion."
    )
    @ApiResponse(responseCode = "200", description = "Sources retrieved successfully")
    @GetMapping("/sources")
    public Set<String> sources() {
        return sourcesConfig.getSources().keySet();
    }

    @Operation(
            summary = "Trigger data ingestion",
            description = "Fetches data from the specified source and stores it in the database."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ingestion completed successfully"),
            @ApiResponse(responseCode = "404", description = "Source not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PostMapping("/ingest/{sourceId}")
    public IngestResult ingest(@PathVariable String sourceId) {
        return ingestionService.ingest(sourceId);
    }

    @Operation(
            summary = "Retrieve ingested records",
            description = "Returns all records stored for the given source."
    )
    @ApiResponse(responseCode = "200", description = "Records retrieved successfully")
    @GetMapping("/records/{sourceId}")
    public List<IngestedRecord> records(@PathVariable String sourceId) {
        return repository.findBySourceId(sourceId);
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<String> handleNotFound(NoSuchElementException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    }
}