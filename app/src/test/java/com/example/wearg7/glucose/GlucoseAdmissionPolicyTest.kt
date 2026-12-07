package com.example.wearg7.glucose
import com.example.wearg7.support.FirstGlucoseFixtures.packet
import com.example.wearg7.protocol.G7Notification
import com.example.wearg7.bluetooth.G7GattUuids
import com.example.wearg7.logging.Event
import com.example.wearg7.logging.Outcome
import com.example.wearg7.logging.Reason
import com.example.wearg7.support.DiagnosticFixtures
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test
class GlucoseAdmissionPolicyTest {
 private fun read(b:ByteArray, policy:GlucoseAdmissionPolicy=GlucoseAdmissionPolicy())=policy.accept(G7Notification(G7GattUuids.ControlData,b,1,0,Instant.EPOCH),1)
 @Test fun profileRejectsInvalidAndUnknowns() {
  for(b in listOf(packet(status=1),packet(state=7),packet(state=5),packet(display=1),packet(glucose=13),packet(glucose=502),packet(seconds=1,age=2),packet().copyOf(20),packet().copyOf(18))) assertNull(read(b))
  for(g in listOf(40,501))assertEquals(g,read(packet(glucose=g))!!.glucoseMgDl)
  assertNotNull(read(packet(info=1)));assertNull(read(packet().also{it[0]=1}))
 }
 @Test fun belowDisplayRangeIsAdmittedWithoutNumberOrDiagnostic() {
  val diagnostics = DiagnosticFixtures()
  for (glucose in listOf(14, 38, 39)) {
   val reading = read(packet(glucose=glucose), GlucoseAdmissionPolicy(diagnostics.root))!!
   assertNull(reading.glucoseMgDl)
   assertEquals(3598L, reading.sensorMeasurementSeconds)
  }
  assertTrue(diagnostics.events.isEmpty())
  assertNull(read(packet(glucose=0)))
  assertNull(read(packet(glucose=38, state=2)))
  assertNull(read(packet(glucose=38, display=1)))
 }
 @Test fun invalidReadingReportsFirstFailedCheckOncePerCategory() {
  val diagnostics = DiagnosticFixtures()
  val policy = GlucoseAdmissionPolicy(diagnostics.root)

  repeat(2) {
   assertNull(read(packet(display=1, glucose=13), policy))
   assertNull(read(packet(glucose=13), policy))
   assertNull(read(packet(seconds=-1), policy))
   assertNull(read(packet(seconds=1, age=2), policy))
  }

  assertTrue(diagnostics.events.all { it.event == Event.READING_STATE && it.outcome == Outcome.REJECTED })
  assertEquals(listOf(
   Reason.READING_DISPLAY_ONLY,
   Reason.READING_GLUCOSE_OUT_OF_RANGE,
   Reason.READING_NEGATIVE_SENSOR_TIME,
   Reason.READING_AGE_EXCEEDS_SENSOR_TIME,
  ), diagnostics.events.map { it.reason })
  assertNotNull(read(packet(), policy))
 }
 @Test fun allNineOrderingRelationsAndDiscardDoesNotMoveReference() {
  for(dm in -1..1)for(ds in -1..1) {
   val p=GlucoseAdmissionPolicy();assertNotNull(read(packet(age=700,seconds=1700,sequence=10),p))
   val r=read(packet(age=700,seconds=1700+dm,sequence=10+ds),p)
   assertEquals(dm>0&&ds>0,r!=null)
   assertNotNull(read(packet(age=700,seconds=1702,sequence=12),p))
  }
 }
 @Test fun secondsTrendAndInfoAreIndependent() {val r=read(packet(age=2,trend=-20,info=1))!!;assertEquals(2000L,r.ageAtReceptionMs);assertEquals(-2.0,r.trendRate!!,0.0);assertNull(read(packet(trend=127))!!.trendRate)}

 @Test fun fullWordSentinelIsDistinctFromOutOfRangeAndDisplayOnly() {
  val diagnostics = DiagnosticFixtures()
  val policy = GlucoseAdmissionPolicy(diagnostics.root)
  assertNull(read(packet(glucose=0xFFFF, state=2), policy))
  assertEquals("Sensor en calentamiento", policy.availability)
  assertNull(read(packet(glucose=0xFFFF), policy))
  assertNull(read(packet(glucose=0x0FFF), policy))
  assertNull(read(packet(display=1), policy))
  assertEquals(listOf(Reason.READING_NO_GLUCOSE, Reason.READING_GLUCOSE_OUT_OF_RANGE,
   Reason.READING_DISPLAY_ONLY), diagnostics.events.map { it.reason })
  assertEquals(
   diagnostics.events.map { "REJECTED reason=${it.reason}" },
   diagnostics.lines().map { it.substringAfter("outcome=") },
  )
  assertNotNull(read(packet().also { it[16] = -1; it[17] = -1 }, policy))
 }

 @Test fun lengthsWrapAndResetAreNeverInferred() {
  for(size in (0..18)+listOf(20,38))assertNull(read(packet().copyOf(size)))
  val p=GlucoseAdmissionPolicy();assertNotNull(read(packet(age=700,sequence=65535),p));assertNull(read(packet(age=2,sequence=0),p))
 }
}
