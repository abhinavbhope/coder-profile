package com.coderprofile.codeprofile_backend.DTO;
import com.coderprofile.codeprofile_backend.models.RepositoryStructure;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class StructureAnalysisResponse {
    private Boolean success;
    private RepositoryStructure structure;
    private String errorMessage;
    private Long analysisTimeMs;
}
