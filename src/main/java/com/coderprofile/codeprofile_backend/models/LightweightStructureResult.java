package com.coderprofile.codeprofile_backend.models;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
public class LightweightStructureResult {

    private String primaryArchitecture;
    private Double structureQualityScore;

    private List<String> keyComponents; // up to 10 file paths or folder names

    private boolean hasTests;
    private boolean hasReadme;
    private boolean isWellStructured;
}
