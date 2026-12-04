package com.gras.grasbackend.mqtt;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import com.gras.grasbackend.entity.DeviceCommand;
import com.gras.grasbackend.service.DeviceCommandService;
import com.gras.grasbackend.service.DeviceService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
@ConditionalOnProperty(prefix = "gras.mqtt", name = "enabled", havingValue = "true")
public class MqttCommandDispatcher implements MqttCallbackExtended {

    private static final Logger log = LoggerFactory.getLogger(MqttCommandDispatcher.class);

    private final DeviceCommandService commandService;
    private final DeviceService deviceService;
    private final ObjectMapper objectMapper;
    private final String serverUri;
    private final String clientId;
    private final String username;
    private final String password;
    private final String topicPrefix;
    private final int qos;
    private final long acknowledgementTimeoutSeconds;
    private final AtomicBoolean connecting = new AtomicBoolean(false);

    private volatile MqttClient client;
    private volatile long nextConnectionAttemptAt;

    public MqttCommandDispatcher(
            DeviceCommandService commandService,
            DeviceService deviceService,
            ObjectMapper objectMapper,
            @Value("${gras.mqtt.server-uri:tcp://localhost:1883}") String serverUri,
            @Value("${gras.mqtt.client-id:gras-backend}") String clientId,
            @Value("${gras.mqtt.username:}") String username,
            @Value("${gras.mqtt.password:}") String password,
            @Value("${gras.mqtt.topic-prefix:gras/devices}") String topicPrefix,
            @Value("${gras.mqtt.qos:1}") int qos,
            @Value("${gras.mqtt.ack-timeout-seconds:30}") long acknowledgementTimeoutSeconds) {
        this.commandService = commandService;
        this.deviceService = deviceService;
        this.objectMapper = objectMapper;
        this.serverUri = serverUri;
        this.clientId = clientId;
        this.username = username;
        this.password = password;
        this.topicPrefix = topicPrefix.replaceAll("/+$", "");
        this.qos = Math.max(0, Math.min(2, qos));
        this.acknowledgementTimeoutSeconds = Math.max(5, acknowledgementTimeoutSeconds);
    }

    @PostConstruct
    public void initialize() throws MqttException {
        client = new MqttClient(serverUri, clientId, new MemoryPersistence());
        client.setCallback(this);
        client.setTimeToWait(5000);
    }

    @Scheduled(fixedDelayString = "${gras.mqtt.poll-interval-ms:1000}")
    public void dispatchCommands() {
        if (!ensureConnected()) {
            return;
        }

        LocalDateTime retryBefore = LocalDateTime.now().minusSeconds(acknowledgementTimeoutSeconds);
        List<DeviceCommand> commands = commandService.getDispatchableCommands(retryBefore);
        for (DeviceCommand command : commands) {
            try {
                if (!client.isConnected()) {
                    break;
                }
                String deviceCode = command.getDevice().getDeviceCode();
                if (deviceCode == null || deviceCode.isBlank()) {
                    log.warn("Skipping MQTT command {} because its device has no device code", command.getCommandId());
                    continue;
                }
                ObjectNode envelope = objectMapper.createObjectNode();
                envelope.put("commandId", command.getCommandId());
                envelope.put("type", command.getCommandType());
                if (command.getSession() != null) {
                    envelope.put("sessionId", command.getSession().getId());
                }
                envelope.set("payload", command.getPayload() == null
                        ? objectMapper.createObjectNode()
                        : objectMapper.readTree(command.getPayload()));
                envelope.put("issuedAt", LocalDateTime.now().toString());

                MqttMessage message = new MqttMessage(objectMapper.writeValueAsBytes(envelope));
                message.setQos(qos);
                message.setRetained(false);
                client.publish(topic(deviceCode, "commands"), message);
                commandService.markSent(command.getId());
            } catch (Exception exception) {
                log.warn("Could not publish MQTT command {}; it will be retried", command.getCommandId());
                break;
            }
        }
    }

    private synchronized boolean ensureConnected() {
        if (client == null) {
            return false;
        }
        if (client.isConnected()) {
            return true;
        }
        if (System.currentTimeMillis() < nextConnectionAttemptAt || !connecting.compareAndSet(false, true)) {
            return false;
        }

        try {
            MqttConnectOptions options = new MqttConnectOptions();
            options.setAutomaticReconnect(true);
            options.setCleanSession(false);
            options.setConnectionTimeout(5);
            options.setKeepAliveInterval(30);
            if (!username.isBlank()) {
                options.setUserName(username);
            }
            if (!password.isBlank()) {
                options.setPassword(password.toCharArray());
            }
            client.connect(options);
            subscribeToDeviceTopics();
            return true;
        } catch (MqttException exception) {
            nextConnectionAttemptAt = System.currentTimeMillis() + 10000;
            log.warn("MQTT broker unavailable; queued commands remain in the database outbox");
            return false;
        } finally {
            connecting.set(false);
        }
    }

    private void subscribeToDeviceTopics() {
        try {
            client.subscribe(topicPrefix + "/+/acks", qos);
            client.subscribe(topicPrefix + "/+/status", qos);
        } catch (MqttException exception) {
            log.warn("Could not subscribe to GRAS device MQTT topics");
        }
    }

    private String topic(String deviceCode, String suffix) {
        return topicPrefix + "/" + deviceCode + "/" + suffix;
    }

    @Override
    public void connectComplete(boolean reconnect, String serverURI) {
        if (reconnect) {
            subscribeToDeviceTopics();
        }
    }

    @Override
    public void connectionLost(Throwable cause) {
        log.warn("Connection to the MQTT broker was lost; automatic reconnect is enabled");
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) {
        String deviceCode = deviceCodeFromTopic(topic);
        if (deviceCode == null) {
            return;
        }
        try {
            JsonNode payload = objectMapper.readTree(new String(message.getPayload(), StandardCharsets.UTF_8));
            if (topic.endsWith("/acks")) {
                commandService.recordAcknowledgement(
                        deviceCode,
                        payload.path("commandId").asText(null),
                        payload.path("status").asText(null),
                        payload.path("error").asText(null));
            } else if (topic.endsWith("/status")) {
                deviceService.reportDeviceStatus(deviceCode, payload.path("status").asText(null));
            }
        } catch (Exception exception) {
            log.warn("Ignored malformed MQTT message from device {}", deviceCode);
        }
    }

    private String deviceCodeFromTopic(String topic) {
        String[] parts = topic.split("/");
        if (parts.length < 3) {
            return null;
        }
        String suffix = parts[parts.length - 1];
        if (!"acks".equals(suffix) && !"status".equals(suffix)) {
            return null;
        }
        return parts[parts.length - 2];
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
        // Database status is updated after the broker confirms the publish call.
    }

    @PreDestroy
    public void shutdown() {
        try {
            if (client != null && client.isConnected()) {
                client.disconnect();
            }
            if (client != null) {
                client.close();
            }
        } catch (MqttException exception) {
            log.warn("Could not close the MQTT client cleanly");
        }
    }
}
