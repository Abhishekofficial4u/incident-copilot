package dev.incidentcopilot.inventory.api;

import dev.incidentcopilot.inventory.item.InventoryItemRepository;
import dev.incidentcopilot.inventory.item.ItemNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only view of stock levels. */
@RestController
@RequestMapping("/api/v1/inventory")
@Tag(name = "Inventory", description = "Stock levels per product")
public class InventoryController {

    private final InventoryItemRepository items;

    /** @param items stock repository */
    public InventoryController(InventoryItemRepository items) {
        this.items = items;
    }

    /** @return every product's stock, sorted by SKU */
    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "List stock for all products")
    public List<ItemResponse> list() {
        return items.findAll(Sort.by("sku")).stream().map(ItemResponse::from).toList();
    }

    /**
     * @param sku product identifier
     * @return that product's stock
     */
    @GetMapping("/{sku}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get stock for one product")
    public ItemResponse get(@PathVariable String sku) {
        return items.findById(sku).map(ItemResponse::from).orElseThrow(() -> new ItemNotFoundException(sku));
    }
}
