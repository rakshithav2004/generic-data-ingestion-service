package com.example.ingestion.client;

import com.example.ingestion.config.SourceDefinition;
import com.example.ingestion.pagination.PaginationType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Talks to an arbitrary REST API described by a SourceDefinition:
 * builds the request (auth applied), walks pagination, retries transient
 * failures, and hands back one JSON string per record. Nothing here knows
 * what "fakestoreapi" or "github" is - that's entirely config-driven.
 */
@Component
public class ApiClient {

    private static final Logger log = LoggerFactory.getLogger(ApiClient.class);
    private static final int MAX_ATTEMPTS = 3;

    private final RestClient restClient = RestClient.builder().build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<String> fetchAll(SourceDefinition def) {
        List<String> allRecords = new ArrayList<>();
        String url = buildInitialUrl(def);
        int page = 1;
        int maxPages = def.getMaxPages() != null ? def.getMaxPages() : 1;

        while (url != null) {
            log.info("Fetching page {} from {}", page, url);
            ResponseEntity<String> response = executeWithRetry(def, url);
            List<String> pageRecords = extractRecords(def, response.getBody());
            allRecords.addAll(pageRecords);

            if (def.getPaginationType() == PaginationType.NONE) break;
            if (pageRecords.isEmpty()) break;
            if (page >= maxPages) {
                log.info("Reached maxPages={} for this run, stopping (more may exist upstream)", maxPages);
                break;
            }

            url = computeNextUrl(def, url, response, page);
            page++;
        }
        return allRecords;
    }

    private String buildInitialUrl(SourceDefinition def) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(def.getBaseUrl());

        if (def.getPaginationType() == PaginationType.PAGE_NUMBER) {
            builder.queryParam(def.getPageParam(), 1);
        }
        if (def.getPageSizeParam() != null && def.getPageSize() != null) {
            builder.queryParam(def.getPageSizeParam(), def.getPageSize());
        }
        if (def.getAuthType() == com.example.ingestion.auth.AuthType.API_KEY_QUERY) {
            String value = resolveAuthValue(def);
            if (value != null) builder.queryParam(def.getAuthParamName(), value);
        }
        return builder.toUriString();
    }

    private ResponseEntity<String> executeWithRetry(SourceDefinition def, String url) {
        RuntimeException lastError = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                RestClient.RequestHeadersSpec<?> req = applyAuth(def, restClient.get().uri(url));
                return req.retrieve().toEntity(String.class);
            } catch (HttpClientErrorException.TooManyRequests e) {
                lastError = e;
                log.warn("429 from {} (attempt {}/{}), backing off", url, attempt, MAX_ATTEMPTS);
                sleep(attempt * 1000L);
            } catch (HttpServerErrorException e) {
                lastError = e;
                log.warn("{} from {} (attempt {}/{}), retrying", e.getStatusCode(), url, attempt, MAX_ATTEMPTS);
                sleep(attempt * 500L);
            } catch (RestClientException e) {
                lastError = e;
                log.warn("Request to {} failed (attempt {}/{}): {}", url, attempt, MAX_ATTEMPTS, e.getMessage());
                sleep(attempt * 300L);
            }
        }
        throw lastError;
    }

    private RestClient.RequestHeadersSpec<?> applyAuth(SourceDefinition def, RestClient.RequestHeadersSpec<?> req) {
        String value = resolveAuthValue(def);
        if (value == null) return req;
        return switch (def.getAuthType()) {
            case API_KEY_HEADER -> req.header(def.getAuthParamName(), value);
            case BEARER -> req.header("Authorization", "Bearer " + value);
            default -> req;
        };
    }

    /** Returns null (i.e. "send unauthenticated") if no env var is configured or it's unset/blank. */
    private String resolveAuthValue(SourceDefinition def) {
        if (def.getAuthType() == com.example.ingestion.auth.AuthType.NONE) return null;
        if (def.getAuthValueEnv() == null) return null;
        String value = System.getenv(def.getAuthValueEnv());
        return (value == null || value.isBlank()) ? null : value;
    }

    private List<String> extractRecords(SourceDefinition def, String body) {
        if (body == null || body.isBlank()) return List.of();
        try {
            Object node = JsonPath.read(body, def.getDataPath());
            List<?> list = (node instanceof List<?> l) ? l : List.of(node);
            List<String> out = new ArrayList<>(list.size());
            for (Object item : list) {
                out.add(objectMapper.writeValueAsString(item));
            }
            return out;
        } catch (Exception e) {
            log.warn("Could not extract records using dataPath '{}': {}", def.getDataPath(), e.getMessage());
            return List.of();
        }
    }

    private String computeNextUrl(SourceDefinition def, String currentUrl, ResponseEntity<String> response, int currentPage) {
        if (def.getPaginationType() == PaginationType.PAGE_NUMBER) {
            return UriComponentsBuilder.fromHttpUrl(currentUrl)
                    .replaceQueryParam(def.getPageParam(), currentPage + 1)
                    .toUriString();
        }
        if (def.getPaginationType() == PaginationType.LINK_HEADER) {
            String link = response.getHeaders().getFirst("Link");
            if (link == null) return null;
            for (String part : link.split(",")) {
                String[] segments = part.split(";");
                if (segments.length < 2) continue;
                String url = segments[0].trim().replaceAll("[<>]", "");
                String rel = segments[1].trim();
                if (rel.contains("rel=\"next\"")) return url;
            }
            return null;
        }
        return null;
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
