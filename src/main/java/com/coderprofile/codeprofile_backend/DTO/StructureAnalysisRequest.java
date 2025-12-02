package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class StructureAnalysisRequest {
    private String owner;
    private String repo;
    private String branch; // default: "main"
    private Boolean recursive; // default: true
}

