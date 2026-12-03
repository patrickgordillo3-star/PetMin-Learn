package com.petmin.learn.market;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface MobileLearnerRepository extends JpaRepository<MobileLearner,String>{
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select l from MobileLearner l where l.uid=:uid")
 Optional<MobileLearner> lock(@Param("uid")String uid);
}
