package com.petmin.learn.store;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface StorePackageRepository extends JpaRepository<StorePackage,Long>{
 long countByQuestionCountAndCourseIsNotNullAndTopicIsNotNull(int questionCount);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select p from StorePackage p where p.id=:id")
 Optional<StorePackage> lockById(@org.springframework.data.repository.query.Param("id") Long id);
}
