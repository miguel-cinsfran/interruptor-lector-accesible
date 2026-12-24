package com.miguelcinsfran.interruptorlector

data class Lector(val componente: String, val nombre: String)

object EleccionLector {
    fun elegir(
        instalados: List<Lector>,
        encendidos: Collection<String>,
        ultimoVisto: String?,
        elegido: String? = null,
        paquetePropio: String = "com.miguelcinsfran.interruptorlector"
    ): Lector? {
        val candidatos = instalados.filter {
            it.componente.substringBefore('/') != paquetePropio
        }
        if (elegido != null) {
            candidatos.firstOrNull {
                ListaServicios.mismoServicio(it.componente, elegido)
            }?.let { return it }
        }
        candidatos.firstOrNull { candidato ->
            encendidos.any { ListaServicios.mismoServicio(candidato.componente, it) }
        }?.let { return it }
        if (ultimoVisto != null) {
            candidatos.firstOrNull {
                ListaServicios.mismoServicio(it.componente, ultimoVisto)
            }?.let { return it }
        }
        return candidatos.firstOrNull()
    }

    fun enUso(
        instalados: List<Lector>,
        encendidos: Collection<String>,
        ultimoVisto: String?,
        elegido: String? = null,
        paquetePropio: String = "com.miguelcinsfran.interruptorlector"
    ): Lector? {
        val candidatos = instalados.filter {
            it.componente.substringBefore('/') != paquetePropio
        }
        candidatos.firstOrNull { candidato ->
            encendidos.any { ListaServicios.mismoServicio(candidato.componente, it) }
        }?.let { return it }
        return elegir(instalados, encendidos, ultimoVisto, elegido, paquetePropio)
    }
}
