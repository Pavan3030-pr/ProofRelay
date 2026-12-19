package com.proofrelay.architecture;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ModuleBoundaryTest {
 private final Path root=Path.of("src/main/java/com/proofrelay");
 @Test void domainRemainsFrameworkIndependent() throws Exception {
 try(var files=Files.walk(root.resolve("core"))){
 var sources=files.filter(p->p.toString().endsWith(".java")).toList();
 assertFalse(sources.isEmpty());
 for(Path source:sources){
 String code=Files.readString(source);
 assertFalse(code.contains("org.springframework"),source.toString());
 assertFalse(code.contains("java.sql"),source.toString());
 assertFalse(code.contains("com.proofrelay.identity"),source.toString());
 assertFalse(code.contains("com.proofrelay.organization"),source.toString());
 }
 }
 }
 @Test void transportDoesNotAccessDatabaseDirectly() throws Exception {
 try(var files=Files.walk(root)){
 for(Path source:files.filter(p->p.toString().endsWith("Controller.java")).toList()){
 String code=Files.readString(source);
 assertFalse(code.contains("JdbcTemplate"),source.toString());
 assertFalse(code.contains("java.sql"),source.toString());
 }
 }
 }
}