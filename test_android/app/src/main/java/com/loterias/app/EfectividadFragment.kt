package com.loterias.app

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.card.MaterialCardView
import kotlin.concurrent.thread

class EfectividadFragment : Fragment() {

    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var tvSemanaLabel: TextView
    private lateinit var tvErrorEfectividad: TextView

    // Active winning model card
    private lateinit var cardModeloGanador: MaterialCardView
    private lateinit var tvGanadorRoiBadge: TextView
    private lateinit var tvGanadorNombre: TextView
    private lateinit var tvGanadorVentana: TextView
    private lateinit var layoutGanadorKpis: LinearLayout
    private lateinit var tvGanadorHits2c: TextView
    private lateinit var tvGanadorHits3c: TextView
    private lateinit var tvGanadorHits4c: TextView
    private lateinit var btnIrAModelosGanador: TextView

    private lateinit var tvAvisoFallback: TextView

    private lateinit var cardDiagnosticBanner: MaterialCardView
    private lateinit var tvDiagnosticIcon: TextView
    private lateinit var tvDiagnosticTitle: TextView
    private lateinit var tvDiagnosticDesc: TextView

    private lateinit var lblLogrosDestacados: TextView
    private lateinit var layoutLogrosSemana: LinearLayout

    // Modality chips (index 0: 4c, 1: 3c, 2: 2c inc, 3: 2c fijo)
    private lateinit var chipMod4c: TextView
    private lateinit var chipMod3c: TextView
    private lateinit var chipMod2Inc: TextView
    private lateinit var chipMod2Fijo: TextView

    // Week / Accumulated chips
    private lateinit var hsvWeekChips: HorizontalScrollView
    private lateinit var llWeekChips: LinearLayout

    // Modality details card
    private lateinit var cardModalidadDetalle: MaterialCardView
    private lateinit var tvModalidadTitulo: TextView
    private lateinit var tvModPeriodoLabel: TextView
    private lateinit var tvModalidadRoiBadge: TextView
    private lateinit var lblModBalance: TextView
    private lateinit var tvModBalance: TextView
    private lateinit var tvModInversion: TextView
    private lateinit var tvModAciertos: TextView
    private lateinit var tvModMultiplicador: TextView
    private lateinit var tvModGlobalResumen: TextView
    private lateinit var lblDesgloseLoterias: TextView
    private lateinit var layoutLoteriasBreakdown: LinearLayout

    // Recent real hits card
    private lateinit var cardUltimosAciertos: MaterialCardView
    private lateinit var lblUltimosAciertos: TextView
    private lateinit var layoutUltimosAciertos: LinearLayout

    private var currentData: EfectividadCompleta? = null
    private var selectedModalityIndex: Int = 0 // 0: 4c, 1: 3c, 2: 2c inc, 3: 2c fijo
    private var selectedWeekIndex: Int = 0 // 0..N-1 for specific week, -1 for 30d accumulated

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_efectividad, container, false)

        swipeRefresh = view.findViewById(R.id.swipeRefreshEfectividad)
        progressBar = view.findViewById(R.id.progressBarEfectividad)
        tvSemanaLabel = view.findViewById(R.id.tvSemanaLabel)
        tvErrorEfectividad = view.findViewById(R.id.tvErrorEfectividad)

        cardModeloGanador = view.findViewById(R.id.cardModeloGanador)
        tvGanadorRoiBadge = view.findViewById(R.id.tvGanadorRoiBadge)
        tvGanadorNombre = view.findViewById(R.id.tvGanadorNombre)
        tvGanadorVentana = view.findViewById(R.id.tvGanadorVentana)
        layoutGanadorKpis = view.findViewById(R.id.layoutGanadorKpis)
        tvGanadorHits2c = view.findViewById(R.id.tvGanadorHits2c)
        tvGanadorHits3c = view.findViewById(R.id.tvGanadorHits3c)
        tvGanadorHits4c = view.findViewById(R.id.tvGanadorHits4c)
        btnIrAModelosGanador = view.findViewById(R.id.btnIrAModelosGanador)

        tvAvisoFallback = view.findViewById(R.id.tvAvisoFallback)

        cardDiagnosticBanner = view.findViewById(R.id.cardDiagnosticBanner)
        tvDiagnosticIcon = view.findViewById(R.id.tvDiagnosticIcon)
        tvDiagnosticTitle = view.findViewById(R.id.tvDiagnosticTitle)
        tvDiagnosticDesc = view.findViewById(R.id.tvDiagnosticDesc)

        lblLogrosDestacados = view.findViewById(R.id.lblLogrosDestacados)
        layoutLogrosSemana = view.findViewById(R.id.layoutLogrosSemana)

        chipMod4c = view.findViewById(R.id.chipMod4c)
        chipMod3c = view.findViewById(R.id.chipMod3c)
        chipMod2Inc = view.findViewById(R.id.chipMod2Inc)
        chipMod2Fijo = view.findViewById(R.id.chipMod2Fijo)

        hsvWeekChips = view.findViewById(R.id.hsvWeekChips)
        llWeekChips = view.findViewById(R.id.llWeekChips)

        cardModalidadDetalle = view.findViewById(R.id.cardModalidadDetalle)
        tvModalidadTitulo = view.findViewById(R.id.tvModalidadTitulo)
        tvModPeriodoLabel = view.findViewById(R.id.tvModPeriodoLabel)
        tvModalidadRoiBadge = view.findViewById(R.id.tvModalidadRoiBadge)
        lblModBalance = view.findViewById(R.id.lblModBalance)
        tvModBalance = view.findViewById(R.id.tvModBalance)
        tvModInversion = view.findViewById(R.id.tvModInversion)
        tvModAciertos = view.findViewById(R.id.tvModAciertos)
        tvModMultiplicador = view.findViewById(R.id.tvModMultiplicador)
        tvModGlobalResumen = view.findViewById(R.id.tvModGlobalResumen)
        lblDesgloseLoterias = view.findViewById(R.id.lblDesgloseLoterias)
        layoutLoteriasBreakdown = view.findViewById(R.id.layoutLoteriasBreakdown)

        cardUltimosAciertos = view.findViewById(R.id.cardUltimosAciertos)
        lblUltimosAciertos = view.findViewById(R.id.lblUltimosAciertos)
        layoutUltimosAciertos = view.findViewById(R.id.layoutUltimosAciertos)

        chipMod4c.setOnClickListener { selectModality(0) }
        chipMod3c.setOnClickListener { selectModality(1) }
        chipMod2Inc.setOnClickListener { selectModality(2) }
        chipMod2Fijo.setOnClickListener { selectModality(3) }

        btnIrAModelosGanador.setOnClickListener {
            (activity as? MainActivity)?.openModelosView()
        }

        swipeRefresh.setColorSchemeResources(R.color.accent_gold, R.color.primary_blue)
        swipeRefresh.setOnRefreshListener {
            loadEfectividad(showBar = false)
        }

        loadEfectividad(showBar = true)
        return view
    }

    fun refreshData() {
        loadEfectividad(showBar = true)
    }

    private fun loadEfectividad(showBar: Boolean) {
        if (showBar) {
            progressBar.visibility = View.VISIBLE
        }
        tvErrorEfectividad.visibility = View.GONE

        thread {
            try {
                val data = LoteriasRepository.fetchEfectividadCompleta(days = 30)
                activity?.runOnUiThread {
                    if (!isAdded) return@runOnUiThread
                    progressBar.visibility = View.GONE
                    swipeRefresh.isRefreshing = false
                    currentData = data
                    selectedWeekIndex = 0
                    renderUI(data)
                }
            } catch (e: Exception) {
                activity?.runOnUiThread {
                    if (!isAdded) return@runOnUiThread
                    progressBar.visibility = View.GONE
                    swipeRefresh.isRefreshing = false
                    tvSemanaLabel.text = "No se pudo actualizar"
                    tvErrorEfectividad.text = "Error al cargar estadísticas reales: ${e.message ?: "sin conexión"}"
                    tvErrorEfectividad.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun selectModality(index: Int) {
        selectedModalityIndex = index
        updateChipsUI()
        currentData?.let { renderSelectedModality(it) }
    }

    private fun updateChipsUI() {
        val selectedBg = R.drawable.bg_pill_selected
        val unselectedBg = R.drawable.bg_pill_unselected
        val white = ContextCompat.getColor(requireContext(), R.color.white)
        val muted = ContextCompat.getColor(requireContext(), R.color.text_secondary)

        val chips = listOf(chipMod4c, chipMod3c, chipMod2Inc, chipMod2Fijo)
        for (i in chips.indices) {
            val isSel = (i == selectedModalityIndex)
            chips[i].setBackgroundResource(if (isSel) selectedBg else unselectedBg)
            chips[i].setTextColor(if (isSel) white else muted)
        }
    }

    private fun renderUI(data: EfectividadCompleta) {
        val ctx = requireContext()
        val red = ContextCompat.getColor(ctx, R.color.accent_red)
        val green = ContextCompat.getColor(ctx, R.color.accent_green)
        val redSubtle = ContextCompat.getColor(ctx, R.color.accent_red_subtle)
        val greenSubtle = ContextCompat.getColor(ctx, R.color.accent_green_subtle)

        tvSemanaLabel.text = data.periodoResumen.ifBlank { data.semanaLabel }

        // 0. Active Winning Model Card
        val ganador = data.modeloGanador
        if (ganador != null && ganador.etiqueta.isNotBlank()) {
            cardModeloGanador.visibility = View.VISIBLE
            tvGanadorNombre.text = ganador.etiqueta
            val roiPos = ganador.roiGlobal >= 0.0
            tvGanadorRoiBadge.text = ganador.roiGlobalFmt
            tvGanadorRoiBadge.setTextColor(if (roiPos) green else red)
            tvGanadorRoiBadge.setBackgroundResource(
                if (roiPos) R.drawable.bg_badge_success else R.drawable.bg_badge_danger
            )

            val parts = mutableListOf<String>()
            if (ganador.semanaDesde.isNotBlank() && ganador.semanaHasta.isNotBlank()) {
                parts.add("Evaluación oficial: ${ganador.semanaDesde} al ${ganador.semanaHasta}")
            }
            if (ganador.balGlobal != 0L) {
                parts.add("Balance 3 mod.: ${ganador.balGlobalFmt}")
            }
            tvGanadorVentana.text = if (parts.isNotEmpty()) {
                parts.joinToString(" · ")
            } else {
                "Modelo activo unificado con Web y YouTube Shorts"
            }

            val hasOfficialHits = ganador.hits2c > 0 || ganador.hits3c > 0 || ganador.hits4c > 0 || ganador.semanaDesde.isNotBlank()
            if (hasOfficialHits) {
                layoutGanadorKpis.visibility = View.VISIBLE
                tvGanadorHits2c.text = ganador.hits2c.toString()
                tvGanadorHits3c.text = ganador.hits3c.toString()
                tvGanadorHits4c.text = ganador.hits4c.toString()
            } else {
                layoutGanadorKpis.visibility = View.GONE
            }
        } else {
            cardModeloGanador.visibility = View.GONE
        }

        // Fallback notice if backend endpoint is not deployed yet
        if (!data.avisoFallback.isNullOrBlank()) {
            tvAvisoFallback.text = "⚠️ ${data.avisoFallback}"
            tvAvisoFallback.visibility = View.VISIBLE
        } else {
            tvAvisoFallback.visibility = View.GONE
        }

        // 1. Dynamic Hero Diagnostic Banner
        cardDiagnosticBanner.visibility = View.VISIBLE
        if (data.hayVerdes) {
            cardDiagnosticBanner.setCardBackgroundColor(greenSubtle)
            cardDiagnosticBanner.strokeColor = green
            tvDiagnosticIcon.text = "🏆"
            tvDiagnosticTitle.text = data.heroTitulo
            tvDiagnosticTitle.setTextColor(green)
            tvDiagnosticDesc.text = data.heroDescripcion
        } else {
            cardDiagnosticBanner.setCardBackgroundColor(redSubtle)
            cardDiagnosticBanner.strokeColor = red
            tvDiagnosticIcon.text = "📊"
            tvDiagnosticTitle.text = data.heroTitulo
            tvDiagnosticTitle.setTextColor(red)
            tvDiagnosticDesc.text = data.heroDescripcion
        }

        // 2. Renderizar Logros Destacados reales
        layoutLogrosSemana.removeAllViews()
        val inflater = LayoutInflater.from(ctx)

        if (data.logros.isNotEmpty()) {
            lblLogrosDestacados.visibility = View.VISIBLE
            layoutLogrosSemana.visibility = View.VISIBLE

            for (logro in data.logros) {
                val cardView = inflater.inflate(R.layout.item_logro_card, layoutLogrosSemana, false)
                val tvTitulo = cardView.findViewById<TextView>(R.id.tvLogroTitulo)
                val tvRoi = cardView.findViewById<TextView>(R.id.tvLogroRoi)
                val tvDetalle = cardView.findViewById<TextView>(R.id.tvLogroDetalle)
                val tvBalance = cardView.findViewById<TextView>(R.id.tvLogroBalance)
                val tvPremio = cardView.findViewById<TextView>(R.id.tvLogroPremio)

                tvTitulo.text = logro.titulo
                tvRoi.text = logro.roi
                tvDetalle.text = logro.detalle
                tvBalance.text = logro.balance
                tvPremio.text = "Premio cobrado: ${logro.premio}"

                layoutLogrosSemana.addView(cardView)
            }
        } else {
            lblLogrosDestacados.visibility = View.GONE
            layoutLogrosSemana.visibility = View.GONE
        }

        // 3. Renderizar modalidad seleccionada + selector semanal
        updateChipsUI()
        renderSelectedModality(data)
    }

    private fun renderWeekChips(mod: ModalidadEfectividad) {
        val ctx = requireContext()
        val dp = ctx.resources.displayMetrics.density
        val white = ContextCompat.getColor(ctx, R.color.white)
        val muted = ContextCompat.getColor(ctx, R.color.text_secondary)

        llWeekChips.removeAllViews()
        if (mod.semanas.isEmpty()) {
            hsvWeekChips.visibility = View.GONE
            return
        }

        hsvWeekChips.visibility = View.VISIBLE
        if (selectedWeekIndex >= mod.semanas.size) {
            selectedWeekIndex = 0
        }

        fun addChip(label: String, idx: Int) {
            val isSel = (selectedWeekIndex == idx)
            val tv = TextView(ctx).apply {
                text = label
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (isSel) white else muted)
                setBackgroundResource(if (isSel) R.drawable.bg_pill_selected else R.drawable.bg_pill_unselected)
                setPadding((12 * dp).toInt(), (6 * dp).toInt(), (12 * dp).toInt(), (6 * dp).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (6 * dp).toInt()
                }
                setOnClickListener {
                    if (selectedWeekIndex != idx) {
                        selectedWeekIndex = idx
                        currentData?.let { renderSelectedModality(it) }
                    }
                }
            }
            llWeekChips.addView(tv)
        }

        // Chip 0..N-1: cada semana real
        mod.semanas.forEachIndexed { idx, sem ->
            val shortLbl = sem.label.replace("Semana del ", "")
            val prefix = if (idx == 0) "Actual: " else ""
            addChip("$prefix$shortLbl", idx)
        }
        // Chip -1: Acumulado 30d
        addChip("Acumulado 30d", -1)
    }

    private fun renderSelectedModality(data: EfectividadCompleta) {
        if (data.modalidades.isEmpty()) {
            cardModalidadDetalle.visibility = View.GONE
            cardUltimosAciertos.visibility = View.GONE
            return
        }
        cardModalidadDetalle.visibility = View.VISIBLE

        val mod = data.modalidades.getOrNull(selectedModalityIndex) ?: data.modalidades.first()
        renderWeekChips(mod)

        val ctx = requireContext()
        val red = ContextCompat.getColor(ctx, R.color.accent_red)
        val green = ContextCompat.getColor(ctx, R.color.accent_green)
        val white = ContextCompat.getColor(ctx, R.color.white)
        val muted = ContextCompat.getColor(ctx, R.color.text_muted)

        tvModalidadTitulo.text = mod.nombre

        val isGlobalMode = (selectedWeekIndex == -1 || mod.semanas.isEmpty())
        val sem = if (!isGlobalMode) mod.semanas.getOrNull(selectedWeekIndex) else null

        val roiText: String
        val balText: String
        val invText: String
        val hitsText: String
        val premiosText: String
        val isPositive: Boolean

        if (sem != null) {
            tvModPeriodoLabel.text = "${sem.label} · ${sem.draws} sorteos"
            lblModBalance.text = "Balance Semanal"
            roiText = sem.roiFmt
            balText = sem.balanceFmt
            invText = sem.spentFmt
            hitsText = "${sem.hits} acierto(s)"
            premiosText = if (sem.wonFmt != "$0") "${sem.wonFmt} (${mod.multiplicador.substringBefore(" ")})" else mod.multiplicador
            isPositive = sem.isGreen
        } else {
            tvModPeriodoLabel.text = "Acumulado 30 días · ${mod.globalDraws} sorteos"
            lblModBalance.text = "Balance Acumulado (30d)"
            roiText = mod.globalRoi
            balText = mod.globalBalance
            invText = mod.globalInversion
            hitsText = "${mod.globalAciertos} acierto(s)"
            premiosText = if (mod.globalPremios != "$0") "${mod.globalPremios} (${mod.multiplicador.substringBefore(" ")})" else mod.multiplicador
            isPositive = mod.globalIsGreen
        }

        tvModalidadRoiBadge.text = roiText
        val isRoiGreen = isPositive || roiText.contains("+")
        tvModalidadRoiBadge.setTextColor(if (isRoiGreen) green else red)
        tvModalidadRoiBadge.setBackgroundResource(
            if (isRoiGreen) R.drawable.bg_badge_success else R.drawable.bg_badge_danger
        )

        tvModBalance.text = balText
        tvModBalance.setTextColor(
            when {
                balText.contains("+") -> green
                balText.contains("-") -> red
                else -> white
            }
        )

        tvModInversion.text = invText
        tvModAciertos.text = hitsText
        tvModMultiplicador.text = premiosText

        tvModGlobalResumen.text =
            "Acumulado 30d: ${mod.globalBalance} (${mod.globalRoi}) · ${mod.globalAciertos} acierto(s) en ${mod.globalDraws} sorteos"

        // Desglose por Lotería (semana seleccionada) o por Semana (modo Acumulado)
        layoutLoteriasBreakdown.removeAllViews()
        if (sem != null) {
            lblDesgloseLoterias.text = "Desglose por Lotería (${sem.label})"
            if (sem.loterias.isEmpty()) {
                val tvEmpty = TextView(ctx).apply {
                    text = "Sin sorteos registrados en esta semana."
                    setTextColor(muted)
                    textSize = 12.5f
                    setPadding(0, 6, 0, 6)
                }
                layoutLoteriasBreakdown.addView(tvEmpty)
            } else {
                for (lot in sem.loterias) {
                    addBreakdownRow(
                        title = "${lot.loteria} (${lot.sorteos} sorteos)",
                        rightText = "${lot.balance} (${lot.roi})",
                        isGreen = lot.isGreen,
                        subtitle = "Inversión: ${lot.inversion} • Aciertos: ${lot.aciertos} • Premios: ${lot.premios}"
                    )
                }
            }
        } else {
            lblDesgloseLoterias.text = "Evolución por Semana (30 días)"
            if (mod.semanas.isEmpty()) {
                val tvEmpty = TextView(ctx).apply {
                    text = "Sin semanas evaluadas en el período."
                    setTextColor(muted)
                    textSize = 12.5f
                    setPadding(0, 6, 0, 6)
                }
                layoutLoteriasBreakdown.addView(tvEmpty)
            } else {
                for (w in mod.semanas) {
                    addBreakdownRow(
                        title = "${w.label} (${w.draws} sorteos)",
                        rightText = "${w.balanceFmt} (${w.roiFmt.replace(" ROI", "")})",
                        isGreen = w.isGreen,
                        subtitle = "Inversión: ${w.spentFmt} • Aciertos: ${w.hits} • Premios: ${w.wonFmt}"
                    )
                }
            }
        }

        // Últimos aciertos reales de la modalidad
        renderRecentHits(mod)
    }

    private fun addBreakdownRow(title: String, rightText: String, isGreen: Boolean, subtitle: String) {
        val ctx = requireContext()
        val green = ContextCompat.getColor(ctx, R.color.accent_green)
        val red = ContextCompat.getColor(ctx, R.color.accent_red)

        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 10, 0, 10)
        }

        val topRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val tvTitle = TextView(ctx).apply {
            text = title
            setTextColor(ContextCompat.getColor(context, R.color.white))
            textSize = 13.5f
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val tvVal = TextView(ctx).apply {
            text = rightText
            setTextColor(if (isGreen) green else red)
            textSize = 13.5f
            setTypeface(null, Typeface.BOLD)
        }

        topRow.addView(tvTitle)
        topRow.addView(tvVal)
        row.addView(topRow)

        val detailText = TextView(ctx).apply {
            text = subtitle
            setTextColor(ContextCompat.getColor(context, R.color.text_muted))
            textSize = 12f
            setPadding(0, 3, 0, 0)
        }
        row.addView(detailText)

        val divider = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1).apply {
                topMargin = 10
            }
            setBackgroundColor(ContextCompat.getColor(context, R.color.border_subtle))
        }
        row.addView(divider)

        layoutLoteriasBreakdown.addView(row)
    }

    private fun renderRecentHits(mod: ModalidadEfectividad) {
        val ctx = requireContext()
        layoutUltimosAciertos.removeAllViews()

        if (mod.recentHits.isEmpty()) {
            cardUltimosAciertos.visibility = View.GONE
            return
        }

        cardUltimosAciertos.visibility = View.VISIBLE
        lblUltimosAciertos.text = "🎯 Últimos Aciertos Reales — ${mod.nombre} (${mod.recentHits.size})"

        val green = ContextCompat.getColor(ctx, R.color.accent_green)
        val gold = ContextCompat.getColor(ctx, R.color.accent_gold)
        val cyan = ContextCompat.getColor(ctx, R.color.accent_cyan)
        val white = ContextCompat.getColor(ctx, R.color.white)
        val muted = ContextCompat.getColor(ctx, R.color.text_muted)

        val hitColor = when (mod.clave) {
            "4c" -> gold
            "3c" -> cyan
            else -> green
        }

        for (hit in mod.recentHits.take(12)) {
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 8, 0, 8)
            }

            val topRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val tvLeft = TextView(ctx).apply {
                text = "${hit.fecha} · ${hit.loteria} (${hit.turnoReal})"
                setTextColor(white)
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val multTxt = if (hit.multiplicador > 1) " (${hit.multiplicador}x)" else ""
            val tvPrize = TextView(ctx).apply {
                text = "+${hit.premioFmt}$multTxt"
                setTextColor(hitColor)
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
            }

            topRow.addView(tvLeft)
            topRow.addView(tvPrize)
            row.addView(topRow)

            val tvDetail = TextView(ctx).apply {
                text = "Salió ${hit.salido} · Pronóstico ${hit.pred} (de ${hit.turnoOrig}) · ${hit.cifras} cifras"
                setTextColor(muted)
                textSize = 11.5f
                setPadding(0, 2, 0, 0)
            }
            row.addView(tvDetail)

            val divider = View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1).apply {
                    topMargin = 8
                }
                setBackgroundColor(ContextCompat.getColor(context, R.color.border_subtle))
            }
            row.addView(divider)

            layoutUltimosAciertos.addView(row)
        }
    }
}
