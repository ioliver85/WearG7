package com.example.wearg7.protocol

/** Metadatos de control exclusivamente; no conserva el paquete recibido. */
enum class ControlType { ROUND_INFO, AUTH_STATUS, BOND_READY, CHALLENGE, UNKNOWN, EMPTY }
class RoundControlObservation(
    val type: ControlType, val opcode: Int?, val length: Int, val status: Int? = null,
    val failure: FailureCategory? = null,
    val deferred: Boolean = false,
)

/** Lista permitida por ronda, sin adelantar autenticación ni renovar ningún plazo. */
class RoundControlPolicy {
    private val announced=BooleanArray(3)
    private val deferredUnknown=BooleanArray(3)
    fun classify(bytes:ByteArray,stage:ConnectionStage):RoundControlObservation {
        val round=when(stage) { ConnectionStage.Round1 -> 0; ConnectionStage.Round2 -> 1; ConnectionStage.Round3 -> 2; else -> -1 }
        val opcode=bytes.firstOrNull()?.toInt()?.and(255)
        fun result(type:ControlType,failure:FailureCategory?,status:Int?=null,deferred:Boolean=false) =
            RoundControlObservation(type,if(type==ControlType.UNKNOWN && bytes.size!=3) null else opcode,bytes.size,status,failure,deferred)
        if(opcode==null) return result(ControlType.EMPTY,FailureCategory.InvalidMessage)
        return when(opcode) {
            11 -> {
                if(bytes.size!=7) return result(ControlType.ROUND_INFO,FailureCategory.InvalidMessage)
                val status=bytes[1].toInt() and 255
                val which=bytes[2].toInt() and 255
                val size=(3..6).fold(0L){value,i -> value or ((bytes[i].toLong() and 255L) shl (8*(i-3)))}
                when {
                    round<0 || which!=round -> result(ControlType.ROUND_INFO,FailureCategory.UnexpectedMessage,status)
                    status!=0 -> result(ControlType.ROUND_INFO,FailureCategory.RemoteRejected,status)
                    size!=160L -> result(ControlType.ROUND_INFO,FailureCategory.InvalidMessage,status)
                    announced[round] -> result(ControlType.ROUND_INFO,FailureCategory.UnexpectedMessage,status)
                    else -> { announced[round]=true;result(ControlType.ROUND_INFO,null,status) }
                }
            }
            5 -> result(ControlType.AUTH_STATUS,if(bytes.size==3) FailureCategory.UnexpectedMessage else FailureCategory.InvalidMessage)
            3 -> result(ControlType.CHALLENGE,if(bytes.size==17) FailureCategory.UnexpectedMessage else FailureCategory.InvalidMessage)
            6,255 -> {
                val known=bytes.contentEquals(byteArrayOf(6,25)) || bytes.contentEquals(byteArrayOf(6,0)) || bytes.contentEquals(byteArrayOf(-1,6,1))
                result(ControlType.BOND_READY,if(known) FailureCategory.UnsupportedAuthenticationPath else FailureCategory.UnsupportedRemoteStatus)
            }
            else -> {
                if(bytes.size==3 && round>=0 && !deferredUnknown[round]) {
                    deferredUnknown[round]=true
                    result(ControlType.UNKNOWN,null,deferred=true)
                }else result(ControlType.UNKNOWN,FailureCategory.UnsupportedRemoteStatus)
            }
        }
    }
}
