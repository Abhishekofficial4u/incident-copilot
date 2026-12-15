package dev.incidentcopilot.payment.payment;

import dev.incidentcopilot.payment.gateway.GatewayDecision;
import dev.incidentcopilot.payment.gateway.PaymentGateway;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Authorizes payments. One payment per order, so a retried request never charges twice. */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository payments;
    private final PaymentGateway gateway;

    /**
     * @param payments payment repository
     * @param gateway  card network
     */
    public PaymentService(PaymentRepository payments, PaymentGateway gateway) {
        this.payments = payments;
        this.gateway = gateway;
    }

    /**
     * Charges an order, or returns the earlier result if this order was already charged.
     *
     * @param request what to charge
     * @return the payment, AUTHORIZED or DECLINED
     */
    public Payment authorize(PaymentRequest request) {
        var existing = payments.findByOrderId(request.orderId());
        if (existing.isPresent()) {
            log.info("Payment already exists for order {}, returning it", request.orderId());
            return existing.get();
        }

        GatewayDecision decision = gateway.authorize(request);
        Payment payment = decision.approved()
                ? Payment.authorized(request, decision.authCode())
                : Payment.declined(request, decision.declineReason());
        Payment saved;
        try {
            saved = payments.save(payment);
        } catch (DataIntegrityViolationException e) {
            // Two requests for the same order raced; the unique order_id kept only one. Return it.
            log.warn("Concurrent payment for order {}; returning the stored one", request.orderId());
            return payments.findByOrderId(request.orderId()).orElseThrow(() -> e);
        }

        if (decision.approved()) {
            log.info("Payment {} authorized for order {}: {} {} cents", saved.getId(), request.orderId(),
                    request.currency(), request.amountCents());
        } else {
            log.warn("Payment {} declined for order {}: {}", saved.getId(), request.orderId(),
                    decision.declineReason());
        }
        return saved;
    }

    /**
     * @param id payment id
     * @return the payment
     * @throws PaymentNotFoundException if it does not exist
     */
    @Transactional(readOnly = true)
    public Payment get(UUID id) {
        return payments.findById(id).orElseThrow(() -> new PaymentNotFoundException(id.toString()));
    }

    /**
     * @param orderId order id
     * @return the payment for that order
     * @throws PaymentNotFoundException if there is none
     */
    @Transactional(readOnly = true)
    public Payment forOrder(String orderId) {
        return payments.findByOrderId(orderId)
                .orElseThrow(() -> new PaymentNotFoundException("order " + orderId));
    }
}
