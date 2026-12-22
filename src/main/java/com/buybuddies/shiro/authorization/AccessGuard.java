package com.buybuddies.shiro.authorization;

import com.buybuddies.shiro.authorization.security.CustomUserDetails;
import com.buybuddies.shiro.data.depot.Depot;
import com.buybuddies.shiro.data.depot.DepotRepository;
import com.buybuddies.shiro.data.depot_item.StoredItem;
import com.buybuddies.shiro.data.depot_item.StoredItemRepository;
import com.buybuddies.shiro.data.grocery_list.GroceryList;
import com.buybuddies.shiro.data.grocery_list.GroceryListRepository;
import com.buybuddies.shiro.data.grocery_list_item.GroceryListItem;
import com.buybuddies.shiro.data.grocery_list_item.GroceryListItemRepository;
import com.buybuddies.shiro.data.home.Home;
import com.buybuddies.shiro.data.home.HomeRepository;
import com.buybuddies.shiro.data.user.User;
import com.buybuddies.shiro.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Single place that decides who may touch which resource.
 * Always checks against the database, never against ids or owners sent by the client.
 * Throws {@link ResourceNotFoundException} (404) or {@link AccessDeniedException} (403).
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AccessGuard {
    private final GroceryListRepository groceryListRepository;
    private final GroceryListItemRepository groceryListItemRepository;
    private final HomeRepository homeRepository;
    private final DepotRepository depotRepository;
    private final StoredItemRepository storedItemRepository;

    public void requireListAccess(Long listId, CustomUserDetails user) {
        GroceryList list = findList(listId);
        require(isOwner(list.getOwner(), user) || isMember(list.getMembers(), user));
    }

    public void requireListOwner(Long listId, CustomUserDetails user) {
        require(isOwner(findList(listId).getOwner(), user));
    }

    public void requireListItemAccess(Long itemId, CustomUserDetails user) {
        GroceryListItem item = groceryListItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Grocery list item not found"));
        requireListAccess(item.getGroceryList().getId(), user);
    }

    public void requireHomeAccess(Long homeId, CustomUserDetails user) {
        Home home = findHome(homeId);
        require(isOwner(home.getOwner(), user) || isMember(home.getMembers(), user));
    }

    public void requireHomeOwner(Long homeId, CustomUserDetails user) {
        require(isOwner(findHome(homeId).getOwner(), user));
    }

    public void requireDepotAccess(Long depotId, CustomUserDetails user) {
        Depot depot = depotRepository.findById(depotId)
                .orElseThrow(() -> new ResourceNotFoundException("Depot not found"));
        requireHomeAccess(depot.getHome().getId(), user);
    }

    public void requireStoredItemAccess(Long storedItemId, CustomUserDetails user) {
        StoredItem item = storedItemRepository.findById(storedItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Stored item not found"));
        requireDepotAccess(item.getDepot().getId(), user);
    }

    public void requireSelf(Long userId, CustomUserDetails user) {
        require(user.getId().equals(userId));
    }

    private GroceryList findList(Long listId) {
        return groceryListRepository.findById(listId)
                .orElseThrow(() -> new ResourceNotFoundException("Grocery list not found"));
    }

    private Home findHome(Long homeId) {
        return homeRepository.findById(homeId)
                .orElseThrow(() -> new ResourceNotFoundException("Home not found"));
    }

    private boolean isOwner(User owner, CustomUserDetails user) {
        return owner.getId().equals(user.getId());
    }

    private boolean isMember(Set<User> members, CustomUserDetails user) {
        return members.stream().anyMatch(member -> member.getId().equals(user.getId()));
    }

    private void require(boolean allowed) {
        if (!allowed) {
            throw new AccessDeniedException("Not allowed to access this resource");
        }
    }
}
