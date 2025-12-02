package com.coderprofile.codeprofile_backend.service;

import com.coderprofile.codeprofile_backend.DTO.ProfileEnrichRequest;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class ProfileEnrichProducer {

    private final KafkaTemplate<String, ProfileEnrichRequest> kafkaTemplate;
    private static final String TOPIC = "profile.enrich";

    public void send(ProfileEnrichRequest request) {
        log.info("🚀 KAFKA PRODUCER - Sending enrichment request:");
        log.info("🚀   Topic: {}", TOPIC);
        log.info("🚀   User ID: {}", request.getUserId());
        log.info("🚀   Combination ID: {}", request.getCombinationId());
        log.info("🚀   GitHub: {}", request.getGithubUsername());
        log.info("🚀   LeetCode: {}", request.getLeetcodeUsername());
        log.info("🚀   Is Primary: {}", request.isPrimary());

        try {
            kafkaTemplate.send(TOPIC, request.getUserId(), request);
            log.info("✅ KAFKA PRODUCER - Message sent successfully");
        } catch (Exception error) {
            log.error("❌ KAFKA PRODUCER - Failed to send message: {}", error.getMessage(), error);
        }
    }
}