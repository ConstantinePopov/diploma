package ru.netology.diploma.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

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
        try {
            Files.createDirectories(baseLocation);
        } catch (IOException e) {
            throw new RuntimeException("Could not create upload directory", e);
        }
    }

    public void saveFile(String filename, MultipartFile file) {
        try {
            Path targetPath = baseLocation.resolve(filename).normalize();
            Files.createDirectories(targetPath.getParent());
            Files.copy(file.getInputStream(), targetPath,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Could not store file " + filename, e);
        }
    }

    public byte[] loadFileBytes(String filename) {
        try {
            Path sourcePath = baseLocation.resolve(filename).normalize();
            return Files.readAllBytes(sourcePath);
        } catch (IOException e) {
            throw new RuntimeException("Could not load file " + filename, e);
        }
    }

    public void deleteFile(String filename) {
        try {
            Path targetPath = baseLocation.resolve(filename).normalize();
            Files.deleteIfExists(targetPath);
        } catch (IOException e) {
            throw new RuntimeException("Could not delete file " + filename, e);
        }
    }

    public void renameFile(String oldFilename, String newFilename) {
        try {
            Path oldPath = baseLocation.resolve(oldFilename).normalize();
            Path newPath = baseLocation.resolve(newFilename).normalize();
            Files.move(oldPath, newPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Could not rename file", e);
        }
    }

    public List<FileInfo> listFiles(Integer limit) {
        try (var stream = Files.list(baseLocation)) {
            return stream
                    .filter(Files::isRegularFile)
                    .map(path -> new FileInfo(
                            path.getFileName().toString(),
                            (int) path.toFile().length()))
                    .collect(Collectors.toList());
        } catch (IOException e) {
            throw new RuntimeException("Could not list files", e);
        }
    }

    public boolean fileExists(String filename) {
        return Files.exists(baseLocation.resolve(filename));
    }

    public record FileInfo(String filename, Integer size) {
    }
}
