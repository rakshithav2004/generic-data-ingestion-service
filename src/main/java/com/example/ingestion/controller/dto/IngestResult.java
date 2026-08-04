package com.example.ingestion.controller.dto;

public record IngestResult(String sourceId, int fetched, int inserted, int updated) {}
