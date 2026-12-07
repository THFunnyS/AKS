package org.example.jms;

import jakarta.jms.MapMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Задание 3: отправка сообщения об изменении сущности в JMS-топик.
 * Сообщение уходит только ПОСЛЕ успешного коммита транзакции БД,
 * чтобы в журнал не попали изменения, которые были откатены.
 */
@Component
public class ChangePublisher {
    public static final String TOPIC = "entity.changes";

    private static final Logger log = LoggerFactory.getLogger(ChangePublisher.class);

    private final JmsTemplate jmsTemplate;

    public ChangePublisher(JmsTemplate jmsTemplate) {
        this.jmsTemplate = jmsTemplate;
    }

    public void publish(String changeType, String entityClass, Long entityId, String details) {
        publish(changeType, entityClass, entityId, details, null);
    }

    public void publish(String changeType, String entityClass, Long entityId, String details, BigDecimal totalSum) {
        Runnable send = () -> {
            try {
                jmsTemplate.send(TOPIC, session -> {
                    MapMessage m = session.createMapMessage();
                    m.setString("changeType", changeType);
                    m.setString("entityClass", entityClass);
                    m.setLong("entityId", entityId);
                    m.setString("details", details);
                    m.setString("timestamp", LocalDateTime.now().toString());
                    if (totalSum != null) {
                        m.setString("totalSum", totalSum.toPlainString());
                    }
                    return m;
                });
            } catch (Exception e) {
                log.error("Не удалось отправить JMS-сообщение об изменении {} {}", entityClass, entityId, e);
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }
}
