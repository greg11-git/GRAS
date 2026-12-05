package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.DeviceCommand;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DeviceCommandRepository extends JpaRepository<DeviceCommand, Long> {
    List<DeviceCommand> findAllByRoom_Id(Long roomId);
    Optional<DeviceCommand> findByIdAndRoom_Id(Long id, Long roomId);
    Optional<DeviceCommand> findByCommandId(String commandId);

    @EntityGraph(attributePaths = {"device", "session"})
    List<DeviceCommand> findTop100ByStatusOrderByIdAsc(String status);

    @EntityGraph(attributePaths = {"device", "session"})
    List<DeviceCommand> findTop100ByStatusAndSentAtBeforeOrderByIdAsc(
            String status, LocalDateTime sentBefore);
}
