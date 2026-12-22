package com.buybuddies.shiro.data.home;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.buybuddies.shiro.authorization.security.CustomUserDetails;
import com.buybuddies.shiro.authorization.AccessGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/homes")
@RequiredArgsConstructor
public class HomeController {
    private final AccessGuard accessGuard;
    private final HomeService homeService;

    @PostMapping
    public ResponseEntity<HomeDTO> createHome(
            @RequestBody HomeDTO homeDTO,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        homeDTO.setOwnerId(currentUser.getId());
        return new ResponseEntity<>(homeService.createHome(homeDTO), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<HomeDTO> getHome(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        accessGuard.requireHomeAccess(id, currentUser);
        return ResponseEntity.ok(homeService.getHome(id));
    }

    @GetMapping
    public ResponseEntity<List<HomeDTO>> getAllHomes(
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(homeService.getAccessibleHomes(currentUser.getId()));
    }

    @GetMapping("/owner/{ownerId}")
    public ResponseEntity<List<HomeDTO>> getHomesByOwner(
            @PathVariable Long ownerId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        accessGuard.requireSelf(ownerId, currentUser);
        return ResponseEntity.ok(homeService.getHomesByOwner(ownerId));
    }

    @GetMapping("/member/{userId}")
    public ResponseEntity<List<HomeDTO>> getHomesByMember(
            @PathVariable Long userId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        accessGuard.requireSelf(userId, currentUser);
        return ResponseEntity.ok(homeService.getHomesByMember(userId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<HomeDTO> updateHome(
            @PathVariable Long id,
            @RequestBody HomeDTO homeDTO,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        accessGuard.requireHomeOwner(id, currentUser);
        return ResponseEntity.ok(homeService.updateHome(id, homeDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteHome(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        accessGuard.requireHomeOwner(id, currentUser);
        homeService.deleteHome(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{homeId}/members/{userId}")
    public ResponseEntity<HomeDTO> addMember(
            @PathVariable Long homeId,
            @PathVariable Long userId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        accessGuard.requireHomeOwner(homeId, currentUser);
        return ResponseEntity.ok(homeService.addMember(homeId, userId));
    }

    @DeleteMapping("/{homeId}/members/{userId}")
    public ResponseEntity<HomeDTO> removeMember(
            @PathVariable Long homeId,
            @PathVariable Long userId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        // Members may leave on their own; removing someone else is up to the owner
        accessGuard.requireHomeAccess(homeId, currentUser);
        if (!currentUser.getId().equals(userId)) {
            accessGuard.requireHomeOwner(homeId, currentUser);
        }
        return ResponseEntity.ok(homeService.removeMember(homeId, userId));
    }
}