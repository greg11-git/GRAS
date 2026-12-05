package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.Device;
import com.gras.grasbackend.entity.Poste;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import com.gras.grasbackend.repository.DeviceRepository;
import com.gras.grasbackend.repository.PosteRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

@Service
public class DeviceService {

    private final DeviceRepository deviceRepository ;
    private final PosteRepository posteRepository;
    private final RoomAccessService roomAccess;

    public DeviceService(DeviceRepository deviceRepository, PosteRepository posteRepository,
            RoomAccessService roomAccess){
        this.deviceRepository=deviceRepository;
        this.posteRepository = posteRepository;
        this.roomAccess = roomAccess;
    }

    public List<Device> getAllDevices(Long roomId, String email){
        roomAccess.requirePermission(email, roomId, RoomPermission.MANAGE_DEVICES);
        return deviceRepository.findAllByRoom_Id(roomId);
    }

    public Optional<Device> getDeviceById(Long id, Long roomId, String email){
        roomAccess.requirePermission(email, roomId, RoomPermission.MANAGE_DEVICES);
        return deviceRepository.findByIdAndRoom_Id(id, roomId);
    }

    public Device createDevice(Device device, Long roomId, String email){
        validateDeviceCode(device.getDeviceCode());
        device.setId(null);
        device.setRoom(roomAccess.requirePermission(email, roomId, RoomPermission.MANAGE_DEVICES));
        device.setPoste(resolvePoste(device.getPoste(), roomId));
        if (device.getStatut() == null || device.getStatut().isBlank()) {
            device.setStatut("OFFLINE");
        }
        device.setCreatedAt(LocalDateTime.now());
        device.setUpdatedAt(LocalDateTime.now());
        return deviceRepository.save(device);
    }

    public Device updateDevice(Long id, Device changes, Long roomId, String email) {
        roomAccess.requirePermission(email, roomId, RoomPermission.MANAGE_DEVICES);
        validateDeviceCode(changes.getDeviceCode());
        Device device = deviceRepository.findByIdAndRoom_Id(id, roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Appareil introuvable"));
        device.setDeviceCode(changes.getDeviceCode());
        device.setPoste(resolvePoste(changes.getPoste(), roomId));
        device.setMqttClientId(changes.getMqttClientId());
        device.setStatut(changes.getStatut());
        device.setUpdatedAt(LocalDateTime.now());
        return deviceRepository.save(device);
    }

    @Transactional
    public boolean reportDeviceStatus(String deviceCode, String reportedStatus) {
        if (reportedStatus == null || reportedStatus.isBlank()) {
            return false;
        }
        String status = reportedStatus.strip().toUpperCase(java.util.Locale.ROOT);
        if (!List.of("ONLINE", "OFFLINE", "ERREUR").contains(status)) {
            return false;
        }
        Optional<Device> found = deviceRepository.findByDeviceCode(deviceCode);
        if (found.isEmpty()) {
            return false;
        }
        Device device = found.get();
        device.setStatut(status);
        device.setLastSeenAt(LocalDateTime.now());
        device.setUpdatedAt(LocalDateTime.now());
        deviceRepository.save(device);
        return true;
    }

    private Poste resolvePoste(Poste requestedPoste, Long roomId) {
        if (requestedPoste == null) {
            return null;
        }
        if (requestedPoste.getId() == null) {
            throw new IllegalArgumentException("Un poste valide est obligatoire");
        }
        return posteRepository.findByIdAndRoom_Id(requestedPoste.getId(), roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Poste introuvable"));
    }

    private void validateDeviceCode(String deviceCode) {
        if (deviceCode == null || !deviceCode.matches("[A-Za-z0-9._-]{1,100}")) {
            throw new IllegalArgumentException(
                    "Le code appareil doit contenir uniquement des lettres, chiffres, points, tirets ou soulignés");
        }
    }

    public void deleteDevice(Long id, Long roomId, String email) {
        roomAccess.requirePermission(email, roomId, RoomPermission.MANAGE_DEVICES);
        Device device = deviceRepository.findByIdAndRoom_Id(id, roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Appareil introuvable"));
        deviceRepository.delete(device);
    }
}
