package com.example.ingestion.config;

import com.example.ingestion.auth.AuthType;
import com.example.ingestion.pagination.PaginationType;

/**
 * Everything the ingestion engine needs to know about one data source.
 * A new source is added by writing one of these in application.yml -
 * no Java code changes required.
 */
public class SourceDefinition {

    /** Base URL of the endpoint to poll, e.g. https://api.example.com/items */
    private String baseUrl;

    private AuthType authType = AuthType.NONE;
    /** Header name (for API_KEY_HEADER) or query param name (for API_KEY_QUERY). */
    private String authParamName;
    /** Name of the environment variable holding the secret. Never put secrets in YAML. */
    private String authValueEnv;

    private PaginationType paginationType = PaginationType.NONE;
    private String pageParam = "page";
    private String pageSizeParam;
    private Integer pageSize;
    private Integer maxPages = 10;

    /** JsonPath to the array of records within a single response body. "$" = the root is the array. */
    private String dataPath = "$";
    /** JsonPath, evaluated against a single record, used as the natural/external id for upserts. */
    private String idPath = "$.id";

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public AuthType getAuthType() { return authType; }
    public void setAuthType(AuthType authType) { this.authType = authType; }

    public String getAuthParamName() { return authParamName; }
    public void setAuthParamName(String authParamName) { this.authParamName = authParamName; }

    public String getAuthValueEnv() { return authValueEnv; }
    public void setAuthValueEnv(String authValueEnv) { this.authValueEnv = authValueEnv; }

    public PaginationType getPaginationType() { return paginationType; }
    public void setPaginationType(PaginationType paginationType) { this.paginationType = paginationType; }

    public String getPageParam() { return pageParam; }
    public void setPageParam(String pageParam) { this.pageParam = pageParam; }

    public String getPageSizeParam() { return pageSizeParam; }
    public void setPageSizeParam(String pageSizeParam) { this.pageSizeParam = pageSizeParam; }

    public Integer getPageSize() { return pageSize; }
    public void setPageSize(Integer pageSize) { this.pageSize = pageSize; }

    public Integer getMaxPages() { return maxPages; }
    public void setMaxPages(Integer maxPages) { this.maxPages = maxPages; }

    public String getDataPath() { return dataPath; }
    public void setDataPath(String dataPath) { this.dataPath = dataPath; }

    public String getIdPath() { return idPath; }
    public void setIdPath(String idPath) { this.idPath = idPath; }
}
