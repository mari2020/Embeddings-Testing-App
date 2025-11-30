package com.example.embeddingsapp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class DatasetLoadService {

    private static final Logger logger = LoggerFactory.getLogger(DatasetLoadService.class);

    public List<Path> loadTextFiles(String directoryPath) throws IOException {
        logger.info("Loading text files from directory: {}", directoryPath);
        try (Stream<Path> paths = Files.walk(Paths.get(directoryPath))) {
            List<Path> files = paths
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".txt"))
                    .collect(Collectors.toList());
            logger.info("Found {} text files in directory", files.size());
            return files;
        }
    }

    public String readFileContent(Path filePath) throws IOException {
        logger.debug("Reading content from file: {}", filePath);
        return Files.readString(filePath);
    }
}
