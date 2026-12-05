package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.Device;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceRepository extends JpaRepository<Device, Long>{
    java.util.List<Device> findAllByRoom_Id(Long roomId);
    java.util.Optional<Device> findByIdAndRoom_Id(Long id, Long roomId);
    java.util.Optional<Device> findFirstByPoste_Id(Long posteId);
    java.util.Optional<Device> findByDeviceCode(String deviceCode);
}
