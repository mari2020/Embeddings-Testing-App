package com.example.embeddingsapp.service;

import com.example.embeddingsapp.model.ChunkingStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ChunkingService {

    private static final Logger logger = LoggerFactory.getLogger(ChunkingService.class);
    private static final int CHUNK_SIZE = 500;
    private static final int OVERLAP = 50;
    private static final int MIN_CHUNK_SIZE = 100; // Minimum size to avoid tiny chunks

    public List<String> chunkText(String text, ChunkingStrategy strategy) {
        if (text == null || text.isEmpty()) {
            logger.warn("Received empty or null text for chunking");
            return new ArrayList<>();
        }

        List<String> chunks;
        switch (strategy) {
            case PARAGRAPH:
                chunks = chunkByParagraph(text);
                break;
            case SENTENCE:
                chunks = chunkBySentence(text);
                break;
            case HYBRID:
                chunks = chunkHybrid(text);
                break;
            case MARKDOWN_HEADER:
                chunks = chunkByMarkdownHeader(text);
                break;
            case FIXED_SIZE:
            default:
                chunks = chunkFixedSize(text);
                break;
        }
        logger.debug("Split text of length {} into {} chunks using strategy {}", text.length(), chunks.size(), strategy);
        return chunks;
    }

    // Default method for backward compatibility
    public List<String> chunkText(String text) {
        return chunkText(text, ChunkingStrategy.FIXED_SIZE);
    }

    /**
     * Chunk text targeting a token count (approximate using charsPerToken heuristic).
     * This is a convenience wrapper that converts token target into a character size
     * and then runs the chosen strategy using that character target.
     */
    public List<String> chunkTextByTokenTarget(String text, ChunkingStrategy strategy, int tokenTarget, double charsPerToken) {
        if (text == null || text.isEmpty()) return new ArrayList<>();
        int charTarget = Math.max(MIN_CHUNK_SIZE, (int) Math.ceil(tokenTarget * charsPerToken));
        logger.debug("chunkTextByTokenTarget: tokenTarget={} charsPerToken={} => charTarget={}", tokenTarget, charsPerToken, charTarget);
        return chunkTextWithCharTarget(text, strategy, charTarget);
    }

    public List<String> chunkTextByTokenTarget(String text, ChunkingStrategy strategy, int tokenTarget) {
        return chunkTextByTokenTarget(text, strategy, tokenTarget, 4.0);
    }

    // Internal helper which performs chunking using a provided character chunk size.
    private List<String> chunkTextWithCharTarget(String text, ChunkingStrategy strategy, int charTarget) {
        if (text == null || text.isEmpty()) return new ArrayList<>();
        List<String> chunks = new ArrayList<>();
        switch (strategy) {
            case PARAGRAPH:
                chunks = chunkByParagraphWithSize(text, charTarget);
                break;
            case SENTENCE:
                chunks = chunkBySentenceWithSize(text, charTarget);
                break;
            case HYBRID:
                chunks = chunkHybridWithSize(text, charTarget);
                break;
            case MARKDOWN_HEADER:
                chunks = chunkByMarkdownHeaderWithSize(text, charTarget);
                break;
            case FIXED_SIZE:
            default:
                chunks = chunkFixedSize(text, charTarget);
                break;
        }
        logger.debug("Split (charTarget={}) text of length {} into {} chunks using strategy {}", charTarget, text.length(), chunks.size(), strategy);
        return chunks;
    }

    private List<String> chunkFixedSize(String text) {
        return chunkFixedSize(text, CHUNK_SIZE);
    }

    private List<String> chunkFixedSize(String text, int chunkSize) {
        List<String> chunks = new ArrayList<>();
        int length = text.length();
        int start = 0;

        while (start < length) {
            int end = Math.min(start + chunkSize, length);
            if (end < length) {
                int lastSpace = text.lastIndexOf(' ', end);
                if (lastSpace > start) {
                    end = lastSpace;
                }
            }
            chunks.add(text.substring(start, end).trim());
            
            if (end == length) {
                break;
            }

            start = Math.max(start + 1, end - OVERLAP); 
        }
        return chunks;
    }

    private List<String> chunkByParagraph(String text) {
        // Split by double newlines
        String[] paragraphs = text.split("\\n\\s*\\n");
        List<String> chunks = new ArrayList<>();
        for (String p : paragraphs) {
            if (!p.trim().isEmpty()) {
                chunks.add(p.trim());
            }
        }
        return chunks;
    }

    // Paragraph variant that respects a chunk size (merges paragraphs into chunks up to chunkSize)
    private List<String> chunkByParagraphWithSize(String text, int chunkSize) {
        String[] paragraphs = text.split("\\n\\s*\\n");
        List<String> chunks = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();
        for (String p : paragraphs) {
            if (p == null || p.trim().isEmpty()) continue;
            if (buffer.length() + p.length() + 2 <= chunkSize) { // +2 for paragraph separators
                if (buffer.length() > 0) buffer.append("\n\n");
                buffer.append(p.trim());
            } else {
                if (buffer.length() > 0) {
                    chunks.add(buffer.toString().trim());
                    buffer.setLength(0);
                }
                if (p.length() <= chunkSize) {
                    buffer.append(p.trim());
                } else {
                    // paragraph itself too large, fall back to fixed-size splitting
                    chunks.addAll(chunkFixedSize(p, chunkSize));
                }
            }
        }
        if (buffer.length() > 0) {
            chunks.add(buffer.toString().trim());
        }
        return chunks;
    }

    private List<String> chunkBySentence(String text) {
        // Split by sentence delimiters (.!?) followed by space or end of string
        String[] sentences = text.split("(?<=[.!?])\\s+");
        List<String> chunks = new ArrayList<>();
        for (String s : sentences) {
            if (!s.trim().isEmpty()) {
                chunks.add(s.trim());
            }
        }
        return chunks;
    }

    // Sentence-based chunking that attempts to group sentences into chunks up to chunkSize
    private List<String> chunkBySentenceWithSize(String text, int chunkSize) {
        String[] sentences = text.split("(?<=[.!?])\\s+");
        List<String> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String s : sentences) {
            if (s == null || s.trim().isEmpty()) continue;
            String trimmed = s.trim();
            if (current.length() + trimmed.length() + 1 <= chunkSize) {
                if (current.length() > 0) current.append(' ');
                current.append(trimmed);
            } else {
                if (current.length() > 0) {
                    chunks.add(current.toString().trim());
                    current.setLength(0);
                }
                if (trimmed.length() > chunkSize) {
                    chunks.addAll(chunkFixedSize(trimmed, chunkSize));
                } else {
                    current.append(trimmed);
                }
            }
        }
        if (current.length() > 0) chunks.add(current.toString().trim());
        return chunks;
    }

    private List<String> chunkHybrid(String text) {
        // 1. Split by Paragraphs first
        List<String> paragraphs = chunkByParagraph(text);
        List<String> finalChunks = new ArrayList<>();
        StringBuilder currentBuffer = new StringBuilder();

        for (String para : paragraphs) {
            // If adding this paragraph keeps us under CHUNK_SIZE, merge it
            if (currentBuffer.length() + para.length() <= CHUNK_SIZE) {
                if (currentBuffer.length() > 0) {
                    currentBuffer.append("\n\n");
                }
                currentBuffer.append(para);
            } else {
                // Current buffer is full enough or next para is too big
                if (currentBuffer.length() > 0) {
                    // If buffer is smaller than MIN_CHUNK_SIZE, we might want to force merge, 
                    // but here we just flush if it's "ready"
                    finalChunks.add(currentBuffer.toString().trim());
                    currentBuffer.setLength(0);
                }

                // If the new paragraph itself is small enough, start a new buffer with it
                if (para.length() <= CHUNK_SIZE) {
                    currentBuffer.append(para);
                } else {
                    // 2. If paragraph is too big, split by sentences with overlap
                    List<String> sentences = chunkBySentence(para);
                    StringBuilder currentChunk = new StringBuilder();
                    
                    for (int i = 0; i < sentences.size(); i++) {
                        String sentence = sentences.get(i);
                        
                        if (currentChunk.length() + sentence.length() > CHUNK_SIZE) {
                            if (currentChunk.length() > 0) {
                                finalChunks.add(currentChunk.toString().trim());
                                
                                // Start new chunk with overlap (previous sentence) if possible
                                // But simpler: just reset and add current sentence
                                // To add overlap: keep the last sentence added?
                                // Let's do a simple overlap: keep the last sentence if it fits
                                String lastSentence = (i > 0) ? sentences.get(i-1) : "";
                                currentChunk.setLength(0);
                                if (!lastSentence.isEmpty() && lastSentence.length() < CHUNK_SIZE / 2) {
                                     currentChunk.append(lastSentence).append(" ");
                                }
                            }
                            
                            if (sentence.length() > CHUNK_SIZE) {
                                finalChunks.addAll(chunkFixedSize(sentence));
                            } else {
                                currentChunk.append(sentence).append(" ");
                            }
                        } else {
                            currentChunk.append(sentence).append(" ");
                        }
                    }
                    if (currentChunk.length() > 0) {
                        finalChunks.add(currentChunk.toString().trim());
                    }
                }
            }
        }
        
        // Add any remaining buffer
        if (currentBuffer.length() > 0) {
            finalChunks.add(currentBuffer.toString().trim());
        }
        
        return finalChunks;
    }

    // Hybrid that uses a custom chunk size target
    private List<String> chunkHybridWithSize(String text, int chunkSize) {
        List<String> paragraphs = chunkByParagraph(text);
        List<String> finalChunks = new ArrayList<>();
        StringBuilder currentBuffer = new StringBuilder();

        for (String para : paragraphs) {
            if (currentBuffer.length() + para.length() <= chunkSize) {
                if (currentBuffer.length() > 0) {
                    currentBuffer.append("\n\n");
                }
                currentBuffer.append(para);
            } else {
                if (currentBuffer.length() > 0) {
                    finalChunks.add(currentBuffer.toString().trim());
                    currentBuffer.setLength(0);
                }

                if (para.length() <= chunkSize) {
                    currentBuffer.append(para);
                } else {
                    List<String> sentences = chunkBySentenceWithSize(para, chunkSize);
                    finalChunks.addAll(sentences);
                }
            }
        }

        if (currentBuffer.length() > 0) {
            finalChunks.add(currentBuffer.toString().trim());
        }

        return finalChunks;
    }

    private List<String> chunkByMarkdownHeader(String text) {
        List<String> chunks = new ArrayList<>();
        // Regex to find Markdown headers (e.g., # Header, ## Header)
        Pattern headerPattern = Pattern.compile("(?m)^#{1,6}\\s+(.*)");
        Matcher matcher = headerPattern.matcher(text);

        List<Integer> headerIndices = new ArrayList<>();
        List<String> headers = new ArrayList<>();

        while (matcher.find()) {
            headerIndices.add(matcher.start());
            headers.add(matcher.group()); // Store the full header line
        }

        if (headerIndices.isEmpty()) {
            // No headers found, fallback to Hybrid
            return chunkHybrid(text);
        }

        for (int i = 0; i < headerIndices.size(); i++) {
            int start = headerIndices.get(i);
            int end = (i + 1 < headerIndices.size()) ? headerIndices.get(i + 1) : text.length();
            
            String sectionContent = text.substring(start, end).trim();
            String currentHeader = headers.get(i);

            // Chunk the section content using Fixed Size (which includes overlap)
            List<String> sectionChunks = chunkFixedSize(sectionContent);

            // Prepend header to each chunk for context
            for (String chunk : sectionChunks) {
                // Avoid duplicating header if the chunk already starts with it (first chunk)
                if (chunk.startsWith(currentHeader)) {
                    chunks.add(chunk);
                } else {
                    chunks.add(currentHeader + "\n" + chunk);
                }
            }
        }
        return chunks;
    }

    private List<String> chunkByMarkdownHeaderWithSize(String text, int chunkSize) {
        List<String> chunks = new ArrayList<>();
        Pattern headerPattern = Pattern.compile("(?m)^#{1,6}\\s+(.*)");
        Matcher matcher = headerPattern.matcher(text);

        List<Integer> headerIndices = new ArrayList<>();
        List<String> headers = new ArrayList<>();

        while (matcher.find()) {
            headerIndices.add(matcher.start());
            headers.add(matcher.group()); // Store the full header line
        }

        if (headerIndices.isEmpty()) {
            // No headers found, fallback to Hybrid
            return chunkHybridWithSize(text, chunkSize);
        }

        for (int i = 0; i < headerIndices.size(); i++) {
            int start = headerIndices.get(i);
            int end = (i + 1 < headerIndices.size()) ? headerIndices.get(i + 1) : text.length();
            
            String sectionContent = text.substring(start, end).trim();
            String currentHeader = headers.get(i);

            // Chunk the section content using Fixed Size (which includes overlap)
            List<String> sectionChunks = chunkFixedSize(sectionContent, chunkSize);

            // Prepend header to each chunk for context
            for (String chunk : sectionChunks) {
                // Avoid duplicating header if the chunk already starts with it (first chunk)
                if (chunk.startsWith(currentHeader)) {
                    chunks.add(chunk);
                } else {
                    chunks.add(currentHeader + "\n" + chunk);
                }
            }
        }
        return chunks;
    }
}

