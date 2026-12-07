package io.github.hammad4477.taskflow.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * @param secret   HMAC key used to sign tokens, at least 32 characters
 * @param issuer   value of the "iss" claim
 * @param validity how long an access token stays valid
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, String issuer, Duration validity) {
}
