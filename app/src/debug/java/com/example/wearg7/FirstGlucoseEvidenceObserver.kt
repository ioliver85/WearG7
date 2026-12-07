package com.example.wearg7
import com.example.wearg7.glucose.GlucoseEvidenceSink
/** Oráculo debug: aritmética independiente, sin helpers/modelos de producción. */
class FirstGlucoseEvidenceObserver:GlucoseEvidenceSink {
 enum class Result { Pending, Pass, Fail }
 @Volatile var result=Result.Pending;private set
 private var start=0L;private var deadline=0L;private var received=0L
 private var write:Long?=null;private var admission:Long?=null;private var firstFrame=true
 private var glucose:Int?=null;private var age=0L;private var eligible=false
 @Synchronized override fun begin(start:Long,deadline:Long){clear();this.start=start;this.deadline=deadline}
 @Synchronized override fun packet(bytes:ByteArray,received:Long) {
  // Leer la entrada directamente, sin reutilizar el parser de producción.
  if(bytes.size!=19)return
  fun u(i:Int)=bytes[i].toInt() and 255
  val word=u(12)+256*u(13);val seconds=(0..3).fold(0L){v,i->v or (u(2+i).toLong() shl (8*i))}
  this.received=received;glucose=word%4096;age=(u(10)+256*u(11))*1000L
  eligible=u(0)==78 && u(1)==0 && u(14)==6 && word/4096==0 && glucose!! in 14..501 && seconds<=Int.MAX_VALUE && seconds>=age/1000 && received>=start && received<deadline
 }
 @Synchronized override fun confirmed(at:Long){write=at}
 @Synchronized override fun admitted(at:Long){admission=at}
 @Synchronized override fun presented(text:String,at:Long,internalAge:Long?) {
  if(!text.contains("Recepción finalizada"))return
  val w=write;val a=admission
  var ok=eligible && w!=null && a!=null && w<deadline && a<deadline && at>=maxOf(received,w?:Long.MAX_VALUE)
  if(firstFrame) {ok=ok&&at-maxOf(received,w?:at)<=1000;firstFrame=false}
  val expectedAge=age+(at-received)
  ok=ok && internalAge==expectedAge
  val expectedGlucose = glucose?.let { if (it < 40) "BAJO" else "$it mg/dL" }
  val lines=text.lines();ok=ok && expectedGlucose != null && lines.contains(expectedGlucose)
  val minutes=lines.firstOrNull{it.startsWith("Hace ")}?.removePrefix("Hace ")?.removeSuffix(" min")?.toLongOrNull()
  val low=(age+(maxOf(received,at-1000)-received))/60000;val high=expectedAge/60000
  ok=ok && minutes!=null && minutes in low..high
  ok=ok && lines.contains("Tendencia no disponible")
  if(expectedAge>=601000)ok=ok && lines.contains("Lectura desactualizada")
  if(expectedAge<600000)ok=ok && !lines.contains("Lectura desactualizada")
  if(result!=Result.Fail)result=if(ok)Result.Pass else Result.Fail
 }
 @Synchronized override fun clear(){result=Result.Pending;glucose=null;age=0;write=null;admission=null;eligible=false;firstFrame=true}
 override fun toString()="FirstGlucoseEvidenceObserver(redactado)"
}
