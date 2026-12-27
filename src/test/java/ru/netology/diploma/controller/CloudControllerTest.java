package ru.netology.diploma.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import ru.netology.diploma.DiplomaApplication;
import ru.netology.diploma.dto.LoginResponse;

import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class CloudControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("cloud.storage.location", () -> tempDir.toString());
    }

    private String authToken;

    @BeforeEach
    void setUp() throws IOException {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

        // Login to get a valid token
        try {
            String loginJson = """
                    {"login": "testuser", "password": "pass123"}
                    """;

            var loginResponse = mockMvc.perform(post("/cloud/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson))
                    .andExpect(status().isOk())
                    .andReturn();

            LoginResult loginResult = objectMapper.readValue(
                    loginResponse.getResponse().getContentAsString(),
                    LoginResult.class);
            authToken = loginResult.authToken;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private record LoginResult(String authToken) {
    }

    @Test
    void login_shouldReturnToken() throws Exception {
        String loginJson = """
                {"login": "newuser", "password": "secret"}
                """;

        mockMvc.perform(post("/cloud/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authToken").isNotEmpty());
    }

    @Test
    void login_shouldFailWithEmptyLogin() throws Exception {
        String loginJson = """
                {"login": "", "password": "secret"}
                """;

        mockMvc.perform(post("/cloud/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_shouldFailWithEmptyPassword() throws Exception {
        String loginJson = """
                {"login": "user", "password": ""}
                """;

        mockMvc.perform(post("/cloud/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void logout_shouldReturnOk() throws Exception {
        mockMvc.perform(post("/cloud/logout")
                        .header("auth-token", authToken))
                .andExpect(status().isOk());
    }

    @Test
    void logout_shouldInvalidateToken() throws Exception {
        // Logout
        mockMvc.perform(post("/cloud/logout")
                        .header("auth-token", authToken))
                .andExpect(status().isOk());

        // Subsequent request with same token should fail
        mockMvc.perform(get("/cloud/list")
                        .header("auth-token", authToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void uploadFile_shouldSucceed() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "Hello, Cloud!".getBytes());

        mockMvc.perform(multipart("/cloud/file")
                        .file(file)
                        .param("filename", "test.txt")
                        .header("auth-token", authToken))
                .andExpect(status().isOk());

        // Verify file exists on disk
        assertTrue(Files.exists(tempDir.resolve("test.txt")));
    }

    @Test
    void uploadFile_shouldFailWithoutToken() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", MediaType.TEXT_PLAIN_VALUE, "content".getBytes());

        mockMvc.perform(multipart("/cloud/file")
                        .file(file)
                        .param("filename", "test.txt"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void downloadFile_shouldReturnContent() throws Exception {
        // Upload a file first
        MockMultipartFile file = new MockMultipartFile(
                "file", "download.txt", MediaType.TEXT_PLAIN_VALUE, "Download me!".getBytes());

        mockMvc.perform(multipart("/cloud/file")
                        .file(file)
                        .param("filename", "download.txt")
                        .header("auth-token", authToken))
                .andExpect(status().isOk());

        // Download the file
        mockMvc.perform(get("/cloud/file")
                        .param("filename", "download.txt")
                        .header("auth-token", authToken))
                .andExpect(status().isOk())
                .andExpect(content().string("Download me!"))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("download.txt")));
    }

    @Test
    void downloadFile_shouldFailForNonExistentFile() throws Exception {
        mockMvc.perform(get("/cloud/file")
                        .param("filename", "nonexistent.txt")
                        .header("auth-token", authToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteFile_shouldSucceed() throws Exception {
        // Upload a file
        MockMultipartFile file = new MockMultipartFile(
                "file", "delete.txt", MediaType.TEXT_PLAIN_VALUE, "to delete".getBytes());

        mockMvc.perform(multipart("/cloud/file")
                        .file(file)
                        .param("filename", "delete.txt")
                        .header("auth-token", authToken))
                .andExpect(status().isOk());

        // Delete the file
        mockMvc.perform(delete("/cloud/file")
                        .param("filename", "delete.txt")
                        .header("auth-token", authToken))
                .andExpect(status().isOk());
    }

    @Test
    void renameFile_shouldSucceed() throws Exception {
        // Upload a file
        MockMultipartFile file = new MockMultipartFile(
                "file", "old.txt", MediaType.TEXT_PLAIN_VALUE, "content".getBytes());

        mockMvc.perform(multipart("/cloud/file")
                        .file(file)
                        .param("filename", "old.txt")
                        .header("auth-token", authToken))
                .andExpect(status().isOk());

        // Rename
        String renameJson = """
                {"name": "new.txt"}
                """;

        mockMvc.perform(put("/cloud/file")
                        .param("filename", "old.txt")
                        .header("auth-token", authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(renameJson))
                .andExpect(status().isOk());

        // Verify old file is gone
        assertFalse(Files.exists(tempDir.resolve("old.txt")));
        // Verify new file exists
        assertTrue(Files.exists(tempDir.resolve("new.txt")));
    }

    @Test
    void renameFile_shouldFailWithEmptyName() throws Exception {
        String renameJson = """
                {"name": ""}
                """;

        mockMvc.perform(put("/cloud/file")
                        .param("filename", "test.txt")
                        .header("auth-token", authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(renameJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listFiles_shouldReturnFiles() throws Exception {
        // Upload two files
        MockMultipartFile file1 = new MockMultipartFile(
                "file", "a.txt", MediaType.TEXT_PLAIN_VALUE, "aaa".getBytes());
        MockMultipartFile file2 = new MockMultipartFile(
                "file", "b.txt", MediaType.TEXT_PLAIN_VALUE, "bbbb".getBytes());

        mockMvc.perform(multipart("/cloud/file")
                        .file(file1)
                        .param("filename", "a.txt")
                        .header("auth-token", authToken))
                .andExpect(status().isOk());

        mockMvc.perform(multipart("/cloud/file")
                        .file(file2)
                        .param("filename", "b.txt")
                        .header("auth-token", authToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/cloud/list")
                        .header("auth-token", authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['a.txt'].filename").value("a.txt"))
                .andExpect(jsonPath("$['a.txt'].size").value(3))
                .andExpect(jsonPath("$['b.txt'].filename").value("b.txt"))
                .andExpect(jsonPath("$['b.txt'].size").value(4));
    }

    @Test
    void listFiles_shouldRespectLimit() throws Exception {
        for (int i = 0; i < 5; i++) {
            MockMultipartFile file = new MockMultipartFile(
                    "file", "file" + i + ".txt", MediaType.TEXT_PLAIN_VALUE, ("content" + i).getBytes());

            mockMvc.perform(multipart("/cloud/file")
                            .file(file)
                            .param("filename", "file" + i + ".txt")
                            .header("auth-token", authToken))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/cloud/list")
                        .header("auth-token", authToken)
                        .param("limit", "2"))
                .andExpect(status().isOk());
    }

    @Test
    void listFiles_shouldFailWithoutToken() throws Exception {
        mockMvc.perform(get("/cloud/list"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void allEndpoints_shouldFailWithInvalidToken() throws Exception {
        String invalidToken = "invalid-token-12345";

        mockMvc.perform(get("/cloud/list")
                        .header("auth-token", invalidToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/cloud/file")
                        .param("filename", "test.txt")
                        .header("auth-token", invalidToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/cloud/file")
                        .param("filename", "test.txt")
                        .header("auth-token", invalidToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "new.txt"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    private void assertTrue(boolean b) {
        org.junit.jupiter.api.Assertions.assertTrue(b);
    }

    private void assertFalse(boolean b) {
        org.junit.jupiter.api.Assertions.assertFalse(b);
    }
}
