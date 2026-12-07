package com.example.wearg7.bluetooth

/** Solo API pública; se prueba sin Android con un adaptador de eventos. */
internal interface BondPlatform {
    fun observe(changed: (BondState) -> Unit, failed: (Exception) -> Unit): AutoCloseable
    fun read(): BondState
    fun request(): Boolean
    fun cancelOwnRequest() {}
}
