package com.buybuddies.shiro.data.grocery_list_item;

import com.buybuddies.shiro.data.enums.PurchaseStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface GroceryListItemRepository extends JpaRepository<GroceryListItem, Long> {
    List<GroceryListItem> findByGroceryListId(Long groceryListId);
    List<GroceryListItem> findByGroceryListIdAndStatus(Long groceryListId, PurchaseStatus status);

    @Query("SELECT DISTINCT gli FROM GroceryListItem gli " +
            "JOIN gli.groceryList gl " +
            "LEFT JOIN gl.members m " +
            "WHERE gl.owner.firebaseUid = :userId " +
            "OR m.firebaseUid = :userId")
    List<GroceryListItem> findByOwnerIdOrMemberId(String userId);
}
