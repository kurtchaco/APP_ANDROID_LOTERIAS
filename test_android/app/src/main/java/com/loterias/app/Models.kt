package com.loterias.app

data class SorteoNumero(
    val posicion: Int,
    val numero: String
)

data class SorteoTurno(
    val turno: String,
    val fecha: String,
    val sueno: String?,
    val numeros: List<SorteoNumero>
)

data class PrediccionNumero(
    val pos: Int,
    val numero: String,
    val dosCifras: String,
    val baseSorteo: String,
    val probabilidad: String
)

data class PrediccionTurno(
    val turno: String,
    val fechaText: String,
    val numeros: List<PrediccionNumero>
)

data class ModeloGanadorInfo(
    val modelo: String,
    val alternativa: Int,
    val perfil: String,
    val etiqueta: String,
    val fechaReferencia: String = "",
    val semanaDesde: String = "",
    val semanaHasta: String = "",
    val roiGlobal: Double = 0.0,
    val roiGlobalFmt: String = "0,0% ROI",
    val balGlobal: Long = 0L,
    val balGlobalFmt: String = "$0",
    val hits2c: Int = 0,
    val hits3c: Int = 0,
    val hits4c: Int = 0,
    val esPrincipal: Boolean = false
)

data class EfectividadHitReciente(
    val fecha: String,
    val loteria: String,
    val turnoOrig: String,
    val turnoReal: String,
    val salido: String,
    val pred: String,
    val cifras: Int,
    val premioFmt: String,
    val multiplicador: Int = 1
)

data class LoteriaBreakdown(
    val loteria: String,
    val sorteos: String,
    val inversion: String,
    val aciertos: String,
    val premios: String,
    val balance: String,
    val roi: String,
    val isGreen: Boolean = false,
    val balanceNum: Long = 0L
)

data class SemanaEfectividad(
    val label: String,
    val draws: Int,
    val spentFmt: String,
    val wonFmt: String,
    val balanceFmt: String,
    val roiFmt: String,
    val hits: Int,
    val isGreen: Boolean,
    val loterias: List<LoteriaBreakdown>
)

data class LogroDestacado(
    val titulo: String,
    val loteria: String,
    val modalidad: String,
    val detalle: String,
    val premio: String,
    val balance: String,
    val roi: String,
    val balanceNum: Long = 0L
)

data class ModalidadEfectividad(
    val id: String,
    val clave: String,
    val nombre: String,
    val badge: String,
    val multiplicador: String,
    val semanaRoi: String,
    val semanaBalance: String,
    val semanaAciertos: String,
    val semanaInversion: String,
    val semanaPremios: String,
    val semanaDraws: Int,
    val loterias: List<LoteriaBreakdown>,
    val semanas: List<SemanaEfectividad>,
    val globalDraws: Int,
    val globalInversion: String,
    val globalPremios: String,
    val globalAciertos: Int,
    val globalBalance: String,
    val globalRoi: String,
    val globalIsGreen: Boolean,
    val recentHits: List<EfectividadHitReciente>,
    val isGreen: Boolean = false
)

data class EfectividadCompleta(
    val modeloGanador: ModeloGanadorInfo?,
    val semanaLabel: String,
    val periodoResumen: String,
    val hayVerdes: Boolean,
    val heroTitulo: String,
    val heroDescripcion: String,
    val logros: List<LogroDestacado>,
    val modalidades: List<ModalidadEfectividad>,
    val desdeApiGanador: Boolean = true,
    val avisoFallback: String? = null
)

data class AciertoItem(
    val turno: String,
    val numeroSalido: String,
    val cifrasBadge: String,
    val prediccionInfo: String
)

data class AciertoDia(
    val fechaLabel: String,
    val aciertos: List<AciertoItem>
)

data class ReducidoNumero(
    val rank: Int,
    val numero: String,
    val ambo: String,
    val centena: String,
    val score: String,
    val hit4: Boolean = false,
    val hit3: Boolean = false,
    val hit2: Boolean = false,
    val turnosAcertados: String = ""
)

data class ReducidoTurnoStatus(
    val turno: String,
    val publicado: Boolean,
    val cabeza: String?,
    val hit4: Boolean = false,
    val hit3: Boolean = false,
    val hit2: Boolean = false
)

data class ReducidoHistorialTurno(
    val turno: String,
    val cabeza: String,
    val acerto: Boolean,
    val hit3: Boolean = false,
    val hit4: Boolean = false
)

data class ReducidoHistorialLoteria(
    val ciudad: String,
    val diaDestino: String,
    val fechaDestino: String,
    val aciertosCabeza: Int,
    val aciertosCentena3: Int,
    val aciertosPleno4: Int,
    val turnosJugados: Int,
    val turnos: List<ReducidoHistorialTurno>,
    val seleccionados: List<ReducidoNumero> = emptyList()
)

data class ReducidoDiaHistorial(
    val fechaGeneracion: String,
    val diaGeneracion: String,
    val diaAciertos2: Int,
    val diaAciertos3: Int,
    val diaAciertos4: Int,
    val diaTurnos: Int,
    val huboAcierto: Boolean,
    val loterias: List<ReducidoHistorialLoteria>
)

data class ReducidosData(
    val ciudad: String,
    val diaGeneracion: String,
    val fechaGeneracion: String,
    val diaDestino: String,
    val fechaDestino: String,
    val avisoDomingo: Boolean,
    val seleccionados: List<ReducidoNumero>,
    val turnosSorteo: List<ReducidoTurnoStatus>,
    val aciertosCabeza: Int,
    val turnosJugados: Int,
    val aciertosPleno4: Int,
    val aciertosCentena3: Int,
    // Historial 10 días
    val historialTotalGrupos: Int = 0,
    val historialGruposAcierto: Int = 0,
    val historialTasaPositiva: Double = 0.0,
    val historialAciertos2: Int = 0,
    val historialAciertos3: Int = 0,
    val historialAciertos4: Int = 0,
    val historialTasaAcierto: Double = 0.0,
    val historialDias: List<ReducidoDiaHistorial> = emptyList()
)

data class ModeloAlternativaOption(
    val id: Int,
    val perfil: String
)

data class ModeloOption(
    val id: String,
    val label: String,
    val alternativas: List<ModeloAlternativaOption>
)

data class ModeloCabezaDia(
    val turno: String,
    val cabeza: String
)

data class ModeloNumeroPred(
    val num: String,
    val cifras: Int
)

data class ModeloTurnoPronostico(
    val turno: String,
    val numeros: List<ModeloNumeroPred>
)

data class ModeloCruceAcierto(
    val num: String,
    val cifras: Int,
    val origen: String,
    val mismoTurno: Boolean
)

data class ModeloCruceSorteado(
    val turno: String,
    val cabeza: String,
    val aciertos: List<ModeloCruceAcierto>
)

data class ModeloBloque(
    val modelo: String,
    val modeloLabel: String,
    val alternativa: Int,
    val perfil: String,
    val fechaBase: String,
    val totalPronosticos: Int,
    val cabezasAcertadas: Int,
    val totalSorteados: Int,
    val coincidencias2c: Int,
    val coincidencias3c: Int,
    val coincidencias4c: Int,
    val turnosPronostico: List<ModeloTurnoPronostico>,
    val cruceSorteados: List<ModeloCruceSorteado>
)

data class ModelosVigentesResponse(
    val ok: Boolean,
    val error: String? = null,
    val ciudad: String = "Jujuy",
    val fechaObjetivo: String = "",
    val modeloSeleccionado: String = "",
    val alternativaSeleccionada: String = "todas",
    val modeloGanadorSemanal: ModeloGanadorInfo? = null,
    val fechasDisponibles: List<String> = emptyList(),
    val modelosDisponibles: List<ModeloOption> = emptyList(),
    val cabezasDia: List<ModeloCabezaDia> = emptyList(),
    val bloques: List<ModeloBloque> = emptyList()
)

