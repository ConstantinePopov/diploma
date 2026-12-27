package ru.netology.diploma.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ru.netology.diploma.exception.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    private final Path baseLocation;

    public Path baseLocation() {
        return baseLocation;
    }

    public FileStorageService(@Value("${cloud.storage.location:./uploads}") String location) {
        this.baseLocation = Paths.get(location);
        log.info("Initializing FileStorageService with location: {}", baseLocation);
        try {
            Files.createDirectories(baseLocation);
            log.info("Upload directory created or already exists: {}", baseLocation);
        } catch (IOException e) {
            throw new DirectoryCreationException("Could not create upload directory: " + baseLocation, e);
        }
    }

    public void saveFile(String filename, MultipartFile file) {
        log.info("Saving file: {} (size: {} bytes)", filename, file.getSize());
        try {
            Path targetPath = baseLocation.resolve(filename).normalize();
            Files.createDirectories(targetPath.getParent());
            Files.copy(file.getInputStream(), targetPath,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            log.info("File saved successfully: {}", filename);
        } catch (IOException e) {
            log.error("Could not store file: {}", filename, e);
            throw new FileWriteException("Could not store file " + filename, e);
        }
    }

    public byte[] loadFileBytes(String filename) {
        log.info("Loading file: {}", filename);
        try {
            Path sourcePath = baseLocation.resolve(filename).normalize();
            byte[] bytes = Files.readAllBytes(sourcePath);
            log.info("File loaded successfully: {} ({} bytes)", filename, bytes.length);
            return bytes;
        } catch (IOException e) {
            log.error("Could not load file: {}", filename, e);
            throw new FileReadException("Could not load file " + filename, e);
        }
    }

    public void deleteFile(String filename) {
        log.info("Deleting file: {}", filename);
        try {
            Path targetPath = baseLocation.resolve(filename).normalize();
            boolean deleted = Files.deleteIfExists(targetPath);
            if (deleted) {
                log.info("File deleted successfully: {}", filename);
            } else {
                log.warn("File not found for deletion: {}", filename);
            }
        } catch (IOException e) {
            log.error("Could not delete file: {}", filename, e);
            throw new FileDeleteException("Could not delete file " + filename, e);
        }
    }

    public void renameFile(String oldFilename, String newFilename) {
        log.info("Renaming file: {} -> {}", oldFilename, newFilename);
        try {
            Path oldPath = baseLocation.resolve(oldFilename).normalize();
            Path newPath = baseLocation.resolve(newFilename).normalize();
            Files.move(oldPath, newPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            log.info("File renamed successfully: {} -> {}", oldFilename, newFilename);
        } catch (IOException e) {
            log.error("Could not rename file: {} -> {}", oldFilename, newFilename, e);
            throw new FileRenameException("Could not rename file", e);
        }
    }

    public List<FileInfo> listFiles(Integer limit) {
        log.info("Listing files (limit: {})", limit);
        try (var stream = Files.list(baseLocation)) {
            java.util.stream.Stream<FileInfo> fileStream = stream
                    .filter(Files::isRegularFile)
                    .map(path -> new FileInfo(
                            path.getFileName().toString(),
                            (int) path.toFile().length()));
            if (limit != null && limit > 0) {
                fileStream = fileStream.limit(limit);
            }
            List<FileInfo> result = fileStream.collect(Collectors.toList());
            log.info("Found {} files", result.size());
            return result;
        } catch (IOException e) {
            log.error("Could not list files from directory: {}", baseLocation, e);
            throw new FileListException("Could not list files", e);
        }
    }

    public boolean fileExists(String filename) {
        return Files.exists(baseLocation.resolve(filename));
    }

    public record FileInfo(String filename, Integer size) {
    }
}
