package com.example.analyzer.gui;
import com.google.gson.*;
import java.nio.file.*;
import java.util.*;

import com.example.analyzer.output.ClassMetrics;
import com.example.analyzer.output.MethodMetrics;
import com.example.analyzer.output.Report;
import com.example.analyzer.parsing.AnalysisRunner;
public class GoldenExporter {
    public static void main(String[] args) throws Exception {
        Path samplesDir = Path.of(args.length > 0 ? args[0] : "samples");
        Path outDir = Path.of(args.length > 1 ? args[1] : "golden");
        Files.createDirectories(outDir);

        Report report = new AnalysisRunner().run(samplesDir);

        List<Map<String, Object>> out = new ArrayList<>();
        for (ClassMetrics cls : report.classes()) {
            for (MethodMetrics m : cls.methods()) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("className", cls.className());
                entry.put("methodName", m.methodName());
                entry.put("metrics", m);   // all raw counts, paths, score
                entry.put("hints", report.hintsForMethod(m.methodName()));
                out.add(entry);
            }
        }

        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Files.writeString(outDir.resolve("metrics.json"), gson.toJson(out));
        System.out.println("Wrote " + out.size() + " methods to " + outDir.resolve("metrics.json"));
    }
}
