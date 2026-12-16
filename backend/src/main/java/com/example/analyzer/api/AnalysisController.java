package com.example.analyzer.api;

import com.example.analyzer.service.AnalysisService;
import com.example.analyzer.output.Report;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;

@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> analyze(
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        //check filename NOT empty
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("The uploaded file is empty");
        }

        String filename = file.getOriginalFilename();

        // check filename NOT null
        if (filename == null) {
            return ResponseEntity.badRequest().body("A filename is required");
        }

        System.out.println("file name is not null");

        String lowerFilename = filename.toLowerCase(Locale.ROOT);

        //check uploaded file is either .java or .zip
        if (!lowerFilename.endsWith(".java") &&
                !lowerFilename.endsWith(".zip")) {
            return ResponseEntity.badRequest()
                    .body("Only .java and .zip files are supported.");
        }

        try {
            Report report = analysisService.analyze(file);
            return ResponseEntity.ok(report);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }
}