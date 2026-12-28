package io.github.mertcnkksy.appointment;

import com.github.benmanes.caffeine.cache.Ticker;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@EnableConfigurationProperties(LimitProperties.class)
public class RequestLimits {

    private final Duration window;
    private final AttemptLimiter loginPerUser;
    private final AttemptLimiter loginPerIp;
    private final AttemptLimiter registrationPerIp;

    public RequestLimits(LimitProperties limits) {
        this.window = limits.window();
        this.loginPerUser = new AttemptLimiter(limits.loginPerUser(), window, Ticker.systemTicker());
        this.loginPerIp = new AttemptLimiter(limits.loginPerIp(), window, Ticker.systemTicker());
        this.registrationPerIp =
                new AttemptLimiter(limits.registrationPerIp(), window, Ticker.systemTicker());
    }

    public void beforeLogin(String username, String ip) {
        require(loginPerIp.tryAcquire(ip) && loginPerUser.tryAcquire(userKey(username, ip)));
    }

    public void afterSuccessfulLogin(String username, String ip) {
        loginPerIp.release(ip);
        loginPerUser.reset(userKey(username, ip));
    }

    public void beforeRegistration(String ip) {
        require(registrationPerIp.tryAcquire(ip));
    }

    private void require(boolean allowed) {
        if (!allowed) {
            throw new TooManyRequestsException(window);
        }
    }

    private static String userKey(String username, String ip) {
        return ip + "|" + username;
    }
}
