package com.example.analyzer.parsing;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.symbolsolver.*;
import com.github.javaparser.symbolsolver.resolution.typesolvers.CombinedTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.JavaParserTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.ReflectionTypeSolver;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.StaticJavaParser;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.stream.Stream;

public class SourceParser {

    List<ParserError> parseErrors;
    List<ParsedFile> parsedFiles;

    public SourceParser() {
        this.parseErrors = new ArrayList<>();
        this.parsedFiles = new ArrayList<>();
    }

    // orchestrates parsing given user input
    public List<ParsedFile> parse(Path rootDir) {
        // Checks for any errors with the root directory
        Optional<ParserError> error = validateRootDirectory(rootDir);
        if (error.isPresent()) {
            parseErrors.add(error.get());
            return Collections.emptyList();
        }

        configureSolver(rootDir);

        List<Path> files = validateFiles(rootDir);

        for (Path file : files) {
            Optional<ParsedFile> parsedFile = parseFile(file);
            parsedFile.ifPresent(parsedFiles::add);
        }

        
        return parsedFiles;
    }

    private Optional<ParserError> validateRootDirectory(Path rootDir) {
        if (!Files.exists(rootDir)) {
            return Optional.of(ParserError.invalidRootDirectory(
                    rootDir, "Directory does not exist: " + rootDir
            ));
        }

        if (!Files.isDirectory(rootDir)) {
            return Optional.of(ParserError.invalidRootDirectory(
                    rootDir, "Path is not a directory: " + rootDir
            ));
        }

        if (!Files.isReadable(rootDir)) {
            return Optional.of(ParserError.unreadableDirectory(rootDir));
        }

        try (Stream<Path> entries = Files.list(rootDir)) {
            if (entries.findFirst().isEmpty()) {
                return Optional.of(ParserError.invalidRootDirectory(
                        rootDir, "Directory is empty: " + rootDir
                ));
            }
        } catch (IOException e) {
            return Optional.of(ParserError.parseFailure(rootDir, e));
        }

        return Optional.empty();
    }

    private List<Path> validateFiles(Path rootDir) {
        List<Path> validFiles = new ArrayList<>();

        try (Stream<Path> paths = Files.walk(rootDir)) {
            paths.filter(Files::isRegularFile)
                    .forEach(file -> {
                        if (!isJavaFile(file)) {
                            parseErrors.add(ParserError.invalidFileType(file));
                        } else if (!Files.isReadable(file)) {
                            parseErrors.add(ParserError.unreadableFile(file));
                        } else {
                            validFiles.add(file);
                        }
                    });
        } catch (IOException e) {
            parseErrors.add(ParserError.parseFailure(rootDir, e));
        }

        return validFiles;
    }

    private boolean isJavaFile(Path file) {
        return file.getFileName()
                .toString()
                .endsWith(".java");
    }

    private void configureSolver(Path sourceRoot) {
        CombinedTypeSolver combinedSolver = new CombinedTypeSolver();

        // resolves types from the Java standard library
        combinedSolver.add(new ReflectionTypeSolver());

        // resolves types declared in the user's source files
        combinedSolver.add(new JavaParserTypeSolver(sourceRoot));

        JavaSymbolSolver symbolSolver = new JavaSymbolSolver(combinedSolver);

        // registers the solver globally — all future parses will use it
        StaticJavaParser.getConfiguration().setSymbolResolver(symbolSolver);
    }

    public Optional<ParsedFile> parseFile(Path filepath) {
        try {
            CompilationUnit cu = StaticJavaParser.parse(filepath);
            cu.findAll(MethodDeclaration.class).forEach(method -> {
            System.out.println("Method: " + method.getName());
            System.out.println("Method range: " + method.getRange());
            cu.findAll(Statement.class).forEach(stmt -> {
    System.out.println(
        stmt.getClass().getSimpleName()
        + " | "
        + stmt.getRange()
    );
});

});
            return Optional.of(new ParsedFile(cu, filepath));
        } catch (Exception e) {
            parseErrors.add(ParserError.parseFailure(filepath, e));
            return Optional.empty();
        }
    }

    public List<ParsedFile> getParsedFiles() {
        return this.parsedFiles;
    }

    public List<ParserError> getParseErrors() {
        return this.parseErrors;
    }
}
