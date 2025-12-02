// DashboardService.java
package com.coderprofile.codeprofile_backend.service;

import com.coderprofile.codeprofile_backend.DTO.*;

import java.util.Map;

public interface DashboardService {
    DashboardOverviewDTO getDashboardOverview(String userId);
    GitHubAnalyticsDTO getGitHubAnalytics(String userId);
    LeetCodeAnalyticsDTO getLeetCodeAnalytics(String userId);
    SkillAssessmentDTO getSkillAssessment(String userId);
    Map<String, Object> getChartData(String userId, String chartType);
}