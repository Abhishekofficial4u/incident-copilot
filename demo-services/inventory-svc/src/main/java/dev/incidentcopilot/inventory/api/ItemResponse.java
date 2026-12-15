package dev.incidentcopilot.inventory.api;

import dev.incidentcopilot.inventory.item.InventoryItem;

/**
 * Stock level of one product, as returned by the API.
 *
 * @param sku       product identifier
 * @param name      product name
 * @param available units available to sell
 * @param reserved   units held for open orders
 * @param priceCents price of one unit in cents
 */
public record ItemResponse(String sku, String name, int available, int reserved, long priceCents) {

    /**
     * @param item entity to convert
     * @return API representation
     */
    public static ItemResponse from(InventoryItem item) {
        return new ItemResponse(item.getSku(), item.getName(), item.getAvailable(), item.getReserved(),
                item.getPriceCents());
    }
}
