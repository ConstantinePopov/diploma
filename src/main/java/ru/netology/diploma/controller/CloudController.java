package ru.netology.diploma.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.netology.diploma.dto.*;
import ru.netology.diploma.service.AuthTokenService;
import ru.netology.diploma.service.FileStorageService;

import java.io.IOException;
import java.util.Map;
import java.util.stream.Collectors;
import ru.netology.diploma.service.FileStorageService.FileInfo;

@RestController
@RequestMapping(path = "/cloud", produces = MediaType.APPLICATION_JSON_VALUE)
public class CloudController {

    private static final Logger log = LoggerFactory.getLogger(CloudController.class);

    private final AuthTokenService authTokenService;
    private final FileStorageService fileStorageService;

    public CloudController(AuthTokenService authTokenService, FileStorageService fileStorageService) {
        this.authTokenService = authTokenService;
        this.fileStorageService = fileStorageService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        if (request.getLogin() == null || request.getLogin().isBlank()) {
            throw new ru.netology.diploma.exception.BadRequestException("Login is required");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new ru.netology.diploma.exception.BadRequestException("Password is required");
        }

        String token = authTokenService.createToken(request.getLogin());
        LoginResponse response = new LoginResponse(token);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("auth-token") String token) {
        authTokenService.revokeToken(token);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/file")
    public ResponseEntity<Void> uploadFile(
            @RequestHeader("auth-token") String token,
            @RequestParam("filename") String filename,
            @RequestParam("file") MultipartFile file) {

        validateToken(token);
        validateFilename(filename);

        fileStorageService.saveFile(filename, file);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/file")
    public ResponseEntity<Void> deleteFile(
            @RequestHeader("auth-token") String token,
            @RequestParam("filename") String filename) {

        validateToken(token);
        validateFilename(filename);

        try {
            fileStorageService.deleteFile(filename);
            return ResponseEntity.ok().build();
        } catch (RuntimeException e) {
            throw new ru.netology.diploma.exception.BadRequestException("Error deleting file: " + e.getMessage());
        }
    }

    @GetMapping("/file")
    public ResponseEntity<byte[]> downloadFile(
            @RequestHeader("auth-token") String token,
            @RequestParam("filename") String filename) {

        validateToken(token);
        validateFilename(filename);

        try {
            byte[] bytes = java.nio.file.Files.readAllBytes(
                    fileStorageService.baseLocation().resolve(filename).normalize());
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(bytes);
        } catch (IOException e) {
            throw new ru.netology.diploma.exception.BadRequestException("Error downloading file: " + e.getMessage());
        }
    }

    @PutMapping("/file")
    public ResponseEntity<Void> renameFile(
            @RequestHeader("auth-token") String token,
            @RequestParam("filename") String oldFilename,
            @RequestBody RenameRequest request) {

        validateToken(token);
        validateFilename(oldFilename);

        if (request.getName() == null || request.getName().isBlank()) {
            throw new ru.netology.diploma.exception.BadRequestException("New file name is required");
        }

        try {
            fileStorageService.renameFile(oldFilename, request.getName());
            return ResponseEntity.ok().build();
        } catch (RuntimeException e) {
            throw new ru.netology.diploma.exception.BadRequestException("Error renaming file: " + e.getMessage());
        }
    }

    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> listFiles(
            @RequestHeader("auth-token") String token,
            @RequestParam(value = "limit", required = false) Integer limit) {

        validateToken(token);

        var files = limit != null
                ? fileStorageService.listFiles(limit)
                : fileStorageService.listFiles(null);

        java.util.Map<String, Object> result = new java.util.LinkedHashMap<>();
        for (FileInfo info : files) {
            java.util.Map<String, Object> fileMap = new java.util.LinkedHashMap<>();
            fileMap.put("filename", info.filename());
            fileMap.put("size", info.size());
            result.put(info.filename(), fileMap);
        }

        return ResponseEntity.ok(result);
    }

    private void validateToken(String token) {
        if (!authTokenService.isValidToken(token)) {
            throw new ru.netology.diploma.exception.UnauthorizedException("Unauthorized");
        }
    }

    private void validateFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            throw new ru.netology.diploma.exception.BadRequestException("Filename is required");
        }
    }


}
