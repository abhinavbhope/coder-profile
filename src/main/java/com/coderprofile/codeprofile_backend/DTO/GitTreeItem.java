package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class GitTreeItem {
    private String path;
    private String mode;
    private String type; // "blob" (file) or "tree" (folder)
    private String sha;
    private Integer size;
    private String url;
}
