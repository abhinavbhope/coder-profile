package com.coderprofile.codeprofile_backend.models;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
public class RepositoryStructure {
    private List<String> sourceDirectories;    // ["src/", "app/", "lib/", "packages/"]
    private List<String> testDirectories;      // ["test/", "spec/", "__tests__/", "tests/"]
    private List<String> configFiles;          // [".github/workflows/", "Dockerfile", "docker-compose.yml"]
    private List<String> documentationFiles;   // ["docs/", "README.md", "CONTRIBUTING.md"]
    private List<String> buildFiles;           // ["pom.xml", "build.gradle", "package.json", "Makefile"]
    private List<String> assetDirectories;     // ["public/", "static/", "assets/"]
    private Integer totalFiles;
    private Integer totalFolders;
    private Boolean hasStandardStructure;
    private String primaryArchitecture;        // "MVC", "Microservices", "Monolith", "Component-Based"
    private Double structureQualityScore;      // 0-100
}