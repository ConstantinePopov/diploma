package ru.netology.diploma.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.netology.diploma.exception.DirectoryCreationException;
import ru.netology.diploma.exception.FileDeleteException;
import ru.netology.diploma.exception.FileListException;
import ru.netology.diploma.exception.FileReadException;
import ru.netology.diploma.exception.FileRenameException;
import ru.netology.diploma.exception.FileWriteException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        fileStorageService = new FileStorageService(tempDir.toString());
    }

    @Test
    void constructor_shouldCreateDirectory() {
        Path newDir = tempDir.resolve("newDir");
        FileStorageService service = new FileStorageService(newDir.toString());

        assertTrue(Files.exists(newDir));
    }

    @Test
    void saveFile_shouldCreateFile() throws IOException {
        String filename = "test.txt";
        byte[] content = "Hello, World!".getBytes();

        fileStorageService.saveFile(filename, new TestMultipartFile(filename, content));

        Path filePath = tempDir.resolve(filename);
        assertTrue(Files.exists(filePath));
        assertArrayEquals(content, Files.readAllBytes(filePath));
    }

    @Test
    void saveFile_shouldOverwriteExistingFile() throws IOException {
        String filename = "test.txt";
        byte[] content1 = "Original".getBytes();
        byte[] content2 = "Updated".getBytes();

        fileStorageService.saveFile(filename, new TestMultipartFile(filename, content1));
        fileStorageService.saveFile(filename, new TestMultipartFile(filename, content2));

        Path filePath = tempDir.resolve(filename);
        assertArrayEquals(content2, Files.readAllBytes(filePath));
    }

    @Test
    void saveFile_shouldCreateSubdirectories() throws IOException {
        String filename = "subdir/nested/file.txt";
        byte[] content = "Nested file".getBytes();

        fileStorageService.saveFile(filename, new TestMultipartFile(filename, content));

        Path filePath = tempDir.resolve(filename);
        assertTrue(Files.exists(filePath));
        assertArrayEquals(content, Files.readAllBytes(filePath));
    }

    @Test
    void loadFileBytes_shouldReturnFileContent() throws IOException {
        String filename = "test.txt";
        byte[] content = "Hello, World!".getBytes();

        fileStorageService.saveFile(filename, new TestMultipartFile(filename, content));
        byte[] result = fileStorageService.loadFileBytes(filename);

        assertArrayEquals(content, result);
    }

    @Test
    void loadFileBytes_shouldThrowForNonExistentFile() {
        assertThrows(FileReadException.class, () ->
                fileStorageService.loadFileBytes("nonexistent.txt"));
    }

    @Test
    void deleteFile_shouldRemoveFile() throws IOException {
        String filename = "test.txt";
        byte[] content = "Content".getBytes();

        fileStorageService.saveFile(filename, new TestMultipartFile(filename, content));
        fileStorageService.deleteFile(filename);

        Path filePath = tempDir.resolve(filename);
        assertFalse(Files.exists(filePath));
    }

    @Test
    void deleteFile_shouldNotThrowForNonExistentFile() {
        assertDoesNotThrow(() -> fileStorageService.deleteFile("nonexistent.txt"));
    }

    @Test
    void renameFile_shouldChangeFilename() throws IOException {
        String oldName = "old.txt";
        String newName = "new.txt";
        byte[] content = "Content".getBytes();

        fileStorageService.saveFile(oldName, new TestMultipartFile(oldName, content));
        fileStorageService.renameFile(oldName, newName);

        assertTrue(Files.exists(tempDir.resolve(newName)));
        assertFalse(Files.exists(tempDir.resolve(oldName)));
        assertArrayEquals(content, Files.readAllBytes(tempDir.resolve(newName)));
    }

    @Test
    void renameFile_shouldThrowForNonExistentFile() {
        assertThrows(FileRenameException.class, () ->
                fileStorageService.renameFile("nonexistent.txt", "new.txt"));
    }

    @Test
    void listFiles_shouldReturnEmptyListWhenNoFiles() {
        List<FileStorageService.FileInfo> files = fileStorageService.listFiles(null);

        assertTrue(files.isEmpty());
    }

    @Test
    void listFiles_shouldReturnAllFiles() throws IOException {
        fileStorageService.saveFile("file1.txt", new TestMultipartFile("file1.txt", "content1".getBytes()));
        fileStorageService.saveFile("file2.txt", new TestMultipartFile("file2.txt", "content2".getBytes()));

        List<FileStorageService.FileInfo> files = fileStorageService.listFiles(null);

        assertEquals(2, files.size());
    }

    @Test
    void listFiles_shouldReturnFileInfoWithCorrectSize() throws IOException {
        String filename = "test.txt";
        byte[] content = "12345".getBytes();

        fileStorageService.saveFile(filename, new TestMultipartFile(filename, content));
        List<FileStorageService.FileInfo> files = fileStorageService.listFiles(null);

        FileStorageService.FileInfo info = files.stream()
                .filter(f -> f.filename().equals(filename))
                .findFirst()
                .orElseThrow();

        assertEquals(filename, info.filename());
        assertEquals(5, info.size());
    }

    @Test
    void listFiles_shouldRespectLimit() throws IOException {
        fileStorageService.saveFile("file1.txt", new TestMultipartFile("file1.txt", "content1".getBytes()));
        fileStorageService.saveFile("file2.txt", new TestMultipartFile("file2.txt", "content2".getBytes()));
        fileStorageService.saveFile("file3.txt", new TestMultipartFile("file3.txt", "content3".getBytes()));

        List<FileStorageService.FileInfo> files = fileStorageService.listFiles(2);

        assertEquals(2, files.size());
    }

    @Test
    void fileExists_shouldReturnTrueForExistingFile() throws IOException {
        fileStorageService.saveFile("test.txt", new TestMultipartFile("test.txt", "content".getBytes()));

        assertTrue(fileStorageService.fileExists("test.txt"));
    }

    @Test
    void fileExists_shouldReturnFalseForNonExistentFile() {
        assertFalse(fileStorageService.fileExists("nonexistent.txt"));
    }

    // --- Test helper ---

    private static class TestMultipartFile implements org.springframework.web.multipart.MultipartFile {
        private final String name;
        private final byte[] content;

        TestMultipartFile(String name, byte[] content) {
            this.name = name;
            this.content = content;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getOriginalFilename() {
            return name;
        }

        @Override
        public String getContentType() {
            return "application/octet-stream";
        }

        @Override
        public boolean isEmpty() {
            return content.length == 0;
        }

        @Override
        public long getSize() {
            return content.length;
        }

        @Override
        public byte[] getBytes() {
            return content;
        }

        @Override
        public java.io.InputStream getInputStream() {
            return new java.io.ByteArrayInputStream(content);
        }

        @Override
        public void transferTo(java.io.File dest) throws IOException, IllegalStateException {
            Files.write(dest.toPath(), content);
        }
    }
}
