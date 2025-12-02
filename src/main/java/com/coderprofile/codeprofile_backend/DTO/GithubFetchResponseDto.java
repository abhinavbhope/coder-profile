package com.coderprofile.codeprofile_backend.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GithubFetchResponseDto {
    private GithubUserDto user;
    private List<GithubRepoDto> repos;   // ≤15 top-starred
}
