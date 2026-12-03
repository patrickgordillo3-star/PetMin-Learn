package com.petmin.learn.store;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import java.time.Instant;
import java.util.*;
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder,String>{
 @EntityGraph(attributePaths="pack") Optional<PurchaseOrder> findByFirebaseUidAndRequestId(String uid,String requestId);
 @EntityGraph(attributePaths="pack") List<PurchaseOrder> findByFirebaseUidAndStatusAndModeInOrderByCreatedAtDesc(String uid,String status,Collection<String> modes);
 @EntityGraph(attributePaths="pack")
 Optional<PurchaseOrder> findFirstByFirebaseUidAndPackIdAndModeAndStatusOrderByCreatedAtDesc(String uid,Long packId,String mode,String status);
 @EntityGraph(attributePaths="pack") Optional<PurchaseOrder> findByIdAndFirebaseUid(String id,String uid);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @EntityGraph(attributePaths="pack")
 @Query("select o from PurchaseOrder o where o.providerOrderId=:remoteId")
 Optional<PurchaseOrder> lockByProviderOrderId(@org.springframework.data.repository.query.Param("remoteId") String remoteId);
 @Query("select o.providerOrderId from PurchaseOrder o where o.mode = 'MP_TEST' and o.status = 'PENDING' "
     + "and o.providerOrderId is not null and o.createdAt >= :since order by o.providerCheckedAt asc nulls first, o.createdAt asc")
 List<String> pendingProviderOrders(@org.springframework.data.repository.query.Param("since") Instant since,Pageable page);
 @EntityGraph(attributePaths="pack")
 List<PurchaseOrder> findByFirebaseUidAndModeOrderByCreatedAtDesc(String uid,String mode,Pageable page);
 @EntityGraph(attributePaths="pack")
 Page<PurchaseOrder> findAllByOrderByCreatedAtDescIdDesc(Pageable page);
 @EntityGraph(attributePaths="pack")
 Page<PurchaseOrder> findByModeAndStatusOrderByCreatedAtDescIdDesc(String mode,String status,Pageable page);
 long countByModeAndStatus(String mode,String status);
 long countByStatus(String status);
 boolean existsByFirebaseUidAndPackIdAndStatusAndIdNot(String uid,Long packId,String status,String id);
 @Query("select count(distinct o.firebaseUid) from PurchaseOrder o where o.status = 'APPROVED'")
 long countCustomersWithApprovedOrders();
 @Query("select o.pack.id from PurchaseOrder o where o.id=:id and o.mode='DEMO'")
 Optional<Long> findDemoPackageId(@org.springframework.data.repository.query.Param("id") String id);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @EntityGraph(attributePaths="pack")
 @Query("select o from PurchaseOrder o where o.id=:id and o.mode='DEMO'")
 Optional<PurchaseOrder> lockDemoOrder(@org.springframework.data.repository.query.Param("id") String id);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @EntityGraph(attributePaths="pack")
 @Query("select o from PurchaseOrder o where o.id=:id and o.firebaseUid=:uid")
 Optional<PurchaseOrder> lockOwned(@org.springframework.data.repository.query.Param("id") String id,@org.springframework.data.repository.query.Param("uid") String uid);
}
