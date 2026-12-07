package com.example.wearg7.ui
import com.example.wearg7.protocol.*
import com.example.wearg7.storage.StorageStatus
data class G7UiState(val title:String,val body:String,val pin:String,val primaryAction:String,val showRetry:Boolean,val showBluetoothSettings:Boolean,val isBusy:Boolean,val hasPermissions:Boolean,val recovery:Recovery=Recovery.Retry,val canConnect:Boolean=true)

internal val G7UiState.connectionPrimaryLabel: String?
    get() = primaryAction.takeUnless { recovery == Recovery.EditCode }

fun G7ConnectionState.toUiState(pin:String,hasPermissions:Boolean,storage:StorageStatus=StorageStatus.Ready):G7UiState {
    fun busy(text:String)=G7UiState("Conexión",text,pin,"Cancelar",false,false,true,hasPermissions)
    fun blocked(text:String)=G7UiState("Guardado de autenticación",text,pin,"Conectar sensor",false,false,false,hasPermissions,Recovery.None,false)
    if (this == G7ConnectionState.Idle || this == G7ConnectionState.StoragePending || this == G7ConnectionState.AdmissionBlocked || this is G7ConnectionState.Error) {
        when (storage) {
            StorageStatus.Recovering -> return blocked("Comprobando el guardado anterior")
            StorageStatus.Pending, StorageStatus.Unresolved -> return blocked("Guardado pendiente de comprobar. Puedes salir; todavía no se puede iniciar otra autenticación.")
            StorageStatus.Active -> if(this == G7ConnectionState.Idle || this == G7ConnectionState.AdmissionBlocked) return blocked("Ya hay una conexión en curso. Espera a que termine.")
            StorageStatus.HistoricalConfirmed -> if(this !is G7ConnectionState.Error) return G7UiState("Guardado anterior confirmado","Es una aceptación histórica; esta sesión no está autenticada.",pin,"Conectar sensor",true,false,false,hasPermissions)
            StorageStatus.PreviousRecovered -> if(this !is G7ConnectionState.Error) return G7UiState("Guardado anterior recuperado","Vuelve a conectar para autenticar esta sesión.",pin,"Conectar sensor",true,false,false,hasPermissions)
            else -> Unit
        }
    }
    return when(this) {
        is G7ConnectionState.Recovering -> G7UiState("Reconexión",presentation.text(0),pin,if(presentation.busy)"Cancelar" else "Reintentar",!presentation.busy,false,presentation.busy,hasPermissions,presentation.recovery)
        is G7ConnectionState.Glucose -> G7UiState("Glucosa",presentation.sensorAvailability,pin,if(presentation.busy)"Cancelar" else "Reintentar",!presentation.busy,false,presentation.busy,hasPermissions,presentation.recovery)
        G7ConnectionState.Idle -> G7UiState("DEXCOM G7","Código del sensor",pin,"Conectar sensor",false,false,false,hasPermissions)
        G7ConnectionState.Scanning -> busy("Buscando sensor...")
        is G7ConnectionState.SensorFound -> busy("Sensor candidato encontrado")
        G7ConnectionState.Connecting -> busy("Conectando...")
        G7ConnectionState.DiscoveringServices -> busy("Validando servicios Dexcom...")
        is G7ConnectionState.DexcomServicesReady -> busy("Servicios Dexcom encontrados. Preparando autenticación...")
        G7ConnectionState.StartingJPake -> busy("Autenticando...")
        G7ConnectionState.JPakeRound1 -> busy("Autenticando 1/3")
        G7ConnectionState.JPakeRound2 -> busy("Autenticando 2/3")
        G7ConnectionState.JPakeRound3 -> busy("Autenticando 3/3")
        G7ConnectionState.DerivingSharedKey -> busy("Calculando clave local...")
        is G7ConnectionState.AuthenticationProgress -> busy("En curso: ${stage.label()}")
        is G7ConnectionState.SharedKeyReady -> G7UiState("Clave local guardada","Autenticación del sensor no confirmada.",pin,"Volver a conectar",true,false,false,hasPermissions)
        G7ConnectionState.RemoteAccepted -> busy("Autenticación aceptada por el sensor. Guardado todavía sin confirmar.")
        G7ConnectionState.Persisting -> busy("Autenticación aceptada. Guardando…")
        G7ConnectionState.Authenticated -> G7UiState("Autenticado","Guardado confirmado. Todavía no hay lecturas de glucosa.",pin,"Volver a conectar",true,false,false,hasPermissions)
        G7ConnectionState.StoragePending -> blocked("Guardado pendiente de comprobar. Puedes salir sin esperar.")
        G7ConnectionState.AdmissionBlocked -> G7UiState("Conexión disponible","Ya puedes volver a conectar el sensor.",pin,"Conectar sensor",true,false,false,hasPermissions)
        is G7ConnectionState.Error -> G7UiState("Conexión",message,pin,when(recovery) {
            Recovery.RequestPermissions -> "Dar permisos"
            Recovery.ApplicationSettings -> "Permisos en ajustes"
            Recovery.BluetoothSettings -> "Activar Bluetooth"
            Recovery.LocationSettings -> "Activar ubicación"
            Recovery.EditCode -> "Editar código"
            Recovery.FollowupAlarmSettings -> "Abrir ajustes"
            Recovery.None -> "Volver"
            Recovery.Retry -> "Reintentar"
        },true,recovery == Recovery.BluetoothSettings,false,hasPermissions,recovery)
    }
}
