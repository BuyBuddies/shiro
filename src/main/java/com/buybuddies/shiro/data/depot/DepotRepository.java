package com.buybuddies.shiro.data.depot;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DepotRepository extends JpaRepository<Depot, Long> {
    @Query("SELECT d FROM Depot d WHERE d.home.owner.id = :userId OR EXISTS (SELECT m FROM d.home.members m WHERE m.id = :userId)")
    List<Depot> findAccessibleByUserId(Long userId);

    List<Depot> findByHomeId(Long homeId);
    List<Depot> findByHomeIdAndNameContainingIgnoreCase(Long homeId, String name);
}
