package dev.incidentcopilot.inventory.item;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Database access for {@link InventoryItem}. */
public interface InventoryItemRepository extends JpaRepository<InventoryItem, String> {

    /**
     * Loads an item and locks its row until the transaction ends ({@code SELECT ... FOR UPDATE}).
     *
     * <p>Used when reserving, so two concurrent orders cannot both take the last unit.
     * Holding this lock for a long time is also how chaos scenario 7 (database lock) is created.
     *
     * @param sku product identifier
     * @return the locked item, if it exists
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from InventoryItem i where i.sku = :sku")
    Optional<InventoryItem> findBySkuForUpdate(@Param("sku") String sku);
}
