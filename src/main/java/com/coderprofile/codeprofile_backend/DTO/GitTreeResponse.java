package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
public class GitTreeResponse {
    private String sha;
    private String url;
    private List<GitTreeItem> tree;
    private boolean truncated;
}