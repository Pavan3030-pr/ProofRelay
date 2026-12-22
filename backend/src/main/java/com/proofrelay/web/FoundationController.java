package com.proofrelay.web;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
@RestController
@RequestMapping("/api")
public class FoundationController {
 private final DatabaseReadiness database;
 public FoundationController(DatabaseReadiness database){this.database=database;}
 @GetMapping("/ready") public ResponseEntity<Map<String,String>> ready(){
  boolean ready=database.ready();
  return ResponseEntity.status(ready?200:503).cacheControl(CacheControl.noStore()).body(Map.of("status",ready?"UP":"DOWN"));
 }
 @GetMapping("/health") public Map<String,String> health(){return Map.of("status","UP","phase","workflow");}
 public record EvidenceCheck(@NotEmpty @Size(max=20) List<@NotBlank @Size(max=80) String> requirements,@NotNull @Size(max=20) List<@NotBlank @Size(max=80) String> supplied){}
 public record CheckResult(boolean ready,List<String> missing){}
 @PostMapping("/preview/readiness") public CheckResult readiness(@Valid @RequestBody EvidenceCheck input){
 Set<String> supplied=new HashSet<>(input.supplied());
 List<String> missing=input.requirements().stream().distinct().filter(r->!supplied.contains(r)).toList();
 return new CheckResult(missing.isEmpty(),missing);
 }
}