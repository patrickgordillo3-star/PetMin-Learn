package com.petmin.learn.market;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface UsedQuestionRepository extends JpaRepository<UsedQuestion,Long>{
 List<UsedQuestion> findByUidOrderByUsedAtDesc(String uid);
 Optional<UsedQuestion> findByUidAndFingerprint(String uid,String fingerprint);
 Optional<UsedQuestion> findByUidAndQuestionId(String uid,long questionId);
}
