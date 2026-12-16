package com.example.analyzer.parsing;

import java.nio.file.Path;
import java.util.Objects;

public record ParserError(Kind kind, String message, Path path, Exception exception) {

    public enum Kind {
        INVALID_ROOT_DIRECTORY,
        UNREADABLE_DIRECTORY,
        UNREADABLE_FILE,
        INVALID_FILE_TYPE,
        PARSE_FAILURE
    }

    // compact constructor — validates required fields before assignment
    public ParserError {
        Objects.requireNonNull(kind, "kind must not be null");
        Objects.requireNonNull(message, "message must not be null");
    }

    // --- static factories ---

    public static ParserError invalidRootDirectory(Path path, String message) {
        return new ParserError(Kind.INVALID_ROOT_DIRECTORY, message, path, null);
    }

    public static ParserError unreadableDirectory(Path path) {
        return new ParserError(Kind.UNREADABLE_DIRECTORY, "Directory is not readable", path, null);
    }

    public static ParserError unreadableFile(Path path) {
        return new ParserError(Kind.UNREADABLE_FILE, "File is not readable", path, null);
    }

    public static ParserError invalidFileType(Path path) {
        return new ParserError(Kind.INVALID_FILE_TYPE, "File is not a .java source file", path, null);
    }

    public static ParserError parseFailure(Path path, Exception exception) {
        return new ParserError(Kind.PARSE_FAILURE, "Failed to parse file", path, exception);
    }

    // --- convenience accessors ---

    public boolean hasPath() {
        return path != null;
    }

    public boolean hasException() {
        return exception != null;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(kind);
        if (path != null)      sb.append(" [").append(path).append("]");
        sb.append(": ").append(message);
        if (exception != null) sb.append(" (").append(exception.getMessage()).append(")");
        return sb.toString();
    }
}