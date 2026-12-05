package com.gras.grasbackend.service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.gras.grasbackend.entity.Device;
import com.gras.grasbackend.entity.DeviceCommand;
import com.gras.grasbackend.entity.Poste;
import com.gras.grasbackend.entity.Session;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import com.gras.grasbackend.repository.DeviceCommandRepository;
import com.gras.grasbackend.repository.DeviceRepository;
import com.gras.grasbackend.repository.PosteRepository;
import com.gras.grasbackend.repository.SessionRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.UUID;

@Service
public class DeviceCommandService {

    private final DeviceCommandRepository repository;
    private final DeviceRepository deviceRepository;
    private final PosteRepository posteRepository;
    private final SessionRepository sessionRepository;
    private final ObjectMapper objectMapper;
    private final RoomAccessService roomAccess;

    public DeviceCommandService(
            DeviceCommandRepository repository,
            DeviceRepository deviceRepository,
            PosteRepository posteRepository,
            SessionRepository sessionRepository,
            ObjectMapper objectMapper,
            RoomAccessService roomAccess) {
        this.repository = repository;
        this.deviceRepository = deviceRepository;
        this.posteRepository = posteRepository;
        this.sessionRepository = sessionRepository;
        this.objectMapper = objectMapper;
        this.roomAccess = roomAccess;
    }

    public List<DeviceCommand> getAllCommands(Long roomId, String email) {
        roomAccess.requirePermission(email, roomId, RoomPermission.MANAGE_DEVICES);
        return repository.findAllByRoom_Id(roomId);
    }

    public Optional<DeviceCommand> getCommandById(Long id, Long roomId, String email) {
        roomAccess.requirePermission(email, roomId, RoomPermission.MANAGE_DEVICES);
        return repository.findByIdAndRoom_Id(id, roomId);
    }

    public List<DeviceCommand> getDispatchableCommands(LocalDateTime retrySentBefore) {
        Map<Long, DeviceCommand> commands = new LinkedHashMap<>();
        repository.findTop100ByStatusOrderByIdAsc("EN_ATTENTE")
                .forEach(command -> commands.put(command.getId(), command));
        repository.findTop100ByStatusAndSentAtBeforeOrderByIdAsc("ENVOYEE", retrySentBefore)
                .forEach(command -> commands.putIfAbsent(command.getId(), command));
        return List.copyOf(commands.values());
    }

    @Transactional
    public void markSent(Long id) {
        repository.findById(id).ifPresent(command -> {
            if ("EN_ATTENTE".equals(command.getStatus()) || "ENVOYEE".equals(command.getStatus())) {
                command.setStatus("ENVOYEE");
                command.setSentAt(LocalDateTime.now());
                repository.save(command);
            }
        });
    }

    @Transactional
    public boolean recordAcknowledgement(
            String deviceCode, String commandId, String reportedStatus, String errorMessage) {
        if (deviceCode == null || deviceCode.isBlank() || commandId == null || commandId.isBlank()) {
            return false;
        }
        Optional<DeviceCommand> found = repository.findByCommandId(commandId);
        if (found.isEmpty()) {
            return false;
        }
        DeviceCommand command = found.get();
        if (command.getDevice() == null || !deviceCode.equals(command.getDevice().getDeviceCode())) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now();
        String status = reportedStatus == null ? "" : reportedStatus.strip().toUpperCase();
        if ("ACKNOWLEDGED".equals(status)) {
            if (!"ENVOYEE".equals(command.getStatus()) && !"EN_ATTENTE".equals(command.getStatus())
                    && !"ACKNOWLEDGEE".equals(command.getStatus())) {
                return false;
            }
            command.setStatus("ACKNOWLEDGEE");
            if (command.getAcknowledgedAt() == null) {
                command.setAcknowledgedAt(now);
            }
        } else if ("EXECUTED".equals(status)) {
            if ("ERREUR".equals(command.getStatus())) {
                return false;
            }
            command.setStatus("EXECUTEE");
            if (command.getAcknowledgedAt() == null) {
                command.setAcknowledgedAt(now);
            }
            if (command.getExecutedAt() == null) {
                command.setExecutedAt(now);
            }
        } else if ("ERROR".equals(status)) {
            if ("EXECUTEE".equals(command.getStatus())) {
                return false;
            }
            command.setStatus("ERREUR");
            command.setErrorMessage(errorMessage == null ? "Erreur remontée par l'appareil" : errorMessage);
        } else {
            return false;
        }
        repository.save(command);
        return true;
    }

    public DeviceCommand createCommand(DeviceCommand command, Long roomId, String email) {
        var room = roomAccess.requirePermission(email, roomId, RoomPermission.MANAGE_DEVICES);
        command.setId(null);
        if (command.getCommandType() == null || command.getCommandType().isBlank()) {
            throw new IllegalArgumentException("Le type de commande est obligatoire");
        }
        if (command.getCommandType().length() > 50) {
            throw new IllegalArgumentException("Le type de commande est trop long");
        }
        if (command.getDevice() == null || command.getDevice().getId() == null
                || command.getDevice().getId() <= 0) {
            throw new IllegalArgumentException("Un appareil valide est obligatoire");
        }
        command.setDevice(deviceRepository.findByIdAndRoom_Id(command.getDevice().getId(), roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Appareil introuvable")));
        if (command.getPoste() != null) {
            command.setPoste(resolvePoste(command.getPoste(), roomId));
        }
        if (command.getSession() != null) {
            Long sessionId = command.getSession().getId();
            if (sessionId == null) {
                throw new IllegalArgumentException("Un identifiant de session est obligatoire");
            }
            command.setSession(sessionRepository.findByIdAndRoom_Id(sessionId, roomId)
                    .orElseThrow(() -> new ResourceNotFoundException("Session introuvable")));
        }
        command.setRoom(room);
        command.setCommandId(UUID.randomUUID().toString());
        command.setStatus("EN_ATTENTE");
        command.setSentAt(null);
        command.setAcknowledgedAt(null);
        command.setExecutedAt(null);
        command.setErrorMessage(null);
        if (command.getPayload() != null) {
            try {
                objectMapper.readTree(command.getPayload());
            } catch (JacksonException exception) {
                throw new IllegalArgumentException("Le contenu de la commande doit être un JSON valide", exception);
            }
        }
        return repository.save(command);
    }

    public boolean enqueueStopForSession(Session session) {
        return enqueueForSession(session, "STOP", Map.of("sessionId", session.getId()));
    }

    public boolean enqueueForSession(Session session, String commandType, Map<String, ?> payload) {
        if (session.getId() == null || session.getPoste() == null || session.getPoste().getId() == null) {
            return false;
        }

        Optional<Device> device = deviceRepository.findFirstByPoste_Id(session.getPoste().getId());
        if (device.isEmpty()) {
            return false;
        }
        if (session.getRoom() == null || device.get().getRoom() == null
                || !session.getRoom().getId().equals(device.get().getRoom().getId())) {
            return false;
        }

        DeviceCommand command = new DeviceCommand();
        command.setRoom(session.getRoom());
        command.setCommandId(UUID.randomUUID().toString());
        command.setDevice(device.get());
        command.setPoste(session.getPoste());
        command.setSession(session);
        command.setCommandType(commandType);
        command.setStatus("EN_ATTENTE");
        try {
            command.setPayload(objectMapper.writeValueAsString(payload));
        } catch (JacksonException exception) {
            throw new IllegalArgumentException("Impossible de préparer la commande appareil", exception);
        }
        repository.save(command);
        return true;
    }

    public void deleteCommand(Long id, Long roomId, String email) {
        roomAccess.requirePermission(email, roomId, RoomPermission.MANAGE_DEVICES);
        DeviceCommand command = repository.findByIdAndRoom_Id(id, roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Commande introuvable"));
        repository.delete(command);
    }

    private Poste resolvePoste(Poste requestedPoste, Long roomId) {
        if (requestedPoste.getId() == null) {
            throw new IllegalArgumentException("Un poste valide est obligatoire");
        }
        return posteRepository.findByIdAndRoom_Id(requestedPoste.getId(), roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Poste introuvable"));
    }
}
