package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class ContestSummaryDto {
    private Integer attendedContestsCount;
    private Double rating;
    private Integer globalRanking;
    private Integer totalParticipants;
    private Double topPercentage;
    private List<ContestDetailDto> contestHistory;
}

