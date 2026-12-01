package com.petmin.learn.store;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder,String>{
 @EntityGraph(attributePaths="pack") Optional<PurchaseOrder> findByFirebaseUidAndRequestId(String uid,String requestId);
 @EntityGraph(attributePaths="pack") List<PurchaseOrder> findByFirebaseUidAndStatusAndModeOrderByCreatedAtDesc(String uid,String status,String mode);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @EntityGraph(attributePaths="pack")
 @Query("select o from PurchaseOrder o where o.id=:id and o.firebaseUid=:uid")
 Optional<PurchaseOrder> lockOwned(@org.springframework.data.repository.query.Param("id") String id,@org.springframework.data.repository.query.Param("uid") String uid);
}