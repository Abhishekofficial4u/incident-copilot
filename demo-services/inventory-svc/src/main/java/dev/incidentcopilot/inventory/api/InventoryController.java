package dev.incidentcopilot.inventory.api;

import dev.incidentcopilot.inventory.item.InventoryItemRepository;
import dev.incidentcopilot.inventory.item.ItemNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Stock levels: read them, and restock (used by the load test to keep traffic realistic). */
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

    /**
     * Body of the restock call.
     *
     * @param quantity units received, 1 to 100000
     */
    public record RestockRequest(@Positive @Max(100_000) int quantity) {
    }

    /**
     * Adds stock to a product.
     *
     * @param sku     product identifier
     * @param request how many units arrived
     * @return the product's stock after restocking
     */
    @PostMapping("/{sku}/restock")
    @Transactional
    @Operation(summary = "Add stock to a product")
    public ItemResponse restock(@PathVariable String sku, @Valid @RequestBody RestockRequest request) {
        var item = items.findBySkuForUpdate(sku).orElseThrow(() -> new ItemNotFoundException(sku));
        item.restock(request.quantity());
        return ItemResponse.from(item);
    }
}
