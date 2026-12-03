package com.petmin.learn.market;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/mobile")
public class MobileGameController {
 private final MobileGameService game;public MobileGameController(MobileGameService game){this.game=game;}
 public record Answer(@NotNull UUID attemptId,@NotNull Long questionId,@NotNull @Min(0) @Max(3) Integer selectedAnswer){}
 @GetMapping("/quiz") public List<MobileGameService.PlayQuestion> quiz(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="free")String scope,@RequestParam(defaultValue="false")boolean fresh,@RequestParam(defaultValue="false")boolean selectedBanks,@RequestParam(name="packageId",required=false)List<Long> packageIds){return game.quiz(jwt.getSubject(),scope,fresh,packageIds,selectedBanks);}
 @PostMapping("/answers") public MobileGameService.AnswerResult answer(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Answer answer){return game.answer(jwt.getSubject(),answer.attemptId().toString(),answer.questionId(),answer.selectedAnswer());}
 @GetMapping("/library") public List<MobileGameService.LibraryPack> library(@AuthenticationPrincipal Jwt jwt){return game.library(jwt.getSubject());}
 @GetMapping("/progress") public MobileGameService.Progress progress(@AuthenticationPrincipal Jwt jwt){return game.progress(jwt.getSubject());}
 @PostMapping("/quizzes/{id}/opening-claim") public Map<String,Boolean> claim(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id){return Map.of("claimed",game.claimFreeOpening(jwt.getSubject(),id.toString()));}
 @ExceptionHandler(DataIntegrityViolationException.class) public ResponseEntity<Map<String,String>> concurrentSignup(){return ResponseEntity.status(409).body(Map.of("message","La cuenta se está preparando en otro dispositivo. Vuelve a intentarlo."));}
}
