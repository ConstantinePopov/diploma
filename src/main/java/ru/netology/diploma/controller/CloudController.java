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

import java.util.List;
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
        log.info("Login attempt for user: {}", request.getLogin());
        if (request.getLogin() == null || request.getLogin().isBlank()) {
            log.warn("Login attempt with empty login");
            throw new ru.netology.diploma.exception.BadRequestException("Login is required");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            log.warn("Login attempt with empty password");
            throw new ru.netology.diploma.exception.BadRequestException("Password is required");
        }

        String token = authTokenService.createToken(request.getLogin());
        log.info("Login successful for user: {}", request.getLogin());
        LoginResponse response = new LoginResponse(token);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("auth-token") String token) {
        log.info("Logout request received");
        authTokenService.revokeToken(token);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/file")
    public ResponseEntity<Void> uploadFile(
            @RequestHeader("auth-token") String token,
            @RequestParam("filename") String filename,
            @RequestParam("file") MultipartFile file) {

        log.info("Upload request for file: {} (size: {} bytes)", filename, file.getSize());
        validateToken(token);
        validateFilename(filename);

        fileStorageService.saveFile(filename, file);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/file")
    public ResponseEntity<Void> deleteFile(
            @RequestHeader("auth-token") String token,
            @RequestParam("filename") String filename) {

        log.info("Delete request for file: {}", filename);
        validateToken(token);
        validateFilename(filename);

        fileStorageService.deleteFile(filename);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/file")
    public ResponseEntity<byte[]> downloadFile(
            @RequestHeader("auth-token") String token,
            @RequestParam("filename") String filename) {

        log.info("Download request for file: {}", filename);
        validateToken(token);
        validateFilename(filename);

        byte[] bytes = fileStorageService.loadFileBytes(filename);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(bytes);
    }

    @PutMapping("/file")
    public ResponseEntity<Void> renameFile(
            @RequestHeader("auth-token") String token,
            @RequestParam("filename") String oldFilename,
            @RequestBody RenameRequest request) {

        log.info("Rename request: {} -> {}", oldFilename, request.getName());
        validateToken(token);
        validateFilename(oldFilename);

        if (request.getName() == null || request.getName().isBlank()) {
            log.warn("Rename request with empty new name");
            throw new ru.netology.diploma.exception.BadRequestException("New file name is required");
        }

        fileStorageService.renameFile(oldFilename, request.getName());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> listFiles(
            @RequestHeader("auth-token") String token,
            @RequestParam(value = "limit", required = false) Integer limit) {

        log.info("List files request (limit: {})", limit);
        validateToken(token);

        List<FileInfo> files = fileStorageService.listFiles(limit);

        Map<String, Object> result = files.stream()
                .collect(Collectors.toMap(
                        FileInfo::filename,
                        info -> Map.of("filename", info.filename(), "size", info.size()),
                        (a, b) -> a,
                        java.util.LinkedHashMap::new
                ));

        log.info("Returning {} files to client", result.size());
        return ResponseEntity.ok(result);
    }

    private void validateToken(String token) {
        if (!authTokenService.isValidToken(token)) {
            log.warn("Unauthorized request with invalid token");
            throw new ru.netology.diploma.exception.UnauthorizedException("Unauthorized");
        }
    }

    private void validateFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            log.warn("Request with empty filename");
            throw new ru.netology.diploma.exception.BadRequestException("Filename is required");
        }
    }
}
