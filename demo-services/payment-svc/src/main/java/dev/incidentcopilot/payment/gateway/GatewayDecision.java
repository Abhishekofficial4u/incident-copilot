package dev.incidentcopilot.payment.gateway;

/**
 * The card gateway's answer.
 *
 * @param approved      true when the charge is approved
 * @param authCode      authorization code when approved
 * @param declineReason decline code when not approved, for example {@code card_declined}
 */
public record GatewayDecision(boolean approved, String authCode, String declineReason) {

    /**
     * @param authCode authorization code
     * @return an approval
     */
    public static GatewayDecision approve(String authCode) {
        return new GatewayDecision(true, authCode, null);
    }

    /**
     * @param reason decline code
     * @return a decline
     */
    public static GatewayDecision decline(String reason) {
        return new GatewayDecision(false, null, reason);
    }
}
