package com.proofrelay.core;
import java.util.*;
import java.util.regex.Pattern;
public record Handover(String sender,String receiver,List<Requirement> requirements,Map<String,String> evidence,Status status){
 public enum Status { DRAFT,OFFERED,ACCEPTED,RETURNED,CANCELLED }
 private static final Pattern DIGEST=Pattern.compile("[a-f0-9]{64}");
 public record Requirement(String id,String description){
 public Requirement{if(id==null||id.isBlank()||description==null||description.isBlank())throw new IllegalArgumentException("Requirement ID and description are required");}}
 public Handover{
 if(sender==null||sender.isBlank()||receiver==null||receiver.isBlank()||sender.equals(receiver))throw new IllegalArgumentException("Distinct participants required");
 requirements=List.copyOf(requirements);evidence=Map.copyOf(evidence);Objects.requireNonNull(status);
 if(requirements.isEmpty())throw new IllegalArgumentException("At least one requirement is required");
 Set<String> ids=new HashSet<>();for(Requirement r:requirements)if(!ids.add(r.id()))throw new IllegalArgumentException("Duplicate requirement");
 evidence.forEach((id,digest)->{if(!ids.contains(id)||!DIGEST.matcher(digest).matches())throw new IllegalArgumentException("Invalid evidence");});
 if((status==Status.OFFERED||status==Status.ACCEPTED)&&!evidence.keySet().containsAll(ids))throw new IllegalArgumentException("Complete evidence required");
 }
 public static Handover draft(String sender,String receiver,List<Requirement> requirements){return new Handover(sender,receiver,requirements,Map.of(),Status.DRAFT);}
 public List<String> missingRequirements(){return requirements.stream().map(Requirement::id).filter(id->!evidence.containsKey(id)).toList();}
 public String owner(){return status==Status.ACCEPTED?receiver:sender;}
 public Handover attach(String actor,String id,String digest){requireActor(actor,sender);requireEditable();var next=new HashMap<>(evidence);next.put(id,digest);return new Handover(sender,receiver,requirements,next,status);}
 public Handover offer(String actor){requireActor(actor,sender);requireEditable();if(!missingRequirements().isEmpty())throw new IllegalStateException("Required evidence missing");return new Handover(sender,receiver,requirements,evidence,Status.OFFERED);}
 public Handover accept(String actor){requireActor(actor,receiver);requireOffered();return new Handover(sender,receiver,requirements,evidence,Status.ACCEPTED);}
 public Handover returnForChanges(String actor){requireActor(actor,receiver);requireOffered();return new Handover(sender,receiver,requirements,Map.of(),Status.RETURNED);}
 public Handover cancel(String actor){requireActor(actor,sender);if(status==Status.ACCEPTED||status==Status.CANCELLED)throw new IllegalStateException("Handover is locked");return new Handover(sender,receiver,requirements,evidence,Status.CANCELLED);}
 private void requireEditable(){if(status!=Status.DRAFT&&status!=Status.RETURNED)throw new IllegalStateException("Handover is locked");}
 private void requireOffered(){if(status!=Status.OFFERED)throw new IllegalStateException("Handover must be offered");}
 private static void requireActor(String actor,String expected){if(!expected.equals(actor))throw new SecurityException("Actor is not authorized");}
}