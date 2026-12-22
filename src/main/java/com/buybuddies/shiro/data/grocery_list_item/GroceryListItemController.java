package com.buybuddies.shiro.data.grocery_list_item;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.buybuddies.shiro.authorization.security.CustomUserDetails;
import com.buybuddies.shiro.authorization.AccessGuard;
import com.buybuddies.shiro.data.enums.PurchaseStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/grocery_list_items")
@RequiredArgsConstructor
@Slf4j
public class GroceryListItemController {
    private final AccessGuard accessGuard;
    private final GroceryListItemService groceryListItemService;

    @PostMapping
    public ResponseEntity<GroceryListItemDTO> createListItem(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestBody GroceryListItemDTO listItemDTO
    ) {
        log.info("Creating grocery list item for list: {}", listItemDTO.getGroceryListId());
        accessGuard.requireListAccess(listItemDTO.getGroceryListId(), currentUser);

        return new ResponseEntity<>(
                groceryListItemService.createListItem(listItemDTO),
                HttpStatus.CREATED
        );
    }

    @GetMapping("/user")
    public ResponseEntity<List<GroceryListItemDTO>> getAllUserItems(
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(groceryListItemService.getGroceryListItemsByUser(currentUser.getFirebaseUid()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<GroceryListItemDTO> getListItem(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long id
    ) {
        accessGuard.requireListItemAccess(id, currentUser);
        return ResponseEntity.ok(groceryListItemService.getListItem(id));
    }

    @GetMapping("/list/{listId}")
    public ResponseEntity<List<GroceryListItemDTO>> getItemsByList(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long listId
    ) {
        accessGuard.requireListAccess(listId, currentUser);
        return ResponseEntity.ok(groceryListItemService.getItemsByList(listId));
    }

    @GetMapping("/list/{listId}/status/{status}")
    public ResponseEntity<List<GroceryListItemDTO>> getItemsByListAndStatus(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long listId,
            @PathVariable PurchaseStatus status
    ) {
        accessGuard.requireListAccess(listId, currentUser);
        return ResponseEntity.ok(groceryListItemService.getItemsByListAndStatus(listId, status));
    }

    @PutMapping("/{id}")
    public ResponseEntity<GroceryListItemDTO> updateListItem(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long id,
            @RequestBody GroceryListItemDTO listItemDTO
    ) {
        log.info("Updating grocery list item: {}", id);
        accessGuard.requireListItemAccess(id, currentUser);
        return ResponseEntity.ok(groceryListItemService.updateListItem(id, listItemDTO));
    }

    @PostMapping("/create_or_update")
    public ResponseEntity<GroceryListItemDTO> createOrUpdateGroceryListItem(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestBody GroceryListItemDTO listItemDTO
    ) {
        Long id = listItemDTO.getId();
        accessGuard.requireListAccess(listItemDTO.getGroceryListId(), currentUser);

        if (id != null && groceryListItemService.exists(id)) {
            // The item can belong to a different list than the DTO claims, so check the item too
            accessGuard.requireListItemAccess(id, currentUser);
            log.info("Updating grocery list item: {}", id);
            return ResponseEntity.ok(groceryListItemService.updateListItem(id, listItemDTO));
        }

        log.info("Creating new grocery list item for listId: {}", listItemDTO.getGroceryListId());
        return new ResponseEntity<>(groceryListItemService.createListItem(listItemDTO), HttpStatus.CREATED);
    }


    @PatchMapping("/{id}/status")
    public ResponseEntity<GroceryListItemDTO> updateItemStatus(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long id,
            @RequestBody PurchaseStatus status
    ) {
        log.info("Updating status for item: {} to: {}", id, status);
        accessGuard.requireListItemAccess(id, currentUser);
        return ResponseEntity.ok(groceryListItemService.updateItemStatus(id, status));
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Void> deleteListItem(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestBody GroceryListItemDTO itemDTO
    ) {
        log.info("Deleting grocery list item: {}", itemDTO.getId());
        accessGuard.requireListItemAccess(itemDTO.getId(), currentUser);
        groceryListItemService.deleteListItem(itemDTO.getId());
        return ResponseEntity.noContent().build();
    }
}