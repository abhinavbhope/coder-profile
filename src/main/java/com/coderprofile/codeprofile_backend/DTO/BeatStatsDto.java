package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class BeatStatsDto {
    private String difficulty; // Easy / Medium / Hard
    private Double percentage; // percentile
}
