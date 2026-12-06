package org.example.jms;

import jakarta.jms.JMSException;
import jakarta.jms.MapMessage;
import jakarta.jms.Message;
import org.example.model.ChangeLog;
import org.example.repository.ChangeLogRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Задание 4: получает сообщения, проверяет тип и структуру
 * и создаёт запись в таблице change_log.
 */
@Component
public class JournalListener {
    private static final Logger log = LoggerFactory.getLogger(JournalListener.class);
    private static final Set<String> TYPES = Set.of("INSERT", "UPDATE", "DELETE");

    private final ChangeLogRepo changeLogRepo;

    public JournalListener(ChangeLogRepo changeLogRepo) {
        this.changeLogRepo = changeLogRepo;
    }

    @JmsListener(destination = ChangePublisher.TOPIC)
    public void onMessage(Message message) throws JMSException {
        // 1. проверка типа сообщения
        if (!(message instanceof MapMessage map)) {
            log.warn("Журнал: неожиданный тип сообщения {}", message.getClass().getSimpleName());
            return;
        }
        // 2. проверка структуры
        if (!map.itemExists("changeType") || !map.itemExists("entityClass") || !map.itemExists("entityId")) {
            log.warn("Журнал: в сообщении нет обязательных полей");
            return;
        }
        String changeType = map.getString("changeType");
        if (!TYPES.contains(changeType)) {
            log.warn("Журнал: неизвестный тип изменения {}", changeType);
            return;
        }

        // 3. запись в таблицу
        ChangeLog entry = new ChangeLog(
                changeType,
                map.getString("entityClass"),
                map.getLong("entityId"),
                map.getString("details"));
        changeLogRepo.save(entry);
        log.info("Журнал: {} {} #{}", changeType, entry.getEntityClass(), entry.getEntityId());
    }
}
