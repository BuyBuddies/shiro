package com.buybuddies.shiro.data.grocery_list;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.buybuddies.shiro.authorization.security.CustomUserDetails;
import com.buybuddies.shiro.authorization.AccessGuard;
import com.buybuddies.shiro.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/grocery-lists")
@RequiredArgsConstructor
@Slf4j
public class GroceryListController {
    private final AccessGuard accessGuard;
    private final GroceryListService groceryListService;

    @PostMapping
    public ResponseEntity<GroceryListDTO> createGroceryList(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestBody GroceryListDTO groceryListDTO
    ) {
        log.info("Creating grocery list");

        groceryListDTO.setOwnerId(currentUser.getFirebaseUid());

        return new ResponseEntity<>(
                groceryListService.createGroceryList(groceryListDTO),
                HttpStatus.CREATED
        );
    }

    @GetMapping("/{listId}")
    public ResponseEntity<GroceryListDTO> getGroceryList(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long listId
    ) {
        log.info("Getting grocery list: {}", listId);

        accessGuard.requireListAccess(listId, currentUser);
        return ResponseEntity.ok(groceryListService.getGroceryList(listId));
    }

    @GetMapping
    public ResponseEntity<List<GroceryListDTO>> getMyLists(
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(groceryListService.getAllAccessibleLists(currentUser.getFirebaseUid()));
    }


    @PutMapping("/{listId}")
    public ResponseEntity<GroceryListDTO> updateGroceryList(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long listId,
            @RequestBody GroceryListDTO groceryListDTO
    ) {
        log.info("Updating grocery list: {}", listId);

        accessGuard.requireListOwner(listId, currentUser);

        return ResponseEntity.ok(groceryListService.updateGroceryList(listId, groceryListDTO));
    }

    @PutMapping("/{listId}/name")
    public ResponseEntity<GroceryListDTO> updateListName(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long listId,
            @RequestBody String name
    ) {
        log.info("Updating grocery list name: {}", listId);
        accessGuard.requireListOwner(listId, currentUser);

        GroceryListDTO existingList = groceryListService.getGroceryList(listId);
        existingList.setName(name);
        return ResponseEntity.ok(groceryListService.updateGroceryList(listId, existingList));
    }

    @PostMapping("/members/email")
    public ResponseEntity<GroceryListDTO> addMemberByEmail(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestBody GroceryListDTO listDto,
            @RequestParam String memberEmail
    ) {
        log.info("Adding member to list {}", listDto.getId());

        // Owner and members may invite. Only the id is used: the rest of the DTO is client input
        accessGuard.requireListAccess(listDto.getId(), currentUser);

        try {
            GroceryListDTO updatedList = groceryListService.addMemberByEmail(listDto.getId(), memberEmail);
            return ResponseEntity.ok(updatedList);
        } catch (ResourceNotFoundException e) {
            log.warn("List or invited user not found");
            return ResponseEntity.notFound().build();
        } catch (DuplicateKeyException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }

    @GetMapping("/{listId}/members")
    public ResponseEntity<List<String>> getListMembers(
            @PathVariable Long listId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        log.info("Fetching members for list {}", listId);
        accessGuard.requireListAccess(listId, currentUser);

        List<String> memberEmails = groceryListService.getListMemberEmails(listId);
        return ResponseEntity.ok(memberEmails);
    }

    @DeleteMapping("/{listId}/members/{memberFirebaseUid}")
    public ResponseEntity<GroceryListDTO> removeMember(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long listId,
            @PathVariable String memberFirebaseUid
    ) {
        log.info("Removing member from list {}", listId);

        accessGuard.requireListOwner(listId, currentUser);

        return ResponseEntity.ok(groceryListService.removeMember(listId, memberFirebaseUid));
    }

    @DeleteMapping("/{listId}/members")
    public ResponseEntity<GroceryListDTO> removeMemberByEmail(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long listId,
            @RequestParam String email
    ) {
        log.info("Removing member from list {}", listId);

        accessGuard.requireListOwner(listId, currentUser);

        try {
            GroceryListDTO updatedList = groceryListService.removeMemberByEmail(listId, email);
            return ResponseEntity.ok(updatedList);
        } catch (ResourceNotFoundException e) {
            log.warn("User to remove not found for list {}", listId);
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{listId}")
    public ResponseEntity<Void> deleteGroceryList(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long listId
    ) {
        log.info("Deleting grocery list: {}", listId);

        accessGuard.requireListOwner(listId, currentUser);

        groceryListService.deleteGroceryList(listId, currentUser.getFirebaseUid());
        return ResponseEntity.noContent().build();
    }
}