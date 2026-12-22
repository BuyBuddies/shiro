package com.buybuddies.shiro.data.depot;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.buybuddies.shiro.authorization.security.CustomUserDetails;
import com.buybuddies.shiro.authorization.AccessGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/depots")
@RequiredArgsConstructor
public class DepotController {
    private final AccessGuard accessGuard;
    private final DepotService depotService;

    @PostMapping
    public ResponseEntity<DepotDTO> createDepot(
            @RequestBody DepotDTO depotDTO,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        accessGuard.requireHomeAccess(depotDTO.getHomeId(), currentUser);
        return new ResponseEntity<>(depotService.createDepot(depotDTO), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DepotDTO> getDepot(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        accessGuard.requireDepotAccess(id, currentUser);
        return ResponseEntity.ok(depotService.getDepot(id));
    }

    @GetMapping
    public ResponseEntity<List<DepotDTO>> getAllDepots(
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(depotService.getAccessibleDepots(currentUser.getId()));
    }

    @GetMapping("/home/{homeId}")
    public ResponseEntity<List<DepotDTO>> getDepotsByHome(
            @PathVariable Long homeId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        accessGuard.requireHomeAccess(homeId, currentUser);
        return ResponseEntity.ok(depotService.getDepotsByHome(homeId));
    }

    @GetMapping("/home/{homeId}/search")
    public ResponseEntity<List<DepotDTO>> searchDepotsByHome(
            @PathVariable Long homeId,
            @RequestParam String name,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        accessGuard.requireHomeAccess(homeId, currentUser);
        return ResponseEntity.ok(depotService.searchDepotsByHome(homeId, name));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DepotDTO> updateDepot(
            @PathVariable Long id,
            @RequestBody DepotDTO depotDTO,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        accessGuard.requireDepotAccess(id, currentUser);
        if (depotDTO.getHomeId() != null) {
            accessGuard.requireHomeAccess(depotDTO.getHomeId(), currentUser);
        }
        return ResponseEntity.ok(depotService.updateDepot(id, depotDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDepot(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        accessGuard.requireDepotAccess(id, currentUser);
        depotService.deleteDepot(id);
        return ResponseEntity.noContent().build();
    }
}