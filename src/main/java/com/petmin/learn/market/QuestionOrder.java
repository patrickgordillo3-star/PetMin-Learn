package com.petmin.learn.market;
import com.petmin.learn.store.StoreModels.Question;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
public final class QuestionOrder {
 private QuestionOrder(){}
 private static final SecureRandom RANDOM=new SecureRandom();
 public static String fingerprint(String prompt){
  try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Normalizer.normalize(prompt,Normalizer.Form.NFKC).strip().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ").getBytes(StandardCharsets.UTF_8)));}
  catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
 }
 public static List<Question> shuffle(List<Question> questions,Integer previous){
  return shuffle(questions,previous,RANDOM);
 }
 static List<Question> shuffle(List<Question> questions,Integer previous,Random random){
  var result=new ArrayList<Question>();
  for(var q:questions){
   if(q.options().size()!=4||q.correctAnswer()<0||q.correctAnswer()>3||q.options().stream().map(s->s.strip().toLowerCase(Locale.ROOT)).distinct().count()!=4)
    throw new IllegalArgumentException("Cada pregunta necesita cuatro alternativas diferentes y una respuesta correcta.");
   var choices=new ArrayList<>(q.options());String correct=choices.remove(q.correctAnswer());
   Collections.shuffle(choices,random);
   var slots=new ArrayList<>(List.of(0,1,2,3));slots.remove(previous);
   int position=slots.get(random.nextInt(slots.size()));choices.add(position,correct);
   result.add(new Question(q.id(),q.topic(),q.prompt(),List.copyOf(choices),position,q.explanation(),q.course(),q.subtopic()));previous=position;
  }
  return List.copyOf(result);
 }
}
