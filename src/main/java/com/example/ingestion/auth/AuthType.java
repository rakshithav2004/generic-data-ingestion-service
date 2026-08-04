package com.example.ingestion.auth;

/**
 * Supported authentication strategies. Adding a new API that uses, say,
 * HMAC-signed requests means adding a case here and in ApiClient#applyAuth,
 * not touching anything else in the ingestion pipeline.
 */
public enum AuthType {
    NONE,
    API_KEY_HEADER,
    API_KEY_QUERY,
    BEARER
}
