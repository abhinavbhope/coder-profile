package com.coderprofile.codeprofile_backend.serviceImpl;

import com.coderprofile.codeprofile_backend.ClientApis.LeetcodeApiClient;
import com.coderprofile.codeprofile_backend.DTO.*;
import com.coderprofile.codeprofile_backend.models.LeetcodeProfile;
import com.coderprofile.codeprofile_backend.models.LeetcodeRating;
import com.coderprofile.codeprofile_backend.repository.LeetcodeProfileRepository;
import com.coderprofile.codeprofile_backend.repository.LeetcodeRatingRepository;
import com.coderprofile.codeprofile_backend.service.LeetcodeProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LeetcodeProfileServiceImpl implements LeetcodeProfileService {

    private final LeetcodeProfileRepository profileRepo;
    private final LeetcodeRatingRepository ratingRepo;
    private final LeetcodeApiClient leetcodeApiClient;

    // ✅ ORIGINAL METHOD - for backward compatibility
    @Override
    public LeetcodeProfileDto getLeetcodeProfile(String userId) {
        // Get all profiles for this user and return the first one
        List<LeetcodeProfile> profiles = profileRepo.findAllByUserId(userId);
        if (profiles.isEmpty()) {
            throw new IllegalStateException("No LeetCode profiles found for user: " + userId);
        }

        // Return the first profile
        LeetcodeProfile profile = profiles.get(0);
        log.info("Using first LeetCode profile for user {}: {}", userId, profile.getLeetcodeUsername());
        return mapProfileToDto(profile);
    }

    // ✅ NEW METHOD - get specific profile by username
    @Override
    public LeetcodeProfileDto getLeetcodeProfile(String userId, String leetcodeUsername) {
        LeetcodeProfile profile = profileRepo.findByUserIdAndLeetcodeUsername(userId, leetcodeUsername)
                .orElseThrow(() -> new IllegalStateException(
                        "LeetCode profile not found for username: " + leetcodeUsername + " and user: " + userId
                ));
        return mapProfileToDto(profile);
    }

    // ✅ ADDED: Get all LeetCode profiles for user
    @Override
    public List<LeetcodeProfileDto> getAllLeetcodeProfiles(String userId) {
        List<LeetcodeProfile> profiles = profileRepo.findAllByUserId(userId);
        if (profiles.isEmpty()) {
            throw new IllegalStateException("No LeetCode profiles found for user: " + userId);
        }

        return profiles.stream()
                .map(this::mapProfileToDto)
                .collect(Collectors.toList());
    }

    @Override
    public LeetcodeRating getLeetcodeRating(String userId) {
        return ratingRepo.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("LeetCode rating not found"));
    }

    @Override
    public void fetchAndSaveLeetcodeProfile(String userId, String leetcodeUsername) {
        Optional<LeetcodeProfile> existingProfile = profileRepo.findByUserIdAndLeetcodeUsername(userId, leetcodeUsername);

        if (existingProfile.isPresent()) {
            log.info("🔄 Refreshing existing LeetCode profile for user: {}, username: {}", userId, leetcodeUsername);
        } else {
            long existingCount = profileRepo.countByUserId(userId);
            if (existingCount >= 5) {
                throw new IllegalStateException("Maximum 5 LeetCode profiles allowed per user");
            }
            log.info("Creating new LeetCode profile for userId: {}, username: {}", userId, leetcodeUsername);
        }

        // Fetch from API with better error handling
        try {
            LeetcodeProfileDto profileDto = leetcodeApiClient.fetchLeetcodeProfile(leetcodeUsername);
            if (profileDto == null) {
                // ✅ Provide more specific error message
                throw new IllegalStateException(
                        "LeetCode API returned no data for username: " + leetcodeUsername +
                                ". This could be due to: 1) Invalid username, 2) LeetCode API rate limiting, 3) Network issues."
                );
            }

            // Use existing profile or create new
            LeetcodeProfile profileEntity = existingProfile.orElseGet(LeetcodeProfile::new);
            updateEntityFromDto(profileEntity, userId, profileDto);
            profileRepo.save(profileEntity);
            log.info("✅ LeetCode profile saved for userId: {}, username: {}", userId, leetcodeUsername);

        } catch (Exception e) {
            // ✅ Catch any exceptions from the API client and re-throw with clear message
            log.error("❌ LeetCode API call failed for {}: {}", leetcodeUsername, e.getMessage());
            throw new IllegalStateException("LeetCode API error: " + e.getMessage());
        }
    }

    // ✅ ADDED: Delete specific LeetCode profile
    @Override
    @Transactional
    public void deleteLeetcodeProfile(String userId, String leetcodeUsername) {
        Optional<LeetcodeProfile> profile = profileRepo.findByUserIdAndLeetcodeUsername(userId, leetcodeUsername);
        if (profile.isPresent()) {
            profileRepo.delete(profile.get());
            log.info("✅ Deleted LeetCode profile for user {}: {}", userId, leetcodeUsername);

            // Also delete associated rating if exists
            try {
                Optional<LeetcodeRating> rating = ratingRepo.findByUserId(userId);
                rating.ifPresent(ratingRepo::delete);
                log.info("✅ Deleted associated LeetCode rating for user: {}", userId);
            } catch (Exception e) {
                log.warn("No LeetCode rating found to delete for user: {}", userId);
            }
        } else {
            throw new IllegalStateException("LeetCode profile not found: " + leetcodeUsername);
        }
    }

    // ✅ ADDED: Get LeetCode rating by specific username
    @Override
    public LeetcodeRating getLeetcodeRating(String userId, String leetcodeUsername) {
        // First verify the profile exists
        profileRepo.findByUserIdAndLeetcodeUsername(userId, leetcodeUsername)
                .orElseThrow(() -> new IllegalStateException(
                        "LeetCode profile not found for username: " + leetcodeUsername
                ));

        // Return the rating (currently stored by userId only)
        return ratingRepo.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("LeetCode rating not found"));
    }

    /* ---------- DTO -> Entity update ---------- */
    private void updateEntityFromDto(LeetcodeProfile entity, String userId, LeetcodeProfileDto dto) {
        entity.setUserId(userId);
        entity.setLeetcodeUsername(dto.getLeetcodeUsername());
        entity.setRanking(dto.getRanking());
        entity.setReputation(dto.getReputation());

        // 1. ProblemStats
        if (dto.getProblemStats() != null) {
            LeetcodeProfile.ProblemStats ps = new LeetcodeProfile.ProblemStats();
            ps.setTotalSolved(dto.getProblemStats().getTotalSolved());
            ps.setEasySolved(dto.getProblemStats().getEasySolved());
            ps.setMediumSolved(dto.getProblemStats().getMediumSolved());
            ps.setHardSolved(dto.getProblemStats().getHardSolved());
            ps.setTotalSubmissions(dto.getProblemStats().getTotalSubmissions());
            ps.setAcceptedSubmissions(dto.getProblemStats().getAcceptedSubmissions());
            entity.setProblemStats(ps);
        }

        // 2. ContestSummary
        if (dto.getContestSummary() != null) {
            LeetcodeProfile.ContestSummary cs = new LeetcodeProfile.ContestSummary();
            cs.setAttendedContestsCount(dto.getContestSummary().getAttendedContestsCount());
            cs.setRating(dto.getContestSummary().getRating());
            cs.setGlobalRanking(dto.getContestSummary().getGlobalRanking());
            cs.setTotalParticipants(dto.getContestSummary().getTotalParticipants());
            cs.setTopPercentage(dto.getContestSummary().getTopPercentage());
            entity.setContestSummary(cs);
        }

        // 3. BeatStats
        if (dto.getBeatStats() != null) {
            List<LeetcodeProfile.BeatStats> bsList = dto.getBeatStats().stream()
                    .map(b -> {
                        LeetcodeProfile.BeatStats bs = new LeetcodeProfile.BeatStats();
                        bs.setDifficulty(b.getDifficulty());
                        bs.setPercentage(b.getPercentage());
                        return bs;
                    }).collect(Collectors.toList());
            entity.setBeatStats(bsList);
        }

        // 4. AllTopics
        if (dto.getAllTopics() != null) {
            List<LeetcodeProfile.ProblemTopic> ptList = dto.getAllTopics().stream()
                    .map(t -> {
                        LeetcodeProfile.ProblemTopic pt = new LeetcodeProfile.ProblemTopic();
                        pt.setTopicName(t.getTopicName());
                        pt.setTopicSlug(t.getTopicSlug());
                        pt.setSolvedCount(t.getSolvedCount());
                        return pt;
                    }).collect(Collectors.toList());
            entity.setAllTopics(ptList);
        }

        // 5. ActivityData
        if (dto.getActivityData() != null) {
            LeetcodeProfile.ActivityData ad = new LeetcodeProfile.ActivityData();
            ad.setActiveYears(dto.getActivityData().getActiveYears());
            ad.setStreak(dto.getActivityData().getStreak());
            ad.setTotalActiveDays(dto.getActivityData().getTotalActiveDays());
            ad.setSubmissionCalendar(dto.getActivityData().getSubmissionCalendar());
            if (dto.getActivityData().getDccBadges() != null) {
                List<LeetcodeProfile.Badge> bdList = dto.getActivityData().getDccBadges().stream()
                        .map(b -> {
                            LeetcodeProfile.Badge bd = new LeetcodeProfile.Badge();
                            bd.setTimestamp(b.getTimestamp());
                            bd.setName(b.getName());
                            bd.setIcon(b.getIcon());
                            return bd;
                        }).collect(Collectors.toList());
                ad.setDccBadges(bdList);
            }
            entity.setActivityData(ad);
        }
    }

    /* ---------- ✅ FIXED: Complete Entity -> DTO mapping ---------- */
    private LeetcodeProfileDto mapProfileToDto(LeetcodeProfile p) {
        LeetcodeProfileDto d = new LeetcodeProfileDto();
        d.setLeetcodeUsername(p.getLeetcodeUsername());
        d.setRanking(p.getRanking());
        d.setReputation(p.getReputation());

        // Map ProblemStats
        if (p.getProblemStats() != null) {
            ProblemStatsDto ps = new ProblemStatsDto();
            ps.setTotalSolved(p.getProblemStats().getTotalSolved());
            ps.setEasySolved(p.getProblemStats().getEasySolved());
            ps.setMediumSolved(p.getProblemStats().getMediumSolved());
            ps.setHardSolved(p.getProblemStats().getHardSolved());
            ps.setTotalSubmissions(p.getProblemStats().getTotalSubmissions());
            ps.setAcceptedSubmissions(p.getProblemStats().getAcceptedSubmissions());
            d.setProblemStats(ps);
        }

        // Map ContestSummary
        if (p.getContestSummary() != null) {
            ContestSummaryDto cs = new ContestSummaryDto();
            cs.setAttendedContestsCount(p.getContestSummary().getAttendedContestsCount());
            cs.setRating(p.getContestSummary().getRating());
            cs.setGlobalRanking(p.getContestSummary().getGlobalRanking());
            cs.setTotalParticipants(p.getContestSummary().getTotalParticipants());
            cs.setTopPercentage(p.getContestSummary().getTopPercentage());
            d.setContestSummary(cs);
        }

        // Map BeatStats
        if (p.getBeatStats() != null) {
            List<BeatStatsDto> beatStats = p.getBeatStats().stream()
                    .map(b -> {
                        BeatStatsDto bd = new BeatStatsDto();
                        bd.setDifficulty(b.getDifficulty());
                        bd.setPercentage(b.getPercentage());
                        return bd;
                    }).collect(Collectors.toList());
            d.setBeatStats(beatStats);
        }

        // Map AllTopics
        if (p.getAllTopics() != null) {
            List<ProblemTopicDto> topics = p.getAllTopics().stream()
                    .map(t -> {
                        ProblemTopicDto td = new ProblemTopicDto();
                        td.setTopicName(t.getTopicName());
                        td.setTopicSlug(t.getTopicSlug());
                        td.setSolvedCount(t.getSolvedCount());
                        return td;
                    }).collect(Collectors.toList());
            d.setAllTopics(topics);
        }

        // Map ActivityData
        if (p.getActivityData() != null) {
            ActivityDataDto ad = new ActivityDataDto();
            ad.setActiveYears(p.getActivityData().getActiveYears());
            ad.setStreak(p.getActivityData().getStreak());
            ad.setTotalActiveDays(p.getActivityData().getTotalActiveDays());
            ad.setSubmissionCalendar(p.getActivityData().getSubmissionCalendar());

            if (p.getActivityData().getDccBadges() != null) {
                List<BadgeDto> badges = p.getActivityData().getDccBadges().stream()
                        .map(b -> {
                            BadgeDto bd = new BadgeDto();
                            bd.setTimestamp(b.getTimestamp());
                            bd.setName(b.getName());
                            bd.setIcon(b.getIcon());
                            return bd;
                        }).collect(Collectors.toList());
                ad.setDccBadges(badges);
            }
            d.setActivityData(ad);
        }

        return d;
    }
}