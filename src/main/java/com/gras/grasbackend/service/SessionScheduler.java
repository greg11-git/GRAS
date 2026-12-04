package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.Session;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class SessionScheduler {

    private static final Logger log = LoggerFactory.getLogger(SessionScheduler.class);

    private final SessionService sessionService;

    public SessionScheduler(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @Scheduled(fixedDelayString = "${gras.sessions.check-interval-ms:1000}")
    public void checkSessions() {
        try {
            sessionService.checkAllActiveSessions();
        } catch (Exception exception) {
            log.error("Session expiration check failed; the scheduler will retry", exception);
        }
    }


}
