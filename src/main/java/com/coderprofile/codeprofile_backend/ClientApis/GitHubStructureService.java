package com.coderprofile.codeprofile_backend.ClientApis;

import com.coderprofile.codeprofile_backend.models.RepositoryStructure;
import com.coderprofile.codeprofile_backend.DTO.*;
import com.coderprofile.codeprofile_backend.models.RepositoryStructureSummary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GitHubStructureService {

    private final RestTemplate restTemplate;

    @Value("${github.token:}")
    private String githubToken;

    @Value("${app.github.api-timeout:10000}")
    private int apiTimeout;

    /**
     * Analyze repository structure using GitHub Trees API
     */
    public RepositoryStructure analyzeRepositoryStructure(String owner, String repo) {
        long startTime = System.currentTimeMillis();

        try {
            log.info("Analyzing repository structure for {}/{}", owner, repo);

            GitTreeResponse treeResponse = fetchRepositoryTree(owner, repo, "main", true);

            if (treeResponse == null || treeResponse.getTree() == null) {
                log.warn("No tree data received for {}/{}", owner, repo);
                return createDefaultStructure();
            }

            RepositoryStructure structure = parseTreeStructure(treeResponse.getTree(), repo);
            long analysisTime = System.currentTimeMillis() - startTime;

            log.info("Structure analysis completed for {}/{} in {}ms - {} files, {} folders",
                    owner, repo, analysisTime, structure.getTotalFiles(), structure.getTotalFolders());

            return structure;

        } catch (Exception e) {
            log.error("Failed to analyze repository structure for {}/{}: {}", owner, repo, e.getMessage(), e);
            return createDefaultStructure();
        }
    }

    /**
     * Fetch repository tree from GitHub API
     */
    private GitTreeResponse fetchRepositoryTree(String owner, String repo, String branch, boolean recursive) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "CodeProfile-Backend");
            if (githubToken != null && !githubToken.trim().isEmpty()) {
                headers.set("Authorization", "token " + githubToken.trim());
            }
            HttpEntity<String> entity = new HttpEntity<>(headers);

            // Step 1: Get repo info (for default branch)
            String repoUrl = String.format("https://api.github.com/repos/%s/%s", owner, repo);
            ResponseEntity<Map> repoResponse = restTemplate.exchange(repoUrl, HttpMethod.GET, entity, Map.class);

            if (repoResponse.getStatusCode() != HttpStatus.OK || repoResponse.getBody() == null) {
                log.error("Failed to fetch repo metadata for {}/{}: {}", owner, repo, repoResponse.getStatusCode());
                return null;
            }

            branch = repoResponse.getBody().get("default_branch").toString();
            log.info("Using default branch '{}' for {}/{}", branch, owner, repo);

            // Step 2: Get branch details to fetch commit SHA
            String branchUrl = String.format("https://api.github.com/repos/%s/%s/branches/%s", owner, repo, branch);
            ResponseEntity<Map> branchResponse = restTemplate.exchange(branchUrl, HttpMethod.GET, entity, Map.class);

            if (branchResponse.getStatusCode() != HttpStatus.OK || branchResponse.getBody() == null) {
                log.error("Failed to fetch branch info for {}/{}: {}", owner, repo, branchResponse.getStatusCode());
                return null;
            }

            Map commit = (Map) branchResponse.getBody().get("commit");
            if (commit == null || commit.get("sha") == null) {
                log.error("No commit SHA found for {}/{} branch {}", owner, repo, branch);
                return null;
            }

            String sha = commit.get("sha").toString();

            // Step 3: Fetch tree by commit SHA
            String treeUrl = String.format("https://api.github.com/repos/%s/%s/git/trees/%s%s",
                    owner, repo, sha, recursive ? "?recursive=1" : "");

            ResponseEntity<GitTreeResponse> treeResponse =
                    restTemplate.exchange(treeUrl, HttpMethod.GET, entity, GitTreeResponse.class);

            if (treeResponse.getStatusCode() == HttpStatus.OK && treeResponse.getBody() != null) {

                return treeResponse.getBody();
            } else {
                log.error("Tree API failed for {}/{} ({}): {}", owner, repo, branch, treeResponse.getStatusCode());
            }

        } catch (Exception e) {
            log.error("GitHub Tree fetch failed for {}/{}: {}", owner, repo, e.getMessage());
        }

        return null;
    }



    /**
     * Parse tree structure and analyze project organization
     */
    private RepositoryStructure parseTreeStructure(List<GitTreeItem> tree, String repoName) {
        RepositoryStructure structure = new RepositoryStructure();

        List<String> allPaths = tree.stream()
                .map(GitTreeItem::getPath)
                .collect(Collectors.toList());

        // Analyze different aspects of the project structure
        structure.setSourceDirectories(analyzeSourceDirectories(allPaths));
        structure.setTestDirectories(analyzeTestDirectories(allPaths));
        structure.setConfigFiles(analyzeConfigFiles(allPaths));
        structure.setDocumentationFiles(analyzeDocumentationFiles(allPaths));
        structure.setBuildFiles(analyzeBuildFiles(allPaths));
        structure.setAssetDirectories(analyzeAssetDirectories(allPaths));

        // Calculate totals
        structure.setTotalFiles((int) tree.stream()
                .filter(item -> "blob".equals(item.getType()))
                .count());
        structure.setTotalFolders((int) tree.stream()
                .filter(item -> "tree".equals(item.getType()))
                .count());

        // Determine structure quality
        structure.setHasStandardStructure(hasStandardStructure(structure));
        structure.setPrimaryArchitecture(detectArchitecturePattern(structure, allPaths));
        structure.setStructureQualityScore(calculateStructureQuality(structure));

        return structure;
    }

    /**
     * Analyze source code directories
     */
    /**
     * Analyze source code directories - SMART VERSION
     */
    private List<String> analyzeSourceDirectories(List<String> paths) {

        List<String> codeExtensions = List.of(
                "java", "js", "jsx", "ts", "tsx",
                "py", "ipynb", "go", "rb", "php",
                "cpp", "c", "h", "cs", "swift", "kt",
                "rs", "scala", "lua"
        );

        return paths.stream()
                .filter(p -> {

                    // Reject build/dist/node_modules
                    if (p.contains("node_modules") || p.startsWith("dist/") || p.startsWith("build/")) return false;

                    // Typical source folders
                    if (p.startsWith("src/") || p.startsWith("app/") || p.startsWith("lib/")) return true;

                    // Python project structures
                    if (p.startsWith("notebooks/") || p.startsWith("scripts/")) return true;

                    // ML-specific folders
                    if (p.startsWith("models/") || p.startsWith("experiments/")) return true;

                    // Match on file extension
                    for (String ext : codeExtensions) {
                        if (p.toLowerCase().endsWith("." + ext)) return true;
                    }

                    return false;
                })
                .collect(Collectors.toList());
    }


    /**
     * Analyze test directories
     */
    private List<String> analyzeTestDirectories(List<String> paths) {
        List<String> testPatterns = Arrays.asList(
                "test", "spec", "__tests__", "tests", "Testing",
                "src/test", "test/java", "specs", "unit-test", "e2e"
        );

        return paths.stream()
                .filter(path -> testPatterns.stream().anyMatch(pattern -> path.toLowerCase().contains(pattern.toLowerCase())))
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * Analyze configuration files
     */
    private List<String> analyzeConfigFiles(List<String> paths) {

        List<String> configExt = List.of("yaml", "yml", "json", "toml", "ini", "cfg", "env");

        List<String> configNames = List.of(
                "Dockerfile", "docker-compose.yml", "docker-compose.yaml",
                "requirements.txt", "environment.yml", "Pipfile", "Pipfile.lock",
                "poetry.lock", "pyproject.toml",
                "package.json", "tsconfig.json", "next.config.js",
                "webpack.config.js", "vite.config.js",
                "Makefile", "CMakeLists.txt",
                "settings.py", "config.py"
        );

        return paths.stream()
                .filter(p -> {

                    for (String ext : configExt)
                        if (p.toLowerCase().endsWith("." + ext)) return true;

                    for (String name : configNames)
                        if (p.endsWith(name)) return true;

                    if (p.contains("config/") || p.contains("configs/")) return true;

                    return false;
                })
                .collect(Collectors.toList());
    }


    /**
     * Analyze documentation files
     */
    private List<String> analyzeDocumentationFiles(List<String> paths) {
        List<String> docPatterns = List.of(
                "README", "CONTRIBUTING", "LICENSE", "CHANGELOG", "HISTORY", "CODE_OF_CONDUCT",
                "docs/", "documentation/", "guide/", "manual/", "tutorial/",
                "notebooks/", "research/", "paper", "proposal", "design"
        );

        return paths.stream()
                .filter(p ->
                        docPatterns.stream().anyMatch(pattern -> p.toLowerCase().contains(pattern.toLowerCase())) ||
                                p.endsWith(".md") ||
                                p.endsWith(".rst") ||
                                p.endsWith(".txt")
                )
                .collect(Collectors.toList());
    }

    /**
     * Analyze build files
     */
    private List<String> analyzeBuildFiles(List<String> paths) {
        List<String> buildFiles = Arrays.asList(
                "pom.xml", "build.gradle", "build.xml", "package.json", "Makefile",
                "CMakeLists.txt", "requirements.txt", "go.mod", "Cargo.toml",
                "setup.py", "build.sbt", "project.clj", "composer.json", "Gemfile",
                "webpack.config", "rollup.config", "vite.config", "tsconfig.json"
        );

        return paths.stream()
                .filter(path -> buildFiles.stream().anyMatch(buildFile -> path.endsWith("/" + buildFile) || path.equals(buildFile)))
                .collect(Collectors.toList());
    }

    private List<String> analyzeAssetDirectories(List<String> paths) {

        List<String> dataExt = List.of(
                "csv", "xlsx", "xls", "jsonl", "parquet",
                "pkl", "pickle", "joblib"
        );

        List<String> modelExt = List.of(
                "pt", "pth", "onnx", "h5", "pb", "tflite", "sav"
        );

        return paths.stream()
                .filter(p -> {

                    // Dataset folders
                    if (p.startsWith("data/") || p.startsWith("datasets/")) return true;

                    // ML model folders
                    if (p.startsWith("models/") || p.startsWith("checkpoints/")) return true;

                    // Extensions
                    for (String ext : dataExt)
                        if (p.toLowerCase().endsWith("." + ext)) return true;

                    for (String ext : modelExt)
                        if (p.toLowerCase().endsWith("." + ext)) return true;

                    return false;
                })
                .collect(Collectors.toList());
    }


    /**
     * Check if repository has standard structure
     */
    private boolean hasStandardStructure(RepositoryStructure structure) {
        boolean hasSource = !structure.getSourceDirectories().isEmpty();
        boolean hasReasonableSize = structure.getTotalFiles() > 5; // At least some files
        boolean hasDocumentation = !structure.getDocumentationFiles().isEmpty();

        return hasSource && hasReasonableSize;
    }

    /**
     * Detect architecture pattern based on structure
     */
    private String detectArchitecturePattern(RepositoryStructure structure, List<String> allPaths) {
        // Check for microservices patterns
        boolean hasMicroservices = allPaths.stream()
                .anyMatch(path -> path.matches(".*(service|microservice|api-gateway).*"));

        // Check for MVC patterns
        boolean hasMVC = allPaths.stream()
                .anyMatch(path -> path.matches(".*(controller|model|view|service|repository).*"));

        // Check for layered architecture
        boolean hasLayers = structure.getSourceDirectories().stream()
                .anyMatch(dir -> dir.matches(".*(controller|service|repository|model|entity|dto).*"));

        // Check for component-based
        boolean hasComponents = allPaths.stream()
                .anyMatch(path -> path.matches(".*(component|widget|module|feature).*"));

        if (hasMicroservices) return "Microservices";
        if (hasMVC) return "MVC";
        if (hasLayers) return "Layered Architecture";
        if (hasComponents) return "Component-Based";
        if (structure.getSourceDirectories().size() > 2) return "Modular";

        return "Monolithic";
    }

    /**
     * Calculate overall structure quality score (0-100)
     */
    private Double calculateStructureQuality(RepositoryStructure structure) {
        double score = 0.0;

        // Source organization (max 30 points)
        if (!structure.getSourceDirectories().isEmpty()) score += 30;

        // Testing setup (max 25 points)
        if (!structure.getTestDirectories().isEmpty()) score += 25;

        // Documentation (max 20 points)
        if (!structure.getDocumentationFiles().isEmpty()) score += 20;

        // Build & config (max 15 points)
        if (!structure.getBuildFiles().isEmpty() || !structure.getConfigFiles().isEmpty()) score += 15;

        // Standard structure (max 10 points)
        if (structure.getHasStandardStructure()) score += 10;

        return Math.min(score, 100.0); // Cap at 100
    }

    /**
     * Create default structure when analysis fails
     */
    private RepositoryStructure createDefaultStructure() {
        RepositoryStructure structure = new RepositoryStructure();
        structure.setSourceDirectories(new ArrayList<>());
        structure.setTestDirectories(new ArrayList<>());
        structure.setConfigFiles(new ArrayList<>());
        structure.setDocumentationFiles(new ArrayList<>());
        structure.setBuildFiles(new ArrayList<>());
        structure.setAssetDirectories(new ArrayList<>());
        structure.setTotalFiles(0);
        structure.setTotalFolders(0);
        structure.setHasStandardStructure(false);
        structure.setPrimaryArchitecture("Unknown");
        structure.setStructureQualityScore(0.0);
        return structure;
    }
    /**
     * LIGHTWEIGHT REPO ANALYSIS (FAST + SAFE)
     * Only checks root folders + major file types.
     * Never scans full tree = no rate limits, no timeouts.
     */
    /**
     * LIGHTWEIGHT REPO ANALYSIS (AI-driven)
     * Backend only fetches root files.
     * AI decides architecture, components, and key signals.
     */
    public RepositoryStructureSummary analyzeRepositoryStructureLightweight(String owner, String repo) {
        log.info("⚡ LW: Fetching raw repo structure for {}/{}", owner, repo);

        try {
            List<Map<String, Object>> rootItems = fetchRepoRoot(owner, repo);

            // Convert GitHub response → minimal structure
            List<Map<String, Object>> cleanStructure = rootItems.stream()
                    .map(item -> Map.of(
                            "name", item.get("name"),
                            "path", item.get("path"),
                            "type", item.get("type") // "file" or "dir"
                    ))
                    .collect(Collectors.toList());

            RepositoryStructureSummary summary = new RepositoryStructureSummary();
            summary.setRawStructure(cleanStructure);

            // ⬇️ THESE TWO LINES (replace with optimized versions)
            summary.setPrimaryArchitecture(detectPrimaryArchitecture(cleanStructure));
            summary.setKeyComponents(detectImportantComponents(owner, repo, cleanStructure));;

            // AI will fill these later
            summary.setArchitectureAI(null);
            summary.setKeyComponentsAI(null);

            return summary;

        } catch (Exception e) {
            log.error("❌ LW structure failed for {}/{} → {}", owner, repo, e.getMessage());

            RepositoryStructureSummary fallback = new RepositoryStructureSummary();
            fallback.setRawStructure(List.of());
            fallback.setPrimaryArchitecture("Unknown");
            fallback.setKeyComponents(List.of());
            return fallback;
        }
    }





    /**
     * Fetch ONLY root-level repo files/folders.
     * No recursion → extremely fast & safe.
     */
    private List<Map<String, Object>> fetchRepoRoot(String owner, String repo) {
        String url = String.format("https://api.github.com/repos/%s/%s/contents", owner, repo);

        HttpHeaders headers = new HttpHeaders();
        headers.set("User-Agent", "CodeProfile-Backend");

        if (githubToken != null && !githubToken.isBlank()) {
            headers.set("Authorization", "Bearer " + githubToken.trim());
        }

        try {
            ResponseEntity<List> response =
                    restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), List.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return response.getBody();
            }

            log.warn("⚠ Failed root fetch for {}/{} → {}", owner, repo, response.getStatusCode());
        } catch (Exception e) {
            log.warn("⚠ Exception fetching root for {}/{} → {}", owner, repo, e.getMessage());
        }

        return List.of();
    }
    /**
     * Detect architecture type using folder names.
     */
    private String detectPrimaryArchitecture(List<Map<String, Object>> root) {

        Set<String> names = root.stream()
                .map(i -> i.get("name").toString().toLowerCase())
                .collect(Collectors.toSet());

        boolean hasController = names.contains("controller") || names.contains("controllers");
        boolean hasService = names.contains("service") || names.contains("services");
        boolean hasModel = names.contains("model") || names.contains("models");

        boolean hasApi = names.contains("api") || names.contains("routes") || names.contains("endpoints");
        boolean hasComponents = names.contains("components") || names.contains("features");
        boolean hasMultipleApps = names.contains("apps") || names.contains("services");

        if (hasMultipleApps) return "Microservices";
        if (hasController && hasService) return "MVC";
        if (hasApi) return "API-Driven";
        if (hasComponents) return "Component-Based";
        if (hasModel && hasService) return "Layered Architecture";

        return "Monolithic";
    }

    /**
     * Extract meaningful high-level components.
     * This powers AI recommendations.
     */
    private List<String> extractKeyComponents(List<Map<String, Object>> root) {

        List<String> components = new ArrayList<>();

        for (Map<String, Object> item : root) {
            String name = (String) item.get("name");
            String type = (String) item.get("type");

            if (!"dir".equals(type)) continue;

            String lower = name.toLowerCase();

            // Backend folders
            if (List.of("server", "api", "backend", "routes", "controllers", "services")
                    .contains(lower)) {
                components.add(name);
            }

            // Frontend folders
            if (List.of("src", "components", "pages", "app", "client").contains(lower)) {
                components.add(name);
            }

            // Domain modules
            if (lower.contains("module") || lower.contains("core") || lower.contains("common")) {
                components.add(name);
            }
        }

        return components;
    }
    /**
     * Detect important components (improved version)
     * Scans root + 1 level deep (safe, no heavy API calls).
     */
    private List<String> detectImportantComponents(String owner, String repo, List<Map<String, Object>> root) {

        Set<String> important = new LinkedHashSet<>();

        // High-value directory names
        List<String> keywords = List.of(
                "api", "routes", "controllers", "controller", "services", "service",
                "models", "model", "repository", "repositories",
                "components", "component", "pages", "features", "modules",
                "backend", "server", "src", "client", "app",
                "core", "common", "utils", "utilities"
        );

        // 1) Root-level scan
        for (Map<String, Object> item : root) {
            String name = item.get("name").toString().toLowerCase();
            String type = item.get("type").toString();

            if ("dir".equals(type) && keywords.stream().anyMatch(name::equalsIgnoreCase)) {
                important.add(item.get("name").toString());
            }
        }

        // 2) One-level shallow scan
        for (Map<String, Object> item : root) {
            if (!"dir".equals(item.get("type"))) continue;

            String folderName = item.get("name").toString();
            String folderPath = item.get("path").toString();

            List<Map<String, Object>> children =
                    scanSubfoldersShallow(owner, repo, folderPath);

            for (Map<String, Object> child : children) {
                String childName = child.get("name").toString().toLowerCase();

                if (keywords.stream().anyMatch(childName::equalsIgnoreCase)) {
                    important.add(folderName + "/" + child.get("name"));
                }
            }
        }

        return new ArrayList<>(important);
    }

    /**
     * Fetch ONE LEVEL of child directories only (safe, fast).
     * Does NOT recurse further — avoids rate limits.
     */
    private List<Map<String, Object>> scanSubfoldersShallow(String owner, String repo, String folderPath) {
        try {
            String url = String.format(
                    "https://api.github.com/repos/%s/%s/contents/%s",
                    owner, repo, folderPath
            );

            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "CodeProfile-Backend");
            if (githubToken != null && !githubToken.isBlank()) {
                headers.set("Authorization", "Bearer " + githubToken.trim());
            }

            ResponseEntity<List> response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(headers), List.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return ((List<Map<String, Object>>) response.getBody()).stream()
                        .filter(i -> "dir".equals(i.get("type")))
                        .collect(Collectors.toList());
            }

        } catch (Exception e) {
            log.warn("⚠ Shallow scan failed for {}/{} → {}", folderPath, repo, e.getMessage());
        }

        return List.of();
    }






}