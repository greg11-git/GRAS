package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.Device;
import com.gras.grasbackend.entity.Poste;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import com.gras.grasbackend.repository.DeviceRepository;
import com.gras.grasbackend.repository.PosteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

@Service
public class DeviceService {

    private final DeviceRepository deviceRepository ;
    private final PosteRepository posteRepository;

    public DeviceService(DeviceRepository deviceRepository, PosteRepository posteRepository){
        this.deviceRepository=deviceRepository;
        this.posteRepository = posteRepository;
    }

    public List<Device> getAllDevices(){
        return deviceRepository.findAll();
    }

    public Optional<Device> getDeviceById(Long id){
        return deviceRepository.findById(id);
    }

    public Device createDevice(Device device){
        validateDeviceCode(device.getDeviceCode());
        device.setId(null);
        device.setPoste(resolvePoste(device.getPoste()));
        if (device.getStatut() == null || device.getStatut().isBlank()) {
            device.setStatut("OFFLINE");
        }
        device.setCreatedAt(LocalDateTime.now());
        device.setUpdatedAt(LocalDateTime.now());
        return deviceRepository.save(device);
    }

    public Device updateDevice(Long id, Device changes) {
        validateDeviceCode(changes.getDeviceCode());
        Device device = deviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appareil introuvable"));
        device.setDeviceCode(changes.getDeviceCode());
        device.setPoste(resolvePoste(changes.getPoste()));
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

    private Poste resolvePoste(Poste requestedPoste) {
        if (requestedPoste == null) {
            return null;
        }
        if (requestedPoste.getId() == null) {
            throw new IllegalArgumentException("Un poste valide est obligatoire");
        }
        return posteRepository.findById(requestedPoste.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Poste introuvable"));
    }

    private void validateDeviceCode(String deviceCode) {
        if (deviceCode == null || !deviceCode.matches("[A-Za-z0-9._-]{1,100}")) {
            throw new IllegalArgumentException(
                    "Le code appareil doit contenir uniquement des lettres, chiffres, points, tirets ou soulignés");
        }
    }

    public void deleteDevice(Long id) {
        deviceRepository.deleteById(id);
    }
}
