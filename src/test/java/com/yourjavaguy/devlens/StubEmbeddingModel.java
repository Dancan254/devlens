package com.yourjavaguy.devlens;

import java.util.List;
import java.util.Locale;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

/**
 * Hashes words into buckets so cosine similarity tracks word overlap. Not semantic, but enough for
 * ranking assertions to mean something without requiring Ollama.
 */
public class StubEmbeddingModel implements EmbeddingModel {

    private static final int DIMENSIONS = 768;

    @Override
    public float[] embed(Document document) {
        return embed(document.getText());
    }

    @Override
    public float[] embed(String text) {
        var vector = new float[DIMENSIONS];
        if (text == null || text.isBlank()) {
            vector[0] = 1.0f;
            return vector;
        }
        for (var word : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (word.isBlank()) {
                continue;
            }
            vector[Math.floorMod(word.hashCode(), DIMENSIONS)] += 1.0f;
        }
        return normalize(vector);
    }

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        var embeddings = new java.util.ArrayList<Embedding>();
        var instructions = request.getInstructions();
        for (var index = 0; index < instructions.size(); index++) {
            embeddings.add(new Embedding(embed(instructions.get(index)), index));
        }
        return new EmbeddingResponse(List.copyOf(embeddings));
    }

    @Override
    public int dimensions() {
        return DIMENSIONS;
    }

    private static float[] normalize(float[] vector) {
        var sumOfSquares = 0.0;
        for (var value : vector) {
            sumOfSquares += value * value;
        }
        if (sumOfSquares == 0.0) {
            vector[0] = 1.0f;
            return vector;
        }
        var magnitude = (float) Math.sqrt(sumOfSquares);
        for (var index = 0; index < vector.length; index++) {
            vector[index] /= magnitude;
        }
        return vector;
    }
}
