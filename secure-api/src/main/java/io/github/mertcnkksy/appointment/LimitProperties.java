package io.github.mertcnkksy.appointment;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("app.limits")
public record LimitProperties(
        Duration window, int loginPerUser, int loginPerIp, int registrationPerIp) {
}
