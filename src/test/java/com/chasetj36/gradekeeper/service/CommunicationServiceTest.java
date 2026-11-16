package com.chasetj36.gradekeeper.service;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class CommunicationServiceTest {
 @Test void rejectsBlankAndOverlongMessages() {
  assertThrows(RuntimeException.class,()->CommunicationService.validateMessage(null));
  assertThrows(RuntimeException.class,()->CommunicationService.validateMessage("   "));
  assertThrows(RuntimeException.class,()->CommunicationService.validateMessage("a".repeat(1001)));
 }
 @Test void trimsAndAcceptsBoundaryLength() {
  assertEquals("hello",CommunicationService.validateMessage(" hello "));
  assertEquals(1000,CommunicationService.validateMessage("a".repeat(1000)).length());
 }
}
