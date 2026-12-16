package com.example.analyzer.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.analyzer.parsing.AnalysisRunner;
import com.example.analyzer.output.Report;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Comparator;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

@Service // this tells that this class provides application functionality and can be injected into controllers.
public class AnalysisService {
    //PARAMETERS
    private static final long MAX_EXTRACTED_SIZE = 100 * 1024 * 1024;
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;
    private static final int MAX_ENTRIES = 2000;


    public Report analyze(MultipartFile file) throws IOException {

        // Create a temporary directory for the uploaded source file
        Path tempDir = Files.createTempDirectory("java-analysis-");
        System.out.println("created temp dir");
        try {
            // Extract a safe filename
            String filename = Path.of(file.getOriginalFilename())
                    .getFileName()
                    .toString();
            String lowerFilename = filename.toLowerCase(Locale.ROOT);
            Path analysisDir;

            if (lowerFilename.endsWith(".java")) {
                //Save individual file
                 String safeFilename = Paths.get(
                        filename.replace("\\", "/")
                ).getFileName().toString();

                Path sourceFile = tempDir.resolve(safeFilename);
                file.transferTo(sourceFile);

                analysisDir = tempDir;


            } else if (lowerFilename.endsWith(".zip")) {
                System.out.println("recognized that this file is a zip file");
                //save uploaded archive
                Path archivePath = tempDir.resolve("upload.zip");
                file.transferTo(archivePath);

                // Extract project into its own directory
                analysisDir = tempDir.resolve("project");
                Files.createDirectories(analysisDir);

                System.out.println("Starting ZIP extraction... ");
                extractZip(archivePath, analysisDir);
                System.out.println("ZIp extraction done");
                // Check that the archive contains Java files
                try (var paths = Files.walk(analysisDir)) {
                    boolean containsJava = paths.anyMatch(path ->
                            Files.isRegularFile(path) &&
                            path.toString().toLowerCase(Locale.ROOT)
                                    .endsWith(".java")
                    );
                
                    if (!containsJava) {

                        throw new IllegalArgumentException(
                                "The ZIP archive contains no Java source files."
                        );
                    }
                }
            } else {
                throw new IllegalArgumentException("Only .java and .zip files are supported.");
            }
            //Path sourceFile = tempDir.resolve(filename);

            // Save uploaded file
           // file.transferTo(sourceFile);
           System.out.println("Starting analysis");
            // Run the existing analysis engine
            AnalysisRunner runner = new AnalysisRunner();

            return runner.run(analysisDir);
            // System.out.println("Analysis service finished; cleaning up...");

        } finally {
            // Clean up temporary files
            System.out.println("Cleaning temporary directory: " + tempDir);
            try (var paths = Files.walk(tempDir)) {
                paths.sorted(java.util.Comparator.reverseOrder())
                     .forEach(path -> {
                         try {
                             Files.deleteIfExists(path);
                         } catch (IOException e) {
                             throw new RuntimeException(e);
                         }
                     });
            }
        }
    }

    private void extractZip(Path archive, Path destination) throws IOException {
         long totalExtracted = 0;
        int entryCount = 0;

        System.out.println("inside extractZip, before try/catch");
        try (ZipFile zipFile = new ZipFile(archive.toFile())) {

            var entries = zipFile.entries();

            while (entries.hasMoreElements()) {

                ZipEntry entry = entries.nextElement();

                entryCount++;

                if (entryCount > MAX_ENTRIES) {
                    throw new IllegalArgumentException(
                            "The ZIP archive contains too many files."
                    );
                }

                Path outputPath = destination.resolve(entry.getName()).normalize();

                // Prevent ZIP Slip path traversal
                if (!outputPath.startsWith(destination)) {
                    throw new IllegalArgumentException(
                            "The ZIP archive contains an invalid file path."
                    );
                }

                if (entry.isDirectory()) {
                    Files.createDirectories(outputPath);
                    continue;
                }

                Files.createDirectories(outputPath.getParent());

                long fileSize = 0;

                try (InputStream input = zipFile.getInputStream(entry)) {
                    try (var output = Files.newOutputStream(outputPath)) {

                        byte[] buffer = new byte[8192];
                        int bytesRead;

                        while ((bytesRead = input.read(buffer)) != -1) {

                            fileSize += bytesRead;
                            totalExtracted += bytesRead;

                            if (fileSize > MAX_FILE_SIZE ||
                                    totalExtracted > MAX_EXTRACTED_SIZE) {
                                throw new IllegalArgumentException(
                                        "The ZIP archive exceeds the extraction size limit."
                                );
                            }

                            output.write(buffer, 0, bytesRead);
                        }
                    }
                }
            }

        } catch (ZipException ex) {
            throw new IllegalArgumentException(
                    "The uploaded file is not a valid ZIP archive."
            );
        }
    }
}
    