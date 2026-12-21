package es.urjc.kombo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import es.urjc.kombo.model.Order;

public record OrderDTO(
        Long id,
        Integer orderNumber,
        Long userId,
        List<OrderLineDTO> lines,
        Order.DeliveryType deliveryType,
        String deliveryAddress,
        Order.OrderStatus status,
        Order.PaymentMethod paymentMethod,
        boolean paid,
        String customerName,
        String customerEmail,
        String customerPhone,
        LocalDateTime createdAt,
        LocalDateTime deliveredAt,
        BigDecimal subtotal,
        BigDecimal deliveryCost,
        BigDecimal total,
        // Only in cancelled orders: the money the restaurant keeps; a paid order gives back the rest of the total
        BigDecimal cancellationFee,
        // Code to download the PDF ticket without a session (the anonymous customer who placed the order); only
        // whoever can read the order gets it
        String ticketCode
) {
}
