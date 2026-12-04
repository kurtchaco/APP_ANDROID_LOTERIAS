package com.loterias.app

import android.graphics.Color
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class ModelosAdapter(
    private var bloques: List<ModeloBloque>
) : RecyclerView.Adapter<ModelosAdapter.BloqueViewHolder>() {

    fun updateBloques(newBloques: List<ModeloBloque>) {
        bloques = newBloques
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BloqueViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_modelo_bloque, parent, false)
        return BloqueViewHolder(view)
    }

    override fun onBindViewHolder(holder: BloqueViewHolder, position: Int) {
        val b = bloques[position]
        val ctx = holder.itemView.context

        val colorPrimary = ContextCompat.getColor(ctx, R.color.text_primary)
        val colorMuted = ContextCompat.getColor(ctx, R.color.text_muted)
        val colorGreen = ContextCompat.getColor(ctx, R.color.accent_green)
        val colorGreenBg = ContextCompat.getColor(ctx, R.color.accent_green_subtle)
        val colorCyan = ContextCompat.getColor(ctx, R.color.accent_cyan)
        val colorCyanBg = ContextCompat.getColor(ctx, R.color.accent_cyan_subtle)
        val colorGold = ContextCompat.getColor(ctx, R.color.accent_gold)
        val colorGoldBg = ContextCompat.getColor(ctx, R.color.accent_gold_subtle)
        val colorOrange = Color.parseColor("#FB923C")
        val colorTurno = Color.parseColor("#FACC15")

        holder.tvTitulo.text = b.modeloLabel.ifBlank { b.modelo }
        holder.tvBase.text = if (b.fechaBase.isNotBlank()) "base: ${b.fechaBase}" else ""
        holder.tvSubtitulo.text = if (b.alternativa > 0) {
            "Alt ${b.alternativa}: ${b.perfil}"
        } else {
            b.perfil
        }

        val totalHits = b.coincidencias2c + b.coincidencias3c + b.coincidencias4c
        if (b.totalSorteados == 0) {
            holder.tvResumen.text = "⏳ Pendiente de sorteo (${b.totalPronosticos} pronósticos listos)"
            holder.tvResumen.setTextColor(colorMuted)
        } else {
            holder.tvResumen.text = "🎯 Cabezas: ${b.cabezasAcertadas}/${b.totalSorteados}  |  Hits: $totalHits (2c: ${b.coincidencias2c} · 3c: ${b.coincidencias3c} · 4c: ${b.coincidencias4c})"
            holder.tvResumen.setTextColor(if (b.cabezasAcertadas > 0) colorGreen else colorMuted)
        }

        // 1. Renderizar los 5 turnos x 7 números (35 pronósticos)
        holder.layoutTurnos35.removeAllViews()
        val dp = ctx.resources.displayMetrics.density
        for (tp in b.turnosPronostico) {
            val tv = TextView(ctx).apply {
                textSize = 11.5f
                typeface = Typeface.MONOSPACE
                setPadding(0, (3 * dp).toInt(), 0, (3 * dp).toInt())
                setLineSpacing(2f, 1.05f)
            }
            val sb = SpannableStringBuilder()
            val turnoShort = tp.turno.substringAfter("-", tp.turno).take(4).padEnd(4, ' ')
            val startT = sb.length
            sb.append("$turnoShort: ")
            sb.setSpan(ForegroundColorSpan(colorTurno), startT, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(StyleSpan(Typeface.BOLD), startT, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

            tp.numeros.forEachIndexed { idx, numObj ->
                val startN = sb.length
                val label = if (numObj.cifras >= 2) "[${numObj.num}]" else numObj.num
                sb.append(label)
                when (numObj.cifras) {
                    4 -> {
                        sb.setSpan(ForegroundColorSpan(colorGold), startN, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        sb.setSpan(BackgroundColorSpan(colorGoldBg), startN, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        sb.setSpan(StyleSpan(Typeface.BOLD), startN, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    3 -> {
                        sb.setSpan(ForegroundColorSpan(colorCyan), startN, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        sb.setSpan(BackgroundColorSpan(colorCyanBg), startN, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        sb.setSpan(StyleSpan(Typeface.BOLD), startN, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    2 -> {
                        sb.setSpan(ForegroundColorSpan(colorGreen), startN, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        sb.setSpan(BackgroundColorSpan(colorGreenBg), startN, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        sb.setSpan(StyleSpan(Typeface.BOLD), startN, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    else -> {
                        sb.setSpan(ForegroundColorSpan(colorPrimary), startN, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }
                if (idx < tp.numeros.size - 1) {
                    val sSep = sb.length
                    sb.append(" ")
                    sb.setSpan(ForegroundColorSpan(colorMuted), sSep, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            tv.text = sb
            holder.layoutTurnos35.addView(tv)
        }

        // 2. Renderizar el cruce contra cada cabeza sorteada
        holder.layoutCruceSorteados.removeAllViews()
        if (b.cruceSorteados.isEmpty()) {
            val tvPend = TextView(ctx).apply {
                text = "Sin cabezas sorteadas aún para cruzar."
                textSize = 12f
                setTextColor(colorMuted)
                setPadding(0, (2 * dp).toInt(), 0, (2 * dp).toInt())
            }
            holder.layoutCruceSorteados.addView(tvPend)
        } else {
            for (cs in b.cruceSorteados) {
                val tv = TextView(ctx).apply {
                    textSize = 11.5f
                    typeface = Typeface.MONOSPACE
                    setPadding(0, (3 * dp).toInt(), 0, (3 * dp).toInt())
                    setLineSpacing(2f, 1.1f)
                }
                val sb = SpannableStringBuilder()
                val turnoLbl = cs.turno.substringAfter("-", cs.turno)
                val s0 = sb.length
                sb.append("· $turnoLbl (")
                sb.setSpan(ForegroundColorSpan(colorMuted), s0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

                val sCab = sb.length
                sb.append(cs.cabeza)
                sb.setSpan(ForegroundColorSpan(colorOrange), sCab, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(StyleSpan(Typeface.BOLD), sCab, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

                val sArr = sb.length
                sb.append(") → ")
                sb.setSpan(ForegroundColorSpan(colorMuted), sArr, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

                if (cs.aciertos.isEmpty()) {
                    val sNo = sb.length
                    sb.append("Sin acierto")
                    sb.setSpan(ForegroundColorSpan(colorMuted), sNo, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                } else {
                    cs.aciertos.forEachIndexed { idx, hit ->
                        val sH = sb.length
                        val origenTxt = if (hit.mismoTurno) "mismo turno" else "de ${hit.origen.substringAfter("-", hit.origen)}"
                        sb.append("${hit.num} [${hit.cifras}c, $origenTxt]")
                        val hitColor = when (hit.cifras) {
                            4 -> colorGold
                            3 -> colorCyan
                            else -> colorGreen
                        }
                        sb.setSpan(ForegroundColorSpan(hitColor), sH, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        sb.setSpan(StyleSpan(Typeface.BOLD), sH, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        if (idx < cs.aciertos.size - 1) {
                            val sPipe = sb.length
                            sb.append(" | ")
                            sb.setSpan(ForegroundColorSpan(colorMuted), sPipe, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                    }
                }
                tv.text = sb
                holder.layoutCruceSorteados.addView(tv)
            }
        }
    }

    override fun getItemCount(): Int = bloques.size

    class BloqueViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitulo: TextView = view.findViewById(R.id.tvBloqueTitulo)
        val tvBase: TextView = view.findViewById(R.id.tvBloqueBase)
        val tvSubtitulo: TextView = view.findViewById(R.id.tvBloqueSubtitulo)
        val tvResumen: TextView = view.findViewById(R.id.tvBloqueResumen)
        val layoutTurnos35: LinearLayout = view.findViewById(R.id.layoutTurnos35)
        val layoutCruceSorteados: LinearLayout = view.findViewById(R.id.layoutCruceSorteados)
    }
}
