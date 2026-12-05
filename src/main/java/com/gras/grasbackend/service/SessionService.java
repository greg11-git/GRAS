package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.Session;
import com.gras.grasbackend.entity.Poste;
import com.gras.grasbackend.entity.Tarif;
import com.gras.grasbackend.entity.User;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import com.gras.grasbackend.repository.SessionRepository;
import com.gras.grasbackend.repository.PosteRepository;
import com.gras.grasbackend.repository.TarifRepository;
import com.gras.grasbackend.repository.UserRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Collection;

@Service
public class SessionService {

    private static final String WAITING = "EN_ATTENTE";
    private static final String RUNNING = "EN_COURS";
    private static final String PAUSED = "EN_PAUSE";
    private static final String FINISHED = "TERMINEE";
    private static final Collection<String> POSTE_IN_USE_STATUSES = List.of(RUNNING, PAUSED);

    private final SessionRepository sessionRepository;
    private final SessionEventService sessionEventService;
    private final DeviceCommandService deviceCommandService;
    private final PosteRepository posteRepository;
    private final TarifRepository tarifRepository;
    private final UserRepository userRepository;
    private final RoomAccessService roomAccess;

    public SessionService(
            SessionRepository sessionRepository,
            SessionEventService sessionEventService,
            DeviceCommandService deviceCommandService,
            PosteRepository posteRepository,
            TarifRepository tarifRepository,
            UserRepository userRepository,
            RoomAccessService roomAccess) {
        this.sessionRepository = sessionRepository;
        this.sessionEventService = sessionEventService;
        this.deviceCommandService = deviceCommandService;
        this.posteRepository = posteRepository;
        this.tarifRepository = tarifRepository;
        this.userRepository = userRepository;
        this.roomAccess = roomAccess;
    }

    public List<Session> getAllSessions(Long roomId, String actorEmail) {
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.READ_SESSIONS);
        return sessionRepository.findAllByRoom_Id(roomId);
    }

    public Optional<Session> getSessionById(Long id, Long roomId, String actorEmail) {
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.READ_SESSIONS);
        return sessionRepository.findByIdAndRoom_Id(id, roomId);
    }

    @Transactional
    public Session createSession(Session session, Long roomId, String actorEmail) {
        var room = roomAccess.requirePermission(actorEmail, roomId, RoomPermission.MANAGE_SESSIONS);
        session.setId(null);
        if (session.getPoste() == null || session.getPoste().getId() == null) {
            throw new IllegalArgumentException("Un poste est obligatoire");
        }
        if (session.getTarif() == null || session.getTarif().getId() == null) {
            throw new IllegalArgumentException("Un tarif est obligatoire");
        }
        Long posteId = session.getPoste().getId();
        Long tarifId = session.getTarif().getId();
        session.setPoste(posteRepository.findByIdAndRoom_Id(posteId, roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Poste introuvable")));
        session.setTarif(tarifRepository.findByIdAndRoom_Id(tarifId, roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Tarif introuvable")));
        if (!posteRepository.existsByIdAndTarifs_Id(posteId, tarifId)) {
            throw new IllegalArgumentException("Ce tarif n'est pas associé au poste sélectionné");
        }
        User actor = userRepository.findByEmailIgnoreCase(actorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur connecté introuvable"));
        session.setRoom(room);
        session.setCreatedBy(actor);
        session.setStatut(WAITING);
        session.setStartedAt(null);
        session.setPausedAt(null);
        session.setEndedAt(null);
        session.setTempsRestantsSeconds(null);
        session.setDureeInitialMinutes(session.getTarif().getDureeMinutes());
        session.setPrixApplique(session.getTarif().getPrix());
        LocalDateTime now = LocalDateTime.now();
        session.setCreatedAt(now);
        session.setUpdatedAt(now);
        Session saved = sessionRepository.save(session);
        sessionEventService.record(saved.getId(), "CREATED", Map.of("status", WAITING));
        return saved;
    }

    public void deleteSession(Long id, Long roomId, String actorEmail) {
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.MANAGE_SESSIONS);
        Session session = sessionRepository.findByIdAndRoom_Id(id, roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Session introuvable"));
        sessionRepository.delete(session);
    }

    @Transactional
    public Session startSession(Long id, Long roomId, String actorEmail) {
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.MANAGE_SESSIONS);
        Session session = findSession(id, roomId);
        if (!WAITING.equals(session.getStatut())) {
            throw new IllegalStateException("La session ne peut pas être démarrée");
        }

        if (session.getPoste() == null || session.getTarif() == null) {
            throw new IllegalArgumentException("Un poste et un tarif sont obligatoires pour démarrer la session");
        }
        Poste lockedPoste = posteRepository.findByIdAndRoom_IdForUpdate(session.getPoste().getId(), roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Poste introuvable"));
        if (!posteRepository.existsByIdAndTarifs_Id(lockedPoste.getId(), session.getTarif().getId())) {
            throw new IllegalArgumentException("Ce tarif n'est pas associé au poste sélectionné");
        }
        if (lockedPoste.getActif() != null && lockedPoste.getActif() == 0F) {
            throw new IllegalStateException("Le poste est désactivé");
        }
        if (sessionRepository.existsByPoste_IdAndStatutIn(lockedPoste.getId(), POSTE_IN_USE_STATUSES)) {
            throw new IllegalStateException("Ce poste dispose déjà d'une session active");
        }
        if (session.getTarif().getActif() != null && session.getTarif().getActif() == 0F) {
            throw new IllegalStateException("Le tarif est désactivé");
        }

        long initialSeconds = getInitialDurationSeconds(session);
        session.setTempsRestantsSeconds(initialSeconds);
        session.setStartedAt(LocalDateTime.now());
        session.setPausedAt(null);
        session.setEndedAt(null);
        session.setStatut(RUNNING);
        session.setUpdatedAt(LocalDateTime.now());
        session.setPrixApplique(session.getTarif().getPrix());

        Session saved = sessionRepository.save(session);
        boolean commandQueued = deviceCommandService.enqueueForSession(
                saved, "START", Map.of("sessionId", saved.getId(), "remainingSeconds", initialSeconds));
        sessionEventService.record(saved.getId(), "START", Map.of(
                "remainingSeconds", initialSeconds,
                "deviceCommandQueued", commandQueued));
        return saved;
    }

    @Transactional
    public Session pauseSession(Long id, Long roomId, String actorEmail) {
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.MANAGE_SESSIONS);
        Session session = findSession(id, roomId);
        if (!RUNNING.equals(session.getStatut())) {
            throw new IllegalStateException("La session ne peut pas être mise en pause");
        }

        LocalDateTime now = LocalDateTime.now();
        long remaining = getCurrentRemainingSeconds(session, now);
        if (remaining == 0) {
            return finishSession(session, now, 0, "EXPIRE");
        }

        session.setTempsRestantsSeconds(remaining);
        session.setStatut(PAUSED);
        session.setPausedAt(now);
        session.setUpdatedAt(now);
        Session saved = sessionRepository.save(session);
        boolean commandQueued = deviceCommandService.enqueueForSession(
                saved, "PAUSE", Map.of("sessionId", saved.getId(), "remainingSeconds", remaining));
        sessionEventService.record(saved.getId(), "PAUSE", Map.of(
                "remainingSeconds", remaining,
                "deviceCommandQueued", commandQueued));
        return saved;
    }

    @Transactional
    public Session resumeSession(Long id, Long roomId, String actorEmail) {
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.MANAGE_SESSIONS);
        Session session = findSession(id, roomId);
        if (!PAUSED.equals(session.getStatut())) {
            throw new IllegalStateException("La session ne peut pas être reprise");
        }

        long remaining = valueOrZero(session.getTempsRestantsSeconds());
        if (remaining == 0) {
            return finishSession(session, LocalDateTime.now(), 0, "EXPIRE");
        }

        LocalDateTime now = LocalDateTime.now();
        session.setStartedAt(now);
        session.setPausedAt(null);
        session.setStatut(RUNNING);
        session.setUpdatedAt(now);
        Session saved = sessionRepository.save(session);
        boolean commandQueued = deviceCommandService.enqueueForSession(
                saved, "RESUME", Map.of("sessionId", saved.getId(), "remainingSeconds", remaining));
        sessionEventService.record(saved.getId(), "RESUME", Map.of(
                "remainingSeconds", remaining,
                "deviceCommandQueued", commandQueued));
        return saved;
    }

    @Transactional
    public Session addTime(Long id, int minutes, Long roomId, String actorEmail) {
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.MANAGE_SESSIONS);
        Session session = findSession(id, roomId);
        if (!RUNNING.equals(session.getStatut()) && !PAUSED.equals(session.getStatut())) {
            throw new IllegalStateException("Impossible d'ajouter du temps à cette session");
        }
        if (minutes <= 0) {
            throw new IllegalArgumentException("Le nombre de minutes doit être supérieur à 0");
        }

        LocalDateTime now = LocalDateTime.now();
        long currentRemaining = RUNNING.equals(session.getStatut())
                ? getCurrentRemainingSeconds(session, now)
                : valueOrZero(session.getTempsRestantsSeconds());
        long secondsAdded = Math.multiplyExact((long) minutes, 60L);
        long newRemaining = Math.addExact(currentRemaining, secondsAdded);
        BigDecimal priceAdded = calculateAddedPrice(session, minutes);

        session.setTempsRestantsSeconds(newRemaining);
        if (priceAdded.signum() > 0) {
            BigDecimal currentPrice = session.getPrixApplique() == null
                    ? BigDecimal.ZERO
                    : session.getPrixApplique();
            session.setPrixApplique(currentPrice.add(priceAdded));
        }
        if (RUNNING.equals(session.getStatut())) {
            session.setStartedAt(now);
        }
        session.setUpdatedAt(now);
        Session saved = sessionRepository.save(session);
        Map<String, Object> details = new HashMap<>();
        details.put("minutesAdded", minutes);
        details.put("secondsAdded", secondsAdded);
        details.put("remainingSeconds", newRemaining);
        details.put("priceAdded", priceAdded);
        boolean commandQueued = deviceCommandService.enqueueForSession(saved, "ADD_TIME", Map.of(
                "sessionId", saved.getId(),
                "minutesAdded", minutes,
                "remainingSeconds", newRemaining));
        details.put("deviceCommandQueued", commandQueued);
        sessionEventService.record(saved.getId(), "ADD_TIME", details);
        return saved;
    }

    @Transactional
    public Session stopSession(Long id, Long roomId, String actorEmail) {
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.MANAGE_SESSIONS);
        Session session = findSession(id, roomId);
        if (!RUNNING.equals(session.getStatut()) && !PAUSED.equals(session.getStatut())) {
            throw new IllegalStateException("La session ne peut pas être arrêtée");
        }

        LocalDateTime now = LocalDateTime.now();
        long remaining = RUNNING.equals(session.getStatut())
                ? getCurrentRemainingSeconds(session, now)
                : valueOrZero(session.getTempsRestantsSeconds());
        return finishSession(session, now, remaining, "STOP");
    }

    @Transactional
    public Session checkSessionExpiration(Long id, Long roomId, String actorEmail) {
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.READ_SESSIONS);
        Session session = findSession(id, roomId);
        if (RUNNING.equals(session.getStatut())) {
            LocalDateTime now = LocalDateTime.now();
            long remaining = getCurrentRemainingSeconds(session, now);
            if (remaining == 0) {
                return finishSession(session, now, 0, "EXPIRE");
            }
        }
        return session;
    }

    @Transactional
    public void checkAllActiveSessions() {
        LocalDateTime now = LocalDateTime.now();
        for (Long sessionId : sessionRepository.findIdsByStatut(RUNNING)) {
            Session session = sessionRepository.findByIdForUpdate(sessionId).orElse(null);
            if (session == null || !RUNNING.equals(session.getStatut())) {
                continue;
            }
            if (session.getStartedAt() == null || session.getTempsRestantsSeconds() == null) {
                continue;
            }
            if (getCurrentRemainingSeconds(session, now) == 0) {
                finishSession(session, now, 0, "EXPIRE");
            }
        }
    }

    private Session finishSession(Session session, LocalDateTime endedAt, long remaining, String eventType) {
        session.setTempsRestantsSeconds(remaining);
        session.setStatut(FINISHED);
        session.setEndedAt(endedAt);
        session.setPausedAt(null);
        session.setUpdatedAt(endedAt);
        Session saved = sessionRepository.save(session);

        boolean stopCommandQueued = deviceCommandService.enqueueStopForSession(saved);
        Map<String, Object> details = new HashMap<>();
        details.put("remainingSeconds", remaining);
        details.put("stopCommandQueued", stopCommandQueued);
        sessionEventService.record(saved.getId(), eventType, details);
        return saved;
    }

    private Session findSession(Long id, Long roomId) {
        return sessionRepository.findByIdAndRoom_IdForUpdate(id, roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Session introuvable"));
    }

    private long getInitialDurationSeconds(Session session) {
        Integer minutes = session.getDureeInitialMinutes();
        if (minutes == null && session.getTarif() != null) {
            minutes = session.getTarif().getDureeMinutes();
        }
        if (minutes != null && minutes > 0) {
            session.setDureeInitialMinutes(minutes);
            return Math.multiplyExact(minutes.longValue(), 60L);
        }
        long existing = valueOrZero(session.getTempsRestantsSeconds());
        if (existing <= 0) {
            throw new IllegalArgumentException("La durée de la session doit être supérieure à 0");
        }
        return existing;
    }

    private BigDecimal calculateAddedPrice(Session session, int minutes) {
        Tarif tarif = session.getTarif();
        if (tarif == null || tarif.getDureeMinutes() == null || tarif.getDureeMinutes() <= 0
                || tarif.getPrix() == null) {
            return BigDecimal.ZERO;
        }
        return tarif.getPrix()
                .multiply(BigDecimal.valueOf(minutes))
                .divide(BigDecimal.valueOf(tarif.getDureeMinutes()), 6, RoundingMode.HALF_UP);
    }

    private long getCurrentRemainingSeconds(Session session, LocalDateTime now) {
        long storedRemaining = valueOrZero(session.getTempsRestantsSeconds());
        if (session.getStartedAt() == null) {
            return storedRemaining;
        }
        long elapsed = Math.max(0, Duration.between(session.getStartedAt(), now).getSeconds());
        return Math.max(0, storedRemaining - elapsed);
    }

    private long valueOrZero(Long value) {
        return value == null ? 0 : value;
    }
}
