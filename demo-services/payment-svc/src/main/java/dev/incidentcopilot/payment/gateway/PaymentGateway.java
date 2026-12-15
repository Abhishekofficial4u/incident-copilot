package dev.incidentcopilot.payment.gateway;

import dev.incidentcopilot.payment.payment.PaymentRequest;

/**
 * The external card network. Only a simulator exists; the interface marks where a real
 * provider would plug in.
 */
public interface PaymentGateway {

    /**
     * Asks the card network to approve a charge.
     *
     * @param request what to charge
     * @return approval or decline
     */
    GatewayDecision authorize(PaymentRequest request);
}
