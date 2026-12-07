package org.example.service;

import org.example.dto.OrderDto;
import org.example.jms.ChangePublisher;
import org.example.model.Customer;
import org.example.model.CustomerOrder;
import org.example.repository.CustomerRepo;
import org.example.repository.OrderRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OrderService {
    private final OrderRepo orderRepo;
    private final CustomerRepo customerRepo;
    private final ChangePublisher publisher;

    public OrderService(OrderRepo orderRepo, CustomerRepo customerRepo, ChangePublisher publisher) {
        this.orderRepo = orderRepo;
        this.customerRepo = customerRepo;
        this.publisher = publisher;
    }

    // READ: Получить все заказы
    @Transactional(readOnly = true)
    public List<OrderDto> getAllOrders() {
        return orderRepo.findAll().stream().map(this::convertToDto).toList();
    }

    // READ: Получить один заказ
    @Transactional(readOnly = true)
    public OrderDto getOrderById(Long id) {
        return convertToDto(findOrder(id));
    }

    // Получить все данные для формы редактирования
    @Transactional(readOnly = true)
    public OrderDto getOrderFormById(Long id) {
        CustomerOrder order = findOrder(id);

        OrderDto dto = new OrderDto();
        dto.setId(order.getId());
        dto.setOrderDate(order.getOrderDate());
        dto.setStatus(order.getStatus());
        dto.setTotalSum(order.getTotalSum());
        dto.setCustomerId(order.getCustomer() == null ? null : order.getCustomer().getId());
        return dto;
    }

    // CREATE: Создать заказ
    @Transactional
    public OrderDto createOrder(OrderDto dto) {
        validateOrder(dto);

        CustomerOrder order = new CustomerOrder();
        copyToEntity(dto, order);

        CustomerOrder saved = orderRepo.save(order);
        publisher.publish("INSERT", "CustomerOrder", saved.getId(), describe(saved), saved.getTotalSum());
        return convertToDto(saved);
    }

    // UPDATE: Обновить заказ
    @Transactional
    public OrderDto updateOrder(Long id, OrderDto dto){
        CustomerOrder order = findOrder(id);
        validateOrder(dto);
        copyToEntity(dto, order);
        CustomerOrder saved = orderRepo.save(order);
        publisher.publish("UPDATE", "CustomerOrder", saved.getId(), describe(saved), saved.getTotalSum());
        return convertToDto(saved);
    }

    // DELETE: Удалить заказ
    @Transactional
    public void deleteOrder(Long id) {
        CustomerOrder order = findOrder(id);
        String details = describe(order);
        orderRepo.delete(order);
        publisher.publish("DELETE", "CustomerOrder", id, details, order.getTotalSum());
    }

    private String describe(CustomerOrder o) {
        return "orderDate=" + o.getOrderDate() + ", totalSum=" + o.getTotalSum()
                + ", status=" + o.getStatus()
                + ", customerId=" + (o.getCustomer() == null ? null : o.getCustomer().getId());
    }

    private CustomerOrder findOrder(Long id) {
        return orderRepo.findById(id).
                orElseThrow(() -> new IllegalArgumentException(
                        "Заказ с ID " + id + " не найден"
                ));
    }

    private void validateOrder(OrderDto dto) {
        if (dto.getTotalSum() == null || dto.getTotalSum().signum() <= 0) {
            throw new IllegalArgumentException("Сумма заказа должна быть больше нуля");
        }

        if (dto.getCustomerId() != null && !customerRepo.existsById(dto.getCustomerId())) {
            throw new IllegalArgumentException("Выбранный покупатель не найден");
        }
    }

    private void copyToEntity(OrderDto dto, CustomerOrder order) {
        order.setOrderDate(dto.getOrderDate());
        order.setTotalSum(dto.getTotalSum());
        order.setStatus(dto.getStatus() == null || dto.getStatus().isBlank() ? "not ready" : dto.getStatus().trim());

        if (dto.getCustomerId() == null) {
            order.setCustomer(null);
        } else {
            Customer customer = customerRepo.findById(dto.getCustomerId())
                    .orElseThrow(() -> new IllegalArgumentException("Покупатель не найден"));

            order.setCustomer(customer);
        }
    }

    private OrderDto convertToDto(CustomerOrder order) {
        Long customerId = order.getCustomer() != null ? order.getCustomer().getId() : null;

        String customerName = order.getCustomer() != null ? order.getCustomer().getName() : null;

        return new OrderDto(order.getId(), order.getOrderDate(), order.getTotalSum(), order.getStatus(), customerId, customerName);
    }
}
