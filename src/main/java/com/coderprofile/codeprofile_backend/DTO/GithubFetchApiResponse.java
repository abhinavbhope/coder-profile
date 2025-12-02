package com.coderprofile.codeprofile_backend.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// 🆕 For enhanced fetch API response
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GithubFetchApiResponse {
    private Boolean success;
    private String message;
    private ProfileSummary profileSummary;
}
