package com.coderprofile.codeprofile_backend.ClientApis;
import com.coderprofile.codeprofile_backend.models.RepositoryStructure;
import lombok.Data;
import java.util.List;

/**
 * Simplified repo data for domain extraction
 */
@Data
public class RepoData {
    private String repoName;
    private String description;
    private List<String> topics;
    private String primaryLanguage;
    private List<String> detectedPatterns;
    private Integer starCount;
    private Double architectureScore;
    private Double testingSetupScore;
    private Boolean hasTests;
    private Boolean hasDockerfile;
    private RepositoryStructure repositoryStructure;
}
