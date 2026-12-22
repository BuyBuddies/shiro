package com.buybuddies.shiro.data.depot_item;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface StoredItemRepository extends JpaRepository<StoredItem, Long> {
    List<StoredItem> findByDepotId(Long depotId);
    List<StoredItem> findByGroceryItemId(Long groceryItemId);
    List<StoredItem> findByDepotIdAndGroceryItemId(Long depotId, Long groceryItemId);
    List<StoredItem> findByDepotIdAndGroceryItemNameIgnoreCase(Long depotId, String groceryItemName);
    @Query("SELECT s FROM StoredItem s WHERE s.expirationDate < :date AND (s.depot.home.owner.id = :userId " +
            "OR EXISTS (SELECT m FROM s.depot.home.members m WHERE m.id = :userId))")
    List<StoredItem> findAccessibleExpiringBefore(Long userId, LocalDateTime date);
    List<StoredItem> findByDepotIdAndExpirationDateBefore(Long depotId, LocalDateTime date);
}
