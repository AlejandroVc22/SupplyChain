package com.supplychain.backend.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.supplychain.backend.domain.Shipment;
import com.supplychain.backend.domain.ShipmentStatus;

public interface ShipmentRepository extends JpaRepository<Shipment, Long> {
    @Query("""
        select s from Shipment s
        join fetch s.port p
        order by s.arrivalDateTime desc
        """)
    List<Shipment> findAllWithPort();

    @Query("""
        select count(s) from Shipment s
        where s.port.id = :portId and s.arrivalDateTime between :from and :to
        """)
    long countArrivalsBetween(@Param("portId") long portId, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    long countByPortIdAndStatusIn(long portId, List<ShipmentStatus> statuses);

    @Query("""
        select s from Shipment s
        join fetch s.port p
        where p.id = :portId
        order by s.arrivalDateTime desc
        """)
    List<Shipment> findByPortIdWithPort(@Param("portId") long portId);
}
