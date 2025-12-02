package com.coderprofile.codeprofile_backend.service;

import com.coderprofile.codeprofile_backend.DTO.ProfileEnrichRequest;
import com.coderprofile.codeprofile_backend.service.ProfileEnrichService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProfileEnrichConsumer {

    private final ProfileEnrichService profileEnrichService;
    private final Set<String> processedRequests = ConcurrentHashMap.newKeySet();

    @KafkaListener(topics = "profile.enrich", groupId = "profile-enrich-group", containerFactory = "kafkaListenerContainerFactory")
    public void consume(ProfileEnrichRequest request) {
        String requestKey = createRequestKey(request);

        log.info("🔔 KAFKA CONSUMER - Received message:");
        log.info("🔔   Requesrts>.\n" +
                "Did you mean to import Archive?\n" +
                "All exports of the module are statically known (It doesn't have dynamic exports). So it's known statically that the requested export doesn't exist.\n" +
                "\n" +
                "\n" +
                "\n" +
                "./src/components/dashboard/TopRepositories.jsx:8:1\n" +
                "Export Architecture doesn't exist in target module\n" +
                "   6 | import { Progress } from \"@/components/ui/progress\";\n" +
                "   7 | import { Accordion, AccordionContent, AccordionItem, AccordionTrigger } from \"@/components/ui/accordion\";\n" +
                ">  8 | import {\n" +
                "     | ^^^^^^^^^\n" +
                ">  9 |     Star,\n" +
                "     | ^^^^^^^^^^\n" +
                "> 10 |     GitFork,\n" +
                "     | ^^^^^^^^^^\n" +
                "> 11 |     Code,\n" +
                "     | ^^^^^^^^^^\n" +
                "> 12 |     Folder,\n" +
                "     | ^^^^^^^^^^\n" +
                "> 13 |     FileText,\n" +
                "     | ^^^^^^^^^^\n" +
                "> 14 |     TestTube,\n" +
                "     | ^^^^^^^^^^\n" +
                "> 15 |     Settings,\n" +
                "     | ^^^^^^^^^^\n" +
                "> 16 |     BookOpen,\n" +
                "     | ^^^^^^^^^^\n" +
                "> 17 |     Search,\n" +
                "     | ^^^^^^^^^^\n" +
                "> 18 |     Grid3X3,\n" +
                "     | ^^^^^^^^^^\n" +
                "> 19 |     ListTree,\n" +
                "     | ^^^^^^^^^^\n" +
                "> 20 |     Architecture\n" +
                "     | ^^^^^^^^^^\n" +
                "> 21 | } from \"lucide-react\";\n" +
                "     | ^^^^^^^^^^^^^^^^^^^^^^^\n" +
                "  22 |\n" +
                "  23 | const GlassmorphicCard = ({ children, className }) => (        \n" +
                "  24 |     <div className={`bg-white/5 backdrop-blur-lg border border-white/10 rounded-2xl shadow-lg ${className}`}>\n" +
                "\n" +
                "The export Architecture was not found in module [project]/node_modules/lucide-react/dist/esm/lucide-react.js [app-ssr] (ecmascript) <exports>.\n" +
                "Did you mean to import Archive?\n" +
                "All exports of the module are statically known (It doesn't have dynamic exports). So it's known statically that the requested export doesn't exist.t Key: {}", requestKey);
        log.info("🔔   User ID: {}", request.getUserId());
        log.info("🔔   Combination ID: {}", request.getCombinationId());
        log.info("🔔   GitHub: {}", request.getGithubUsername());
        log.info("🔔   LeetCode: {}", request.getLeetcodeUsername());
        log.info("🔔   Is Primary: {}", request.isPrimary());
        log.info("🔔   Profile Name: {}", request.getProfileName());

        // Check if this exact request was already processed
        if (processedRequests.contains(requestKey)) {
            log.info("🔄 KAFKA CONSUMER - Skipping duplicate enrichment request: {}", requestKey);
            log.info("🔄 Currently processed requests: {}", processedRequests);
            return;
        }

        try {
            log.info("🔁 KAFKA CONSUMER - Processing enrichment request");
            processedRequests.add(requestKey);

            profileEnrichService.enrich(request);

            log.info("✅ KAFKA CONSUMER - Enrichment completed for userId={} (comboId={})",
                    request.getUserId(), request.getCombinationId());

        } catch (Exception e) {
            log.error("❌ KAFKA CONSUMER - Enrichment failed for userId={} | Error: {}",
                    request.getUserId(), e.getMessage(), e);
            processedRequests.remove(requestKey);
        }
    }

    private String createRequestKey(ProfileEnrichRequest request) {
        return String.format("%s:%s:%s:%s",
                request.getUserId(),
                request.getCombinationId(),
                request.getGithubUsername(),
                request.getLeetcodeUsername());
    }
}