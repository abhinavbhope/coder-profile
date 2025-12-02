package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ContestDetailDto {
    private String title;
    private long startTime;
    private double rating;
    private int ranking;
    private int problemsSolved;
    private int totalProblems;
    private String trendDirection;
}
