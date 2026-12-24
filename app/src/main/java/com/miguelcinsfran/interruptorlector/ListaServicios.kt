package com.miguelcinsfran.interruptorlector

data class ResultadoLista(val lista: String, val accesibilidadActiva: Boolean)

object EstadosInterruptor {
    fun estados(
        habilitado: Boolean,
        marcado: Boolean,
        attrHabilitado: Int,
        attrMarcado: Int,
    ): IntArray = buildList {
        if (habilitado) add(attrHabilitado)
        if (marcado) add(attrMarcado)
    }.toIntArray()
}

object ListaServicios {
    fun ajustesSeguros(valor: String?, falloSeguridad: Boolean): String? =
        if (falloSeguridad) null else valor.orEmpty()

    fun normalizar(texto: String): String? {
        val corte = texto.indexOf('/')
        if (corte <= 0 || corte == texto.lastIndex) return null
        val paquete = texto.substring(0, corte)
        var clase = texto.substring(corte + 1)
        if (clase.startsWith(".")) clase = paquete + clase
        return "$paquete/$clase"
    }

    fun mismoServicio(a: String, b: String): Boolean {
        val primera = normalizar(a) ?: return false
        val segunda = normalizar(b) ?: return false
        return primera == segunda
    }

    fun separar(lista: String?): List<String> =
        if (lista.isNullOrEmpty()) emptyList() else lista.split(':').filter { it.isNotEmpty() }

    fun unir(servicios: List<String>): String = servicios.joinToString(":")

    fun encender(actual: String?, lector: String): ResultadoLista {
        val servicios = separar(actual).toMutableList()
        if (servicios.none { mismoServicio(it, lector) }) servicios.add(lector)
        return resultado(servicios)
    }

    fun apagar(actual: String?, lectoresEncendidos: Collection<String>): ResultadoLista {
        val servicios = separar(actual).filter { entrada ->
            lectoresEncendidos.none { mismoServicio(entrada, it) }
        }
        return resultado(servicios)
    }

    fun quitar(actual: String?, servicio: String): ResultadoLista =
        apagar(actual, listOf(servicio))

    fun restaurar(valor: String?): ResultadoLista = resultado(separar(valor))

    private fun resultado(servicios: List<String>) =
        ResultadoLista(unir(servicios), servicios.isNotEmpty())
}
