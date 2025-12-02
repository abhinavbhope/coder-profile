package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
public class LeetcodeProfileDto {
    private String leetcodeUsername;
    private Integer ranking;
    private Integer reputation;
    private ProblemStatsDto problemStats;
    private List<BeatStatsDto> beatStats;
    private ContestSummaryDto contestSummary;
    private List<ProblemTopicDto> allTopics;
    private ActivityDataDto activityData;

}