package com.yourjavaguy.devlens.report;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.yourjavaguy.devlens.github.ChangedFile;
import com.yourjavaguy.devlens.inspect.EndpointChange;
import com.yourjavaguy.devlens.inspect.EntityChange;
import com.yourjavaguy.devlens.inspect.StructuralFacts;

@Component
public class FileRanker {

    private static final double CHARACTERS_PER_TOKEN = 3.5;
    private static final List<String> CONFIGURATION_NAMES =
            List.of("pom.xml", "build.gradle", "build.gradle.kts", "Dockerfile");
    private static final List<String> CONFIGURATION_SUFFIXES =
            List.of(".yml", ".yaml", ".properties", ".toml");

    private final ReportProperties properties;

    public FileRanker(ReportProperties properties) {
        this.properties = properties;
    }

    public RankedPatches rank(List<ChangedFile> files, StructuralFacts facts) {
        var signalTypes = structurallySignificantTypes(facts);
        var ordered = files.stream()
                .filter(file -> !file.patch().isBlank())
                .sorted(Comparator.<ChangedFile>comparingInt(file -> tierOf(file, signalTypes))
                        .thenComparing(Comparator.comparingInt(ChangedFile::changedLines).reversed())
                        .thenComparing(ChangedFile::path))
                .toList();

        var budget = properties.maxPromptTokens();
        var rendered = new StringBuilder();
        var included = new ArrayList<String>();
        var dropped = new ArrayList<String>();
        var truncated = new ArrayList<String>();
        var usedTokens = 0;

        for (var file : ordered) {
            var patch = truncatePatch(file.patch());
            var block = renderBlock(file, patch.text(), patch.truncated());
            var cost = estimateTokens(block);
            if (usedTokens + cost > budget) {
                dropped.add(file.path());
                continue;
            }
            rendered.append(block);
            usedTokens += cost;
            included.add(file.path());
            if (patch.truncated()) {
                truncated.add(file.path());
            }
        }

        files.stream()
                .filter(file -> file.patch().isBlank())
                .map(ChangedFile::path)
                .forEach(dropped::add);

        var coverage = new PromptCoverage(List.copyOf(included), List.copyOf(dropped), List.copyOf(truncated),
                usedTokens, budget);
        return new RankedPatches(rendered.toString(), coverage);
    }

    static int estimateTokens(String text) {
        return (int) Math.ceil(text.length() / CHARACTERS_PER_TOKEN);
    }

    private int tierOf(ChangedFile file, Set<String> signalTypes) {
        if (file.isJavaSource() && signalTypes.contains(simpleTypeName(file.path()))) {
            return 0;
        }
        if (file.isFlywayMigration()) {
            return 1;
        }
        if (file.isTest()) {
            return 4;
        }
        if (file.isJavaSource()) {
            return 2;
        }
        if (isConfiguration(file.path())) {
            return 3;
        }
        return 5;
    }

    private static Set<String> structurallySignificantTypes(StructuralFacts facts) {
        var types = new HashSet<String>();
        facts.endpointChanges().stream().map(EndpointChange::declaringType).forEach(types::add);
        facts.entityChanges().stream().map(EntityChange::typeName).forEach(types::add);
        return types;
    }

    private static String simpleTypeName(String path) {
        var name = path.substring(path.lastIndexOf('/') + 1);
        return name.endsWith(".java") ? name.substring(0, name.length() - ".java".length()) : name;
    }

    private static boolean isConfiguration(String path) {
        var name = path.substring(path.lastIndexOf('/') + 1);
        return CONFIGURATION_NAMES.contains(name)
                || CONFIGURATION_SUFFIXES.stream().anyMatch(name::endsWith)
                || name.startsWith("docker-compose");
    }

    private TruncatedPatch truncatePatch(String patch) {
        var lines = patch.lines().toList();
        if (lines.size() <= properties.maxPatchLinesPerFile()) {
            return new TruncatedPatch(patch, false);
        }
        var kept = String.join("\n", lines.subList(0, properties.maxPatchLinesPerFile()));
        return new TruncatedPatch(kept, true);
    }

    private static String renderBlock(ChangedFile file, String patch, boolean truncated) {
        var header = "### %s (%s, +%d/-%d)%s%n".formatted(
                file.path(), file.status().name().toLowerCase(java.util.Locale.ROOT),
                file.additions(), file.deletions(),
                truncated ? " [patch truncated]" : "");
        return header + patch + "\n\n";
    }

    private record TruncatedPatch(String text, boolean truncated) {
    }
}
