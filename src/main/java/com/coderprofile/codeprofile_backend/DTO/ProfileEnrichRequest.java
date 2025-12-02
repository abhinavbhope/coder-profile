package com.coderprofile.codeprofile_backend.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfileEnrichRequest implements Serializable {
    private String userId;
    private String combinationId;
    private String githubUsername;
    private String leetcodeUsername;
    private String profileName;
    private boolean isPrimary;    // ✅ Added
}
