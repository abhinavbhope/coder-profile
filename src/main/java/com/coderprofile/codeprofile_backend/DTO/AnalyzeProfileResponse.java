package com.coderprofile.codeprofile_backend.DTO;

import com.coderprofile.codeprofile_backend.models.UserProfile;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AnalyzeProfileResponse {
    private boolean success;
    private String message;
    private UserProfile.ProfileCombination data;
    private String timestamp;

    public static AnalyzeProfileResponse success(String message, UserProfile.ProfileCombination data) {
        return new AnalyzeProfileResponse(true, message, data, LocalDateTime.now().toString());
    }

    public static AnalyzeProfileResponse error(String message) {
        return new AnalyzeProfileResponse(false, message, null, LocalDateTime.now().toString());
    }
}
