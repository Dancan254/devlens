package com.yourjavaguy.devlens.narration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import com.yourjavaguy.devlens.common.NarrationUnavailableException;

@Component
public class NarrationSynthesiser {

    private static final Logger log = LoggerFactory.getLogger(NarrationSynthesiser.class);

    // Absent unless spring.ai.model.audio.speech is enabled, so narration stays opt-in rather than
    // making a text-to-speech deployment a condition of the application starting.
    private final ObjectProvider<TextToSpeechModel> speechModelProvider;
    private final NarrationProperties properties;

    public NarrationSynthesiser(ObjectProvider<TextToSpeechModel> speechModelProvider,
            NarrationProperties properties) {
        this.speechModelProvider = speechModelProvider;
        this.properties = properties;
    }

    public Path synthesise(UUID analysisId, String script) {
        var speechModel = speechModelProvider.getIfAvailable();
        if (speechModel == null) {
            throw new NarrationUnavailableException(
                    "No text-to-speech model is configured; set spring.ai.model.audio.speech");
        }
        byte[] audio;
        try {
            audio = speechModel.call(script);
        }
        catch (RuntimeException exception) {
            // A missing deployment arrives as a bare 404 from the model client; without this the
            // caller is told only "unexpected error" and has nothing to act on.
            throw new NarrationUnavailableException(
                    "The text-to-speech model rejected the request. Check that the deployment named by "
                            + "spring.ai.openai.audio.speech.model exists: " + exception.getMessage(),
                    exception);
        }
        if (audio == null || audio.length == 0) {
            throw new NarrationUnavailableException("The text-to-speech model returned no audio");
        }
        var target = properties.directory().resolve(analysisId + ".mp3");
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, audio);
        }
        catch (IOException exception) {
            throw new NarrationUnavailableException(
                    "Could not write the narration audio to " + target, exception);
        }
        log.info("Wrote {} bytes of narration for analysis {} to {}", audio.length, analysisId, target);
        return target;
    }
}
