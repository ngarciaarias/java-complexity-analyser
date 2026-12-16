package parsing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SourceParserTest {

    @TempDir
    Path tempDir;

    @Test
    void testParseValidDirectory() throws IOException {
        Path subDir = tempDir.resolve("src");
        Files.createDirectory(subDir);
        Path javaFile = subDir.resolve("TestClass.java");
        Files.writeString(javaFile, "public class TestClass { void test() {} }");

        SourceParser parser = new SourceParser();
        List<ParsedFile> parsedFiles = parser.parse(subDir);

        assertEquals(1, parsedFiles.size());
        assertEquals(javaFile.toAbsolutePath(), parsedFiles.get(0).filepath().toAbsolutePath());
        assertNotNull(parsedFiles.get(0).compilationUnit());
        assertTrue(parser.getParseErrors().isEmpty());
    }

    @Test
    void testParseInvalidJavaFile() throws IOException {
        Path subDir = tempDir.resolve("src_invalid");
        Files.createDirectory(subDir);
        Path javaFile = subDir.resolve("Invalid.java");
        Files.writeString(javaFile, "public class Invalid { intentional syntax error ---");

        SourceParser parser = new SourceParser();
        List<ParsedFile> parsedFiles = parser.parse(subDir);

        assertTrue(parsedFiles.isEmpty());
        assertEquals(1, parser.getParseErrors().size());
        assertEquals(ParserError.Kind.PARSE_FAILURE, parser.getParseErrors().get(0).kind());
    }

    @Test
    void testEmptyDirectory() throws IOException {
        Path emptyDir = tempDir.resolve("empty");
        Files.createDirectory(emptyDir);

        SourceParser parser = new SourceParser();
        List<ParsedFile> parsedFiles = parser.parse(emptyDir);

        assertTrue(parsedFiles.isEmpty());
        assertEquals(1, parser.getParseErrors().size());
        assertEquals(ParserError.Kind.INVALID_ROOT_DIRECTORY, parser.getParseErrors().get(0).kind());
    }
    @Test
    void testGetParsedFiles() throws IOException {
        Path subDir = tempDir.resolve("src_get");
        Files.createDirectory(subDir);
        Path javaFile = subDir.resolve("TestClass.java");
        Files.writeString(javaFile, "public class TestClass { void test() {} }");

        SourceParser parser = new SourceParser();
        parser.parse(subDir);

        List<ParsedFile> parsedFiles = parser.getParsedFiles();
        assertEquals(1, parsedFiles.size());
        assertEquals(javaFile.toAbsolutePath(), parsedFiles.get(0).filepath().toAbsolutePath());
    }

    @Test
    void testValidateFilesConditions() throws IOException {
        Path subDir = tempDir.resolve("src_files");
        Files.createDirectory(subDir);
        
        // Non-java file
        Path txtFile = subDir.resolve("readme.txt");
        Files.writeString(txtFile, "Hello");

        // Java file but unreadable (if OS supports)
        Path unreadableFile = subDir.resolve("Unreadable.java");
        Files.writeString(unreadableFile, "public class Unreadable {}");
        unreadableFile.toFile().setReadable(false);

        SourceParser parser = new SourceParser();
        parser.parse(subDir);

        List<ParserError> errors = parser.getParseErrors();
        
        // At least one error for the non-java file
        assertTrue(errors.stream().anyMatch(e -> e.kind() == ParserError.Kind.INVALID_FILE_TYPE));
        
        // On Windows, setReadable(false) might not work as expected for files
        // but let's check if it did.
        if (!unreadableFile.toFile().canRead()) {
            assertTrue(errors.stream().anyMatch(e -> e.kind() == ParserError.Kind.UNREADABLE_FILE));
        }
    }

    @Test
    void testValidateRootDirectoryConditions() throws IOException {
        SourceParser parser = new SourceParser();

        // 1. Directory does not exist
        Path nonExistent = tempDir.resolve("non_existent");
        parser.parse(nonExistent);
        assertTrue(parser.getParseErrors().stream().anyMatch(e -> e.kind() == ParserError.Kind.INVALID_ROOT_DIRECTORY && e.message().contains("Directory does not exist")));

        // 2. Path is not a directory
        Path file = tempDir.resolve("just_a_file.txt");
        Files.writeString(file, "hello");
        parser = new SourceParser();
        parser.parse(file);
        assertTrue(parser.getParseErrors().stream().anyMatch(e -> e.kind() == ParserError.Kind.INVALID_ROOT_DIRECTORY && e.message().contains("Path is not a directory")));

        // 3. Unreadable directory
        Path unreadableDir = tempDir.resolve("unreadable_dir");
        Files.createDirectory(unreadableDir);
        unreadableDir.toFile().setReadable(false);
        try {
            parser = new SourceParser();
            parser.parse(unreadableDir);
            // On some systems this might fail to produce error if setReadable(false) is ignored
            if (!unreadableDir.toFile().canRead()) {
                assertTrue(parser.getParseErrors().stream().anyMatch(e -> e.kind() == ParserError.Kind.UNREADABLE_DIRECTORY));
            }
        } finally {
            unreadableDir.toFile().setReadable(true);
        }
    }

    @Test
    void testIOExceptionDuringList() throws IOException {
        // todo: try to write a test that throws an IO Exception?
            }
}
