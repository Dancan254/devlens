package com.yourjavaguy.devlens.narration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yourjavaguy.devlens.analysis.Analysis;
import com.yourjavaguy.devlens.analysis.AnalysisRepository;
import com.yourjavaguy.devlens.analysis.AnalysisStatus;
import com.yourjavaguy.devlens.common.AnalysisNotFoundException;
import com.yourjavaguy.devlens.common.AnalysisNotIndexableException;
import com.yourjavaguy.devlens.common.NarrationUnavailableException;
import com.yourjavaguy.devlens.inspect.StructuralFacts;
import com.yourjavaguy.devlens.narration.dto.NarrationResponse;
import com.yourjavaguy.devlens.report.AnalysisReport;

import tools.jackson.databind.json.JsonMapper;

@Service
public class NarrationService {

    private final AnalysisRepository analysisRepository;
    private final NarrationScriptWriter scriptWriter;
    private final NarrationSynthesiser synthesiser;
    private final JsonMapper jsonMapper;

    public NarrationService(AnalysisRepository analysisRepository, NarrationScriptWriter scriptWriter,
            NarrationSynthesiser synthesiser, JsonMapper jsonMapper) {
        this.analysisRepository = analysisRepository;
        this.scriptWriter = scriptWriter;
        this.synthesiser = synthesiser;
        this.jsonMapper = jsonMapper;
    }

    @Transactional
    public NarrationResponse narrate(UUID analysisId, boolean withAudio) {
        var analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new AnalysisNotFoundException(analysisId));
        if (analysis.getStatus() != AnalysisStatus.COMPLETED) {
            throw new AnalysisNotIndexableException(analysisId, String.valueOf(analysis.getStatus()));
        }
        var report = jsonMapper.readValue(analysis.getReportJson(), AnalysisReport.class);
        var facts = jsonMapper.readValue(analysis.getStructuralFactsJson(), StructuralFacts.class);

        var script = scriptWriter.write(analysis.getRepository(), analysis.getPullRequestNumber(),
                analysis.getTitle(), facts, report);
        analysis.setNarrationScript(script);
        if (withAudio) {
            analysis.setNarrationAudioPath(synthesiser.synthesise(analysisId, script).toString());
        }
        analysisRepository.save(analysis);
        return toResponse(analysis);
    }

    @Transactional(readOnly = true)
    public NarrationResponse find(UUID analysisId) {
        var analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new AnalysisNotFoundException(analysisId));
        if (analysis.getNarrationScript() == null) {
            throw new NarrationUnavailableException(
                    "No narration has been generated for analysis " + analysisId);
        }
        return toResponse(analysis);
    }

    @Transactional(readOnly = true)
    public byte[] readAudio(UUID analysisId) {
        var analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new AnalysisNotFoundException(analysisId));
        var path = analysis.getNarrationAudioPath();
        if (path == null) {
            throw new NarrationUnavailableException(
                    "No narration audio has been generated for analysis " + analysisId);
        }
        try {
            return Files.readAllBytes(Path.of(path));
        }
        catch (IOException exception) {
            throw new NarrationUnavailableException("Could not read the narration audio", exception);
        }
    }

    private static NarrationResponse toResponse(Analysis analysis) {
        var script = analysis.getNarrationScript();
        return new NarrationResponse(
                analysis.getId(),
                analysis.getRepository(),
                analysis.getPullRequestNumber(),
                script,
                script == null ? 0 : script.split("\\s+").length,
                analysis.getNarrationAudioPath() == null
                        ? null
                        : "/api/v1/analyses/%s/narration/audio".formatted(analysis.getId()));
    }
}
