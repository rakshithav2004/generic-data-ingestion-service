package com.example.ingestion.pagination;

/**
 * Supported pagination styles.
 * NONE          - single request returns everything (e.g. fakestoreapi.com/products)
 * PAGE_NUMBER   - increment a ?page= query param until an empty page is returned
 * LINK_HEADER   - follow rel="next" in the HTTP Link header (GitHub-style)
 */
public enum PaginationType {
    NONE,
    PAGE_NUMBER,
    LINK_HEADER
}
