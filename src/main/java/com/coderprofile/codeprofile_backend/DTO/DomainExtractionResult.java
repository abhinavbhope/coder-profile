package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import java.util.List;

@Data
public class DomainExtractionResult {
    private boolean success;
    private String message;
    private List<String> domains;
    private Long processingTimeMs;
    private Integer repositoriesAnalyzed;

    // Success constructor
    public static DomainExtractionResult success(List<String> domains, Long processingTimeMs) {
        DomainExtractionResult result = new DomainExtractionResult();
        result.setSuccess(true);
        result.setMessage("Domains extracted successfully");
        result.setDomains(domains);
        result.setProcessingTimeMs(processingTimeMs);
        result.setRepositoriesAnalyzed(domains != null ? domains.size() : 0);
        return result;
    }

    // Error constructor
    public static DomainExtractionResult error(String errorMessage) {
        DomainExtractionResult result = new DomainExtractionResult();
        result.setSuccess(false);
        result.setMessage(errorMessage);
        result.setDomains(List.of());
        result.setProcessingTimeMs(0L);
        result.setRepositoriesAnalyzed(0);
        return result;
    }
}