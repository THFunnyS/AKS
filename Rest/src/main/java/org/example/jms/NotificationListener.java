package org.example.jms;

import jakarta.jms.JMSException;
import jakarta.jms.MapMessage;
import jakarta.jms.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Задания 5 и 6: проверяет условия и отправляет e-mail.
 *
 * Условия для уведомления:
 *  1) удалён покупатель (Customer, DELETE);
 *  2) заказ (CustomerOrder) с суммой >= app.notify.order-threshold.
 */
@Component
public class NotificationListener {
    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);

    private final JavaMailSender mailSender;
    private final String to;
    private final String from;
    private final BigDecimal orderThreshold;

    public NotificationListener(JavaMailSender mailSender,
                                @Value("${app.notify.to}") String to,
                                @Value("${app.notify.from}") String from,
                                @Value("${app.notify.order-threshold:5000}") BigDecimal orderThreshold) {
        this.mailSender = mailSender;
        this.to = to;
        this.from = from;
        this.orderThreshold = orderThreshold;
    }

    @JmsListener(destination = ChangePublisher.TOPIC)
    public void onMessage(Message message) throws JMSException {
        if (!(message instanceof MapMessage map)) {
            return;
        }
        if (!map.itemExists("changeType") || !map.itemExists("entityClass") || !map.itemExists("entityId")) {
            return;
        }

        String changeType = map.getString("changeType");
        String entityClass = map.getString("entityClass");
        long entityId = map.getLong("entityId");

        String reason = checkCondition(map, changeType, entityClass);
        if (reason == null) {
            return; // условие не выполнено - письмо не нужно
        }

        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setTo(to);
        mail.setSubject("[AKS] " + changeType + " " + entityClass + " #" + entityId);
        mail.setText(reason + "\n\nВремя: " + map.getString("timestamp")
                + "\nДанные: " + map.getString("details"));

        try {
            mailSender.send(mail);
            log.info("Уведомление отправлено на {}: {} {} #{}", to, changeType, entityClass, entityId);
        } catch (Exception e) {
            log.error("Не удалось отправить письмо", e);
        }
    }

    /** Возвращает причину уведомления или null, если условие не выполнено. */
    private String checkCondition(MapMessage map, String changeType, String entityClass) throws JMSException {
        if ("Customer".equals(entityClass) && "DELETE".equals(changeType)) {
            return "Удалён покупатель.";
        }
        if ("CustomerOrder".equals(entityClass) && map.itemExists("totalSum")) {
            BigDecimal sum = new BigDecimal(map.getString("totalSum"));
            if (sum.compareTo(orderThreshold) >= 0) {
                return "Сумма заказа " + sum + " достигла порога " + orderThreshold + ".";
            }
        }
        return null;
    }
}
