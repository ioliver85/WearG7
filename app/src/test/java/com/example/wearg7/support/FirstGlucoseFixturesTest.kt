package com.example.wearg7.support
import org.junit.Assert.*
import org.junit.Test
class FirstGlucoseFixturesTest {
 @Test fun fieldsAreIndependent() { val b=FirstGlucoseFixtures.packet(age=513,glucose=501,display=2,info=7);assertEquals(19,b.size);assertEquals(1,b[10].toInt());assertEquals(2,b[11].toInt());assertEquals(0x21,b[13].toInt());assertEquals(7,b[18].toInt()) }
}
