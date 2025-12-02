package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class ActivityDataDto {
    private List<Integer> activeYears;
    private Integer streak;
    private Integer totalActiveDays;
    private Map<String, Integer> submissionCalendar; // date → count
    private List<BadgeDto> dccBadges;
}

