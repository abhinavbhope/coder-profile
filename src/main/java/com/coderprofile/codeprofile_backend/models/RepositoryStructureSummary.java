package com.coderprofile.codeprofile_backend.models;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class RepositoryStructureSummary {

    // Root-level structure (cleaned format → name, path, type)
    private List<Map<String, Object>> rawStructure;

    // Backend-detected architecture & components
    private String primaryArchitecture;
    private List<String> keyComponents;

    // AI-enhanced fields (AIMatchingService fills these later)
    private String architectureAI;
    private List<String> keyComponentsAI;
}
