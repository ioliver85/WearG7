package com.example.wearg7.glucose
import com.example.wearg7.support.FirstGlucoseFixtures
import com.example.wearg7.protocol.G7Notification
import com.example.wearg7.bluetooth.G7GattUuids
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test
class ReadingFreshnessTest {
 @Test fun freshnessUsesOriginalReceptionAndMonotonicAge() {
  val r=GlucoseAdmissionPolicy().accept(G7Notification(G7GattUuids.ControlData,FirstGlucoseFixtures.packet(age=599),1,100,Instant.EPOCH),1)!!
  assertEquals(Freshness.Current,ReadingFreshness.classify(r,1099));assertEquals(Freshness.Stale,ReadingFreshness.classify(r,1100));assertEquals(Freshness.Unknown,ReadingFreshness.classify(r,99))
  assertEquals(601000L,ReadingFreshness.ageMs(r,2100));assertEquals(Instant.EPOCH.minusSeconds(599),r.measuredAtEstimate)
 }
}
