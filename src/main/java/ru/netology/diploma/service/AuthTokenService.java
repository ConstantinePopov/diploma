package ru.netology.diploma.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthTokenService {

    private final Map<String, String> tokens = new ConcurrentHashMap<>();

    public String createToken(String login) {
        String token = UUID.randomUUID().toString();
        tokens.put(token, login);
        return token;
    }

    public String getLoginByToken(String token) {
        return tokens.get(token);
    }

    public void revokeToken(String token) {
        tokens.remove(token);
    }

    public boolean isValidToken(String token) {
        return token != null && tokens.containsKey(token);
    }
}
