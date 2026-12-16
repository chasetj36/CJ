package com.chasetj36.gradekeeper.service;
import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
class CommunicationServiceTest {
 @Test void rejectsBlankAndOverlongMessages() {
  assertThrows(RuntimeException.class,()->CommunicationService.validateMessage(null));
  assertThrows(RuntimeException.class,()->CommunicationService.validateMessage("   "));
  assertThrows(RuntimeException.class,()->CommunicationService.validateMessage("a".repeat(1001)));
 }
 @Test void notificationsExposeOnlyRecognizedStudentTargets() {
  for (String type : List.of("grades", "reviews", "profile", "publication")) {
   var item = new HashMap<String, Object>(Map.of("destination", type + ":123"));
   CommunicationService.exposeStudentTarget(item);
   assertEquals(Map.of("destination", type, "targetType", type, "targetId", "123"), item);
  }
  for (String legacy : List.of("grades", "reviews", "profile", "student:42", "reviews:0", "profile:/path", "publication:0")) {
   var item = new HashMap<String, Object>(Map.of("destination", legacy));
   CommunicationService.exposeStudentTarget(item);
   assertEquals(Map.of("destination", legacy), item);
  }
 }

 @Test void trimsAndAcceptsBoundaryLength() {
  assertEquals("hello",CommunicationService.validateMessage(" hello "));
  assertEquals(1000,CommunicationService.validateMessage("a".repeat(1000)).length());
 }
}
