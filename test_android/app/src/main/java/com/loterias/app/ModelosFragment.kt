package com.loterias.app

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import kotlin.concurrent.thread

class ModelosFragment : Fragment() {

    private var currentCiudad = "Jujuy"
    private var currentModeloId: String? = null
    private var currentAltParam: String = "todas"
    private var currentFecha: String? = null

    private var modelosOptions: List<ModeloOption> = emptyList()
    private var altValues: List<String> = listOf("todas")
    private var fechasList: List<String> = emptyList()
    private var suppressSpinnerEvents = false

    private lateinit var btnJujuy: TextView
    private lateinit var btnCiudad: TextView
    private lateinit var btnProvincia: TextView
    private lateinit var spModelo: Spinner
    private lateinit var spAlternativa: Spinner
    private lateinit var spFecha: Spinner
    private lateinit var tvGanadorBanner: TextView
    private lateinit var tvCabezasDia: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var rvBloques: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var adapter: ModelosAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_modelos, container, false)

        btnJujuy = view.findViewById(R.id.btnModLoteriaJujuy)
        btnCiudad = view.findViewById(R.id.btnModLoteriaCiudad)
        btnProvincia = view.findViewById(R.id.btnModLoteriaProvincia)
        spModelo = view.findViewById(R.id.spModelo)
        spAlternativa = view.findViewById(R.id.spAlternativa)
        spFecha = view.findViewById(R.id.spFecha)
        tvGanadorBanner = view.findViewById(R.id.tvGanadorModelosBanner)
        tvCabezasDia = view.findViewById(R.id.tvCabezasDia)
        progressBar = view.findViewById(R.id.progressBarModelos)
        swipeRefresh = view.findViewById(R.id.swipeRefreshModelos)
        rvBloques = view.findViewById(R.id.rvModelosBloques)
        tvEmpty = view.findViewById(R.id.tvEmptyModelos)

        adapter = ModelosAdapter(emptyList())
        rvBloques.layoutManager = LinearLayoutManager(requireContext())
        rvBloques.adapter = adapter

        btnJujuy.setOnClickListener { switchLoteria("Jujuy") }
        btnCiudad.setOnClickListener { switchLoteria("Ciudad") }
        btnProvincia.setOnClickListener { switchLoteria("Buenos Aires") }

        setupSpinnerListeners()

        swipeRefresh.setColorSchemeResources(R.color.primary_blue, R.color.accent_gold)
        swipeRefresh.setOnRefreshListener {
            loadData(showLoading = false)
        }

        loadData(showLoading = true)
        return view
    }

    private fun setupSpinnerListeners() {
        spModelo.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (suppressSpinnerEvents || position !in modelosOptions.indices) return
                val selected = modelosOptions[position]
                if (selected.id != currentModeloId) {
                    currentModeloId = selected.id
                    currentAltParam = "todas"
                    updateAlternativasSpinner(selected)
                    loadData(showLoading = true)
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spAlternativa.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (suppressSpinnerEvents || position !in altValues.indices) return
                val selectedAlt = altValues[position]
                if (selectedAlt != currentAltParam) {
                    currentAltParam = selectedAlt
                    loadData(showLoading = true)
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spFecha.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (suppressSpinnerEvents || position !in fechasList.indices) return
                val selectedFecha = fechasList[position]
                if (selectedFecha != currentFecha) {
                    currentFecha = selectedFecha
                    loadData(showLoading = true)
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun switchLoteria(ciudad: String) {
        if (currentCiudad == ciudad) return
        currentCiudad = ciudad
        updateLoteriaButtonsUI()
        loadData(showLoading = true)
    }

    private fun updateLoteriaButtonsUI() {
        val selectedBg = R.drawable.bg_pill_selected
        val unselectedBg = R.drawable.bg_pill_unselected
        val white = ContextCompat.getColor(requireContext(), R.color.white)
        val muted = ContextCompat.getColor(requireContext(), R.color.text_secondary)

        btnJujuy.setBackgroundResource(if (currentCiudad == "Jujuy") selectedBg else unselectedBg)
        btnJujuy.setTextColor(if (currentCiudad == "Jujuy") white else muted)

        btnCiudad.setBackgroundResource(if (currentCiudad == "Ciudad") selectedBg else unselectedBg)
        btnCiudad.setTextColor(if (currentCiudad == "Ciudad") white else muted)

        btnProvincia.setBackgroundResource(if (currentCiudad == "Buenos Aires") selectedBg else unselectedBg)
        btnProvincia.setTextColor(if (currentCiudad == "Buenos Aires") white else muted)
    }

    private fun makeSpinnerAdapter(items: List<String>): ArrayAdapter<String> {
        val arrAdapter = ArrayAdapter(requireContext(), R.layout.spinner_item_dark, items)
        arrAdapter.setDropDownViewResource(R.layout.spinner_dropdown_dark)
        return arrAdapter
    }

    private fun updateAlternativasSpinner(modelo: ModeloOption?) {
        suppressSpinnerEvents = true
        if (modelo == null || modelo.alternativas.isEmpty()) {
            altValues = listOf("todas")
            spAlternativa.adapter = makeSpinnerAdapter(listOf("Única / Resumen"))
            spAlternativa.isEnabled = false
            spAlternativa.setSelection(0, false)
        } else {
            val labels = mutableListOf("Todas")
            val values = mutableListOf("todas")
            for (alt in modelo.alternativas) {
                labels.add("${alt.id} - ${alt.perfil}")
                values.add(alt.id.toString())
            }
            altValues = values
            spAlternativa.adapter = makeSpinnerAdapter(labels)
            spAlternativa.isEnabled = true
            val idx = values.indexOf(currentAltParam).coerceAtLeast(0)
            spAlternativa.setSelection(idx, false)
        }
        suppressSpinnerEvents = false
    }

    private fun renderCabezas(cabezas: List<ModeloCabezaDia>) {
        val ctx = context ?: return
        val colorMuted = ContextCompat.getColor(ctx, R.color.text_muted)
        val colorTurno = Color.parseColor("#FACC15")
        val colorOrange = Color.parseColor("#FB923C")

        if (cabezas.isEmpty()) {
            tvCabezasDia.text = "Cabezas sorteadas: (Sin sorteos cargados aún)"
            tvCabezasDia.setTextColor(colorMuted)
            return
        }

        val sb = SpannableStringBuilder()
        val s0 = sb.length
        sb.append("Cabezas: ")
        sb.setSpan(ForegroundColorSpan(colorMuted), s0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        cabezas.forEachIndexed { idx, c ->
            val tShort = c.turno.substringAfter("-", c.turno).take(3)
            val sT = sb.length
            sb.append("$tShort ")
            sb.setSpan(ForegroundColorSpan(colorTurno), sT, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

            val sC = sb.length
            sb.append(c.cabeza)
            sb.setSpan(ForegroundColorSpan(colorOrange), sC, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(StyleSpan(Typeface.BOLD), sC, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

            if (idx < cabezas.size - 1) {
                val sSep = sb.length
                sb.append(" | ")
                sb.setSpan(ForegroundColorSpan(colorMuted), sSep, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        tvCabezasDia.text = sb
    }

    fun refreshData() {
        loadData(showLoading = true)
    }

    private fun loadData(showLoading: Boolean) {
        if (showLoading) {
            progressBar.visibility = View.VISIBLE
        }
        tvEmpty.visibility = View.GONE

        val ciudadReq = currentCiudad
        val modeloReq = currentModeloId
        val altReq = currentAltParam
        val fechaReq = currentFecha

        thread {
            try {
                val resp = LoteriasRepository.fetchModelosVigentes(
                    ciudad = ciudadReq,
                    modelo = modeloReq,
                    alternativa = altReq,
                    fecha = fechaReq
                )
                activity?.runOnUiThread {
                    if (!isAdded) return@runOnUiThread
                    progressBar.visibility = View.GONE
                    swipeRefresh.isRefreshing = false

                    if (!resp.ok) {
                        tvEmpty.text = "Error: ${resp.error ?: "No se pudieron cargar los modelos"}"
                        tvEmpty.visibility = View.VISIBLE
                        return@runOnUiThread
                    }

                    // Actualizar catálogos de spinners sin disparar recargas recursivas
                    suppressSpinnerEvents = true
                    if (resp.modelosDisponibles.isNotEmpty() &&
                        resp.modelosDisponibles.map { it.id } != modelosOptions.map { it.id }
                    ) {
                        modelosOptions = resp.modelosDisponibles
                        spModelo.adapter = makeSpinnerAdapter(modelosOptions.map { it.label })
                    }
                    currentModeloId = resp.modeloSeleccionado
                    val modIdx = modelosOptions.indexOfFirst { it.id == currentModeloId }
                    if (modIdx >= 0 && spModelo.selectedItemPosition != modIdx) {
                        spModelo.setSelection(modIdx, false)
                    }

                    val selectedModObj = modelosOptions.getOrNull(modIdx)
                    currentAltParam = resp.alternativaSeleccionada
                    updateAlternativasSpinner(selectedModObj)

                    suppressSpinnerEvents = true
                    if (resp.fechasDisponibles.isNotEmpty() && resp.fechasDisponibles != fechasList) {
                        fechasList = resp.fechasDisponibles
                        spFecha.adapter = makeSpinnerAdapter(fechasList)
                    }
                    currentFecha = resp.fechaObjetivo
                    val fIdx = fechasList.indexOf(currentFecha)
                    if (fIdx >= 0 && spFecha.selectedItemPosition != fIdx) {
                        spFecha.setSelection(fIdx, false)
                    }
                    suppressSpinnerEvents = false

                    val ganador = resp.modeloGanadorSemanal
                    if (ganador != null && ganador.etiqueta.isNotBlank()) {
                        tvGanadorBanner.text = "🏆 Ganador semanal vigente: ${ganador.etiqueta} (${ganador.roiGlobalFmt})"
                        tvGanadorBanner.visibility = View.VISIBLE
                    } else {
                        tvGanadorBanner.visibility = View.GONE
                    }

                    renderCabezas(resp.cabezasDia)
                    adapter.updateBloques(resp.bloques)

                    if (resp.bloques.isEmpty()) {
                        tvEmpty.text = "Sin pronósticos cargados para ${resp.ciudad} el ${resp.fechaObjetivo}."
                        tvEmpty.visibility = View.VISIBLE
                    } else {
                        tvEmpty.visibility = View.GONE
                    }
                }
            } catch (e: Exception) {
                activity?.runOnUiThread {
                    if (!isAdded) return@runOnUiThread
                    progressBar.visibility = View.GONE
                    swipeRefresh.isRefreshing = false
                    if (adapter.itemCount == 0) {
                        tvEmpty.text = "Error de conexión: ${e.message}"
                        tvEmpty.visibility = View.VISIBLE
                    }
                }
            }
        }
    }
}
