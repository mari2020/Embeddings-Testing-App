package com.example.embeddingsapp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight token estimation utility.
 * This uses a simple heuristic (average characters per token). It's not a real tokenizer,
 * but gives a reasonable approximation for planning chunk sizes and measuring cost.
 */
@Component
public class TokenUtil {

    private static final Logger logger = LoggerFactory.getLogger(TokenUtil.class);

    // heuristic: average characters per token for typical English text. 3-4 is common; 4 is a safe default.
    private static final double DEFAULT_CHARS_PER_TOKEN = 4.0;

    public int estimateTokens(String text) {
        return estimateTokens(text, DEFAULT_CHARS_PER_TOKEN);
    }

    public int estimateTokens(String text, double charsPerToken) {
        if (text == null || text.isEmpty()) return 0;
        if (charsPerToken <= 0) charsPerToken = DEFAULT_CHARS_PER_TOKEN;
        int chars = text.length();
        int estimated = (int) Math.ceil(chars / charsPerToken);
        logger.trace("Estimated tokens for {} chars with ratio {} => {} tokens", chars, charsPerToken, estimated);
        return estimated;
    }

    public List<Integer> estimateTokensForChunks(List<String> chunks) {
        return estimateTokensForChunks(chunks, DEFAULT_CHARS_PER_TOKEN);
    }

    public List<Integer> estimateTokensForChunks(List<String> chunks, double charsPerToken) {
        List<Integer> result = new ArrayList<>();
        for (String chunk : chunks) {
            result.add(estimateTokens(chunk, charsPerToken));
        }
        return result;
    }
}
