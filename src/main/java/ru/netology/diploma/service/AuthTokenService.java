package ru.netology.diploma.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthTokenService {

    private static final Logger log = LoggerFactory.getLogger(AuthTokenService.class);

    private final Map<String, String> tokens = new ConcurrentHashMap<>();

    public String createToken(String login) {
        String token = UUID.randomUUID().toString();
        tokens.put(token, login);
        log.info("Token created for user: {}", login);
        return token;
    }

    public String getLoginByToken(String token) {
        String login = tokens.get(token);
        if (login != null) {
            log.debug("Token resolved for user: {}", login);
        }
        return login;
    }

    public void revokeToken(String token) {
        tokens.remove(token);
        log.info("Token revoked");
    }

    public boolean isValidToken(String token) {
        boolean valid = token != null && tokens.containsKey(token);
        if (!valid && token != null) {
            log.debug("Invalid token provided");
        }
        return valid;
    }
}
