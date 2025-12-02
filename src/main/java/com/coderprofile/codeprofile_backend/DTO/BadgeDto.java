package com.coderprofile.codeprofile_backend.DTO;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class BadgeDto {
    private Long timestamp;
    private String name;
    private String icon;
}
