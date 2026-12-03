package com.petmin.learn.market;
import com.petmin.learn.store.StoreModels.Question;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class QuestionOrderTest {
 @Test void positionsAreNotConsecutiveOrACycleAndCorrectTextIsPreserved(){
  var source=List.of(new Question(1,"Tema","Prueba",List.of("Correcta","B","C","D"),0,"Explicación"));
  var random=new Random(314159);Integer previous=null;var sequences=new HashSet<String>();StringBuilder sequence=new StringBuilder();
  for(int i=0;i<1000;i++){
   var q=QuestionOrder.shuffle(source,previous,random).getFirst();assertNotEquals(previous,q.correctAnswer());assertEquals("Correcta",q.options().get(q.correctAnswer()));assertEquals(new HashSet<>(source.getFirst().options()),new HashSet<>(q.options()));previous=q.correctAnswer();sequence.append(previous);
   if(sequence.length()==5){sequences.add(sequence.toString());sequence.setLength(0);}
  }
  assertTrue(sequences.size()>40,"La selección no debe formar un ciclo fijo");
 }
 @Test void duplicateAlternativesAreRejectedIgnoringCaseAndWhitespace(){
  assertThrows(IllegalArgumentException.class,()->QuestionOrder.shuffle(List.of(new Question(1,"Tema","Prueba",List.of("A"," a ","C","D"),0,"Explicación")),null));
 }
}
