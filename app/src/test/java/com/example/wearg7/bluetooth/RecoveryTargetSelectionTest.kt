package com.example.wearg7.bluetooth

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecoveryTargetSelectionTest {
    @Test fun matchingRepeatedHandleIsNotAmbiguousAndDefaultPortNeverFallsBack()=runTest {
        val handle=Any()
        assertTrue(selectTargetCandidates(flowOf(SensorCandidate("target",handle),SensorCandidate("target",handle)),RecoveryTarget("target",1),12000) is ScanOutcome.Unique)
        var freeSearches=0
        val scanner=object:com.example.wearg7.support.TestCandidateScanner() {override suspend fun findSensor():ScanOutcome {freeSearches++;return ScanOutcome.NotFound}}
        try {scanner.findSensor(RecoveryTarget("target",1));fail("No debe usar búsqueda libre")}
        catch(f:com.example.wearg7.protocol.ConnectionFailure) {assertEquals(com.example.wearg7.protocol.FailureCategory.Incompatible,f.category)}
        assertEquals(0,freeSearches)
    }
    @Test fun onlyExactTargetAndFreshObservationsAreSelected()=runTest {
        val handle=Any()
        val result=selectTargetCandidates(flowOf(SensorCandidate("other",Any()),SensorCandidate("target",handle)),RecoveryTarget("target",1),12000)
        assertSame(handle,(result as ScanOutcome.Unique).candidate.handle)
        assertEquals(ScanOutcome.NotFound,selectTargetCandidates(flowOf(SensorCandidate("rotated",handle)),RecoveryTarget("target",1),12000))
    }
    @Test fun conflictingHandlesFailClosed()=runTest {
        val results=flowOf(SensorCandidate("target",Any()),SensorCandidate("target",Any()))
        assertEquals(ScanOutcome.Ambiguous,selectTargetCandidates(results,RecoveryTarget("target",1),12000))
    }
    @Test fun cancelClosesTheSource()=runTest {
        var closed=false
        val input=flow<SensorCandidate>{try{awaitCancellation()}finally{closed=true}}
        val job=launch{selectTargetCandidates(input,RecoveryTarget("target",1),12000)}
        runCurrent();job.cancelAndJoin();assertTrue(closed)
    }
}
