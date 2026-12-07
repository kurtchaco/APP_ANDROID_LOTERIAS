package com.loterias.app

import org.jsoup.Jsoup
import java.util.regex.Pattern

object LoteriasRepository {
    private const val BASE_URL = "https://kurtchaco-loterias-predicciones.hf.space"
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    fun fetchSorteos(ciudad: String, fecha: String? = null): Pair<List<String>, List<SorteoTurno>> {
        val url = if (fecha != null) {
            "$BASE_URL/?ciudad=$ciudad&fecha=$fecha"
        } else {
            "$BASE_URL/?ciudad=$ciudad"
        }

        val doc = Jsoup.connect(url)
            .userAgent(USER_AGENT)
            .timeout(15000)
            .get()

        // 1. Extraer los últimos 10 días disponibles en la navegación
        val datePattern = Pattern.compile("fecha=([0-9]{4}-[0-9]{2}-[0-9]{2})")
        val dateElements = doc.select("a[href*=fecha=]")
        val datesList = mutableListOf<String>()
        for (el in dateElements) {
            val href = el.attr("href")
            val matcher = datePattern.matcher(href)
            if (matcher.find()) {
                val d = matcher.group(1)
                if (d != null && !datesList.contains(d)) {
                    datesList.add(d)
                }
            }
        }
        val top10Dates = datesList.take(10)

        // 2. Extraer los sorteos del día (tiktok-section)
        val sorteosSections = doc.select("div.tiktok-section")
        val turnosList = mutableListOf<SorteoTurno>()

        for (section in sorteosSections) {
            val turnoRaw = section.attr("data-turno")
            val fechaRaw = section.attr("data-fecha")
            val turnoName = when (turnoRaw.lowercase()) {
                "previa" -> "Previa"
                "primera" -> "Primera"
                "matutina" -> "Matutina"
                "vespertina" -> "Vespertina"
                "nocturna" -> "Nocturna"
                else -> turnoRaw.replaceFirstChar { it.uppercase() }
            }

            val suenoEl = section.select("span.text-warning").firstOrNull()
            val sueno = suenoEl?.text()?.trim()?.takeIf { it.isNotEmpty() }

            val rows = section.select("table.table-sorteo tbody tr")
            val numeros = mutableListOf<SorteoNumero>()

            for (row in rows) {
                val cols = row.select("td")
                if (cols.size >= 4) {
                    val pos1 = cols[0].text().trim().toIntOrNull() ?: 0
                    val num1 = cols[1].text().trim()
                    val pos2 = cols[2].text().trim().toIntOrNull() ?: 0
                    val num2 = cols[3].text().trim()

                    if (pos1 > 0 && num1.isNotEmpty()) {
                        numeros.add(SorteoNumero(pos1, num1))
                    }
                    if (pos2 > 0 && num2.isNotEmpty()) {
                        numeros.add(SorteoNumero(pos2, num2))
                    }
                }
            }

            numeros.sortBy { it.posicion }
            if (numeros.isNotEmpty()) {
                turnosList.add(SorteoTurno(turnoName, fechaRaw, sueno, numeros))
            }
        }

        return Pair(top10Dates, turnosList)
    }

    fun fetchPredicciones(ciudad: String): List<PrediccionTurno> {
        val url = "$BASE_URL/pronosticos/?ciudad=$ciudad"
        val doc = Jsoup.connect(url)
            .userAgent(USER_AGENT)
            .timeout(15000)
            .get()

        val cards = doc.select("div.card-pronostico").take(5) // Solo las 5 del día
        val result = mutableListOf<PrediccionTurno>()

        for (card in cards) {
            val headerSpan = card.select(".card-header span").firstOrNull()
            val turno = headerSpan?.text()?.trim() ?: "Sorteo"
            val fechaHeader = card.parent()?.select("h4")?.text()?.trim() ?: "Predicción de Hoy"

            val rows = card.select("table.table-pronostico tbody tr")
            val numeros = mutableListOf<PrediccionNumero>()

            for (row in rows) {
                val posText = row.select("td.pos-label").text().trim()
                val pos = posText.toIntOrNull() ?: (numeros.size + 1)
                val numBadge = row.select(".num-badge").text().trim()
                val dosCifras = if (numBadge.length >= 2) numBadge.takeLast(2) else numBadge

                var baseSorteo = row.select(".text-muted").text().trim()
                if (baseSorteo.startsWith("Sorteo:", ignoreCase = true)) {
                    baseSorteo = baseSorteo.substring(7).trim()
                }

                val prob = row.select("span.badge").text().trim()

                if (numBadge.isNotEmpty()) {
                    numeros.add(PrediccionNumero(pos, numBadge, dosCifras, baseSorteo, prob))
                }
            }

            if (numeros.isNotEmpty()) {
                result.add(PrediccionTurno(turno, fechaHeader, numeros))
            }
        }

        return result
    }

    fun fetchEfectividadCompleta(days: Int = 30): EfectividadCompleta {
        val apiUrl = "$BASE_URL/api/efectividad-ganador/?days=$days"
        try {
            val response = Jsoup.connect(apiUrl)
                .userAgent(USER_AGENT)
                .ignoreContentType(true)
                .ignoreHttpErrors(true)
                .timeout(20000)
                .execute()

            val body = response.body()
            if (response.statusCode() == 200 && body.trimStart().startsWith("{")) {
                val root = org.json.JSONObject(body)
                if (root.optBoolean("ok", false)) {
                    return parseEfectividadJson(root)
                }
            }
        } catch (_: Exception) {
            // Fall through to HTML fallback if backend endpoint isn't deployed yet
        }

        return fetchEfectividadHtmlFallback()
    }

    private fun parseEfectividadJson(root: org.json.JSONObject): EfectividadCompleta {
        val gObj = root.optJSONObject("modelo_ganador")
        val modeloGanador = if (gObj != null) {
            ModeloGanadorInfo(
                modelo = gObj.optString("modelo", "principal"),
                alternativa = gObj.optInt("alternativa", 0),
                perfil = gObj.optString("perfil", ""),
                etiqueta = gObj.optString("etiqueta", "Modelo Ganador"),
                fechaReferencia = gObj.optString("fecha_referencia", ""),
                semanaDesde = gObj.optString("semana_desde", ""),
                semanaHasta = gObj.optString("semana_hasta", ""),
                roiGlobal = gObj.optDouble("roi_global", 0.0),
                roiGlobalFmt = gObj.optString("roi_global_fmt", "0,0% ROI"),
                balGlobal = gObj.optLong("bal_global", 0L),
                balGlobalFmt = gObj.optString("bal_global_fmt", "$0"),
                hits2c = gObj.optInt("hits_2c", 0),
                hits3c = gObj.optInt("hits_3c", 0),
                hits4c = gObj.optInt("hits_4c", 0),
                esPrincipal = gObj.optBoolean("es_principal", false)
            )
        } else null

        val resObj = root.optJSONObject("resumen_evaluado")
        val semanaLabel = resObj?.optString("semana_label", "")?.ifBlank { "Sin sorteos evaluados" }
            ?: "Sin sorteos evaluados"
        val totalSorteos = resObj?.optInt("total_sorteos_periodo", 0) ?: 0
        val diasConDatos = resObj?.optInt("dias_con_datos", 0) ?: 0
        val desde = resObj?.optString("desde", "") ?: ""
        val hasta = resObj?.optString("hasta", "") ?: ""
        val periodoResumen = if (totalSorteos > 0) {
            val rango = if (desde.isNotBlank() && hasta.isNotBlank()) " ($desde al $hasta)" else ""
            "$totalSorteos sorteos reales en $diasConDatos día(s)$rango"
        } else {
            "Sin sorteos evaluados en el período"
        }

        val modalidadesList = mutableListOf<ModalidadEfectividad>()
        val modArr = root.optJSONArray("modalidades")
        if (modArr != null) {
            for (i in 0 until modArr.length()) {
                val mObj = modArr.getJSONObject(i)
                val gMod = mObj.optJSONObject("global")
                val semanasList = mutableListOf<SemanaEfectividad>()
                val semArr = mObj.optJSONArray("semanas")
                if (semArr != null) {
                    for (j in 0 until semArr.length()) {
                        val sObj = semArr.getJSONObject(j)
                        val lots = mutableListOf<LoteriaBreakdown>()
                        val lArr = sObj.optJSONArray("loterias")
                        if (lArr != null) {
                            for (k in 0 until lArr.length()) {
                                val lObj = lArr.getJSONObject(k)
                                lots.add(
                                    LoteriaBreakdown(
                                        loteria = lObj.optString("loteria", ""),
                                        sorteos = lObj.optInt("sorteos", 0).toString(),
                                        inversion = lObj.optString("inversion", "$0"),
                                        aciertos = lObj.optInt("aciertos", 0).toString(),
                                        premios = lObj.optString("premios", "$0"),
                                        balance = lObj.optString("balance", "$0"),
                                        roi = lObj.optString("roi", "0,0%"),
                                        isGreen = lObj.optBoolean("is_green", false),
                                        balanceNum = lObj.optLong("balance_num", 0L)
                                    )
                                )
                            }
                        }
                        semanasList.add(
                            SemanaEfectividad(
                                label = sObj.optString("label", ""),
                                draws = sObj.optInt("draws", 0),
                                spentFmt = sObj.optString("spent_fmt", "$0"),
                                wonFmt = sObj.optString("won_fmt", "$0"),
                                balanceFmt = sObj.optString("balance_fmt", "$0"),
                                roiFmt = sObj.optString("roi_fmt", "0,0% ROI"),
                                hits = sObj.optInt("hits", 0),
                                isGreen = sObj.optBoolean("is_green", false),
                                loterias = lots
                            )
                        )
                    }
                }

                val hitsList = mutableListOf<EfectividadHitReciente>()
                val hArr = mObj.optJSONArray("recent_hits")
                if (hArr != null) {
                    for (j in 0 until hArr.length()) {
                        val hObj = hArr.getJSONObject(j)
                        hitsList.add(
                            EfectividadHitReciente(
                                fecha = hObj.optString("fecha", ""),
                                loteria = hObj.optString("loteria", ""),
                                turnoOrig = hObj.optString("turno_orig", ""),
                                turnoReal = hObj.optString("turno_real", ""),
                                salido = hObj.optString("salido", ""),
                                pred = hObj.optString("pred", ""),
                                cifras = hObj.optInt("cifras", 2),
                                premioFmt = hObj.optString("premio_fmt", "$0"),
                                multiplicador = hObj.optInt("multiplicador", 1)
                            )
                        )
                    }
                }

                val primeraSemana = semanasList.firstOrNull()
                val clave = mObj.optString("clave", "")
                val nombre = mObj.optString("nombre", "")
                val badge = when (clave) {
                    "4c" -> "🏆 $nombre"
                    "3c" -> "🎯 $nombre"
                    "2c_inc" -> "📈 $nombre"
                    else -> "📊 $nombre"
                }

                val semGreen = primeraSemana?.isGreen == true ||
                    (primeraSemana?.loterias?.any { it.isGreen } == true)

                modalidadesList.add(
                    ModalidadEfectividad(
                        id = mObj.optString("id", ""),
                        clave = clave,
                        nombre = nombre,
                        badge = badge,
                        multiplicador = mObj.optString("multiplicador", ""),
                        semanaRoi = primeraSemana?.roiFmt ?: "0,0% ROI",
                        semanaBalance = primeraSemana?.balanceFmt ?: "$0",
                        semanaAciertos = (primeraSemana?.hits ?: 0).toString(),
                        semanaInversion = primeraSemana?.spentFmt ?: "$0",
                        semanaPremios = primeraSemana?.wonFmt ?: "$0",
                        semanaDraws = primeraSemana?.draws ?: 0,
                        loterias = primeraSemana?.loterias ?: emptyList(),
                        semanas = semanasList,
                        globalDraws = gMod?.optInt("draws", 0) ?: 0,
                        globalInversion = gMod?.optString("spent_fmt", "$0") ?: "$0",
                        globalPremios = gMod?.optString("won_fmt", "$0") ?: "$0",
                        globalAciertos = gMod?.optInt("hits", 0) ?: 0,
                        globalBalance = gMod?.optString("balance_fmt", "$0") ?: "$0",
                        globalRoi = gMod?.optString("roi_fmt", "0,0% ROI") ?: "0,0% ROI",
                        globalIsGreen = gMod?.optBoolean("is_green", false) ?: false,
                        recentHits = hitsList,
                        isGreen = semGreen
                    )
                )
            }
        }

        // Construir logros REALES de la semana en curso (solo loterías con balance > 0)
        val logros = mutableListOf<LogroDestacado>()
        for (mod in modalidadesList) {
            for (lot in mod.loterias) {
                if (lot.isGreen) {
                    logros.add(
                        LogroDestacado(
                            titulo = "${lot.loteria} — ${mod.nombre}",
                            loteria = lot.loteria,
                            modalidad = mod.nombre,
                            detalle = "${lot.aciertos} acierto(s) en ${lot.sorteos} sorteos",
                            premio = lot.premios,
                            balance = lot.balance,
                            roi = lot.roi,
                            balanceNum = lot.balanceNum
                        )
                    )
                }
            }
        }
        logros.sortByDescending { it.balanceNum }

        val hayVerdesSemana = logros.isNotEmpty() || modalidadesList.any { it.isGreen }
        val hayVerdesGlobal = modalidadesList.any { it.globalIsGreen } ||
            ((modeloGanador?.balGlobal ?: 0L) > 0L)
        val hayVerdes = hayVerdesSemana || hayVerdesGlobal
        val nombreModelo = modeloGanador?.etiqueta ?: "Modelo Ganador"

        val heroTitulo: String
        val heroDesc: String
        if (logros.isNotEmpty()) {
            heroTitulo = "✨ Resultados Reales en Verde — $nombreModelo"
            val resumenTop = logros.take(2).joinToString(" · ") {
                "${it.loteria} (${it.modalidad}): ${it.balance} (${it.roi})"
            }
            heroDesc = "En $semanaLabel el modelo registró saldo positivo real: $resumenTop."
        } else if (hayVerdesGlobal) {
            val greenGlobalMods = modalidadesList.filter { it.globalIsGreen }
            heroTitulo = "📈 Acumulado en Verde — $nombreModelo"
            heroDesc = if (greenGlobalMods.isNotEmpty()) {
                val det = greenGlobalMods.joinToString(" · ") {
                    "${it.nombre}: ${it.globalBalance} (${it.globalRoi}, ${it.globalAciertos} aciertos)"
                }
                "La semana en curso aún no cierra en positivo, pero el acumulado real del período se mantiene en verde: $det."
            } else {
                "Evaluación oficial semanal en verde (${modeloGanador?.balGlobalFmt}, ${modeloGanador?.roiGlobalFmt})."
            }
        } else {
            val totalHits2c = modalidadesList.firstOrNull { it.clave == "2c_fijo" }?.globalAciertos ?: 0
            heroTitulo = "📊 Desempeño Real Sin Saldo Positivo"
            heroDesc = "$nombreModelo suma $totalHits2c acierto(s) de 2 cifras en $totalSorteos sorteos reales del período, sin saldo positivo neto aún. Publicamos las cifras reales con total transparencia."
        }

        return EfectividadCompleta(
            modeloGanador = modeloGanador,
            semanaLabel = semanaLabel,
            periodoResumen = periodoResumen,
            hayVerdes = hayVerdes,
            heroTitulo = heroTitulo,
            heroDescripcion = heroDesc,
            logros = logros,
            modalidades = modalidadesList,
            desdeApiGanador = true
        )
    }

    private fun fetchEfectividadHtmlFallback(): EfectividadCompleta {
        // Intentar leer metadata del ganador desde /api/modelos-vigentes/ (ya desplegado)
        var ganadorLive: ModeloGanadorInfo? = null
        try {
            val modResp = fetchModelosVigentes(ciudad = "Jujuy")
            ganadorLive = modResp.modeloGanadorSemanal
        } catch (_: Exception) {
        }

        val url = "$BASE_URL/efectividad/"
        val doc = Jsoup.connect(url)
            .userAgent(USER_AGENT)
            .timeout(15000)
            .get()

        val semanaLabel = doc.select("div.accordion span.text-gradient").firstOrNull()?.text()?.trim()
            ?: "Semana actual"

        fun parseModalidad(paneId: String, clave: String, name: String, badge: String, mult: String): ModalidadEfectividad {
            val pane = doc.select("#$paneId").firstOrNull()
            if (pane == null) {
                return ModalidadEfectividad(
                    id = paneId, clave = clave, nombre = name, badge = badge, multiplicador = mult,
                    semanaRoi = "0,0% ROI", semanaBalance = "$0", semanaAciertos = "0",
                    semanaInversion = "$0", semanaPremios = "$0", semanaDraws = 0,
                    loterias = emptyList(), semanas = emptyList(),
                    globalDraws = 0, globalInversion = "$0", globalPremios = "$0",
                    globalAciertos = 0, globalBalance = "$0", globalRoi = "0,0% ROI",
                    globalIsGreen = false, recentHits = emptyList(), isGreen = false
                )
            }

            // Solo la PRIMERA semana del acordeón (evita mezclar 5 semanas juntas)
            val firstWeek = pane.select("div.accordion-item").firstOrNull() ?: pane
            val roi = firstWeek.select("span.badge:contains(ROI)").firstOrNull()?.text()?.trim() ?: "0,0% ROI"
            val balance = firstWeek.select("span.text-secondary:contains(Balance) strong").firstOrNull()?.text()?.trim() ?: "$0"
            val aciertos = firstWeek.select("span.text-secondary:contains(Aciertos) strong").firstOrNull()?.text()?.trim() ?: "0"
            val inversion = firstWeek.select("span.text-secondary:contains(Inversión) strong").firstOrNull()?.text()?.trim() ?: "$0"

            val loterias = mutableListOf<LoteriaBreakdown>()
            val rows = firstWeek.select("div.table-responsive table tbody tr")
            var totalDraws = 0
            for (row in rows) {
                val cols = row.select("td")
                if (cols.size >= 7) {
                    val lot = cols[0].text().trim()
                    val sort = cols[1].text().trim()
                    totalDraws += sort.toIntOrNull() ?: 0
                    val inv = cols[2].text().trim()
                    val ac = cols[3].text().trim()
                    val prem = cols[4].text().trim()
                    val bal = cols[5].text().trim()
                    val r = cols[6].text().trim()
                    val isGreen = bal.contains("+") || (r.contains("+") && !bal.contains("-"))
                    loterias.add(LoteriaBreakdown(lot, sort, inv, ac, prem, bal, r, isGreen))
                }
            }

            val isGreenModalidad = balance.contains("+") || loterias.any { it.isGreen }
            val semObj = SemanaEfectividad(
                label = semanaLabel,
                draws = totalDraws,
                spentFmt = inversion,
                wonFmt = "$0",
                balanceFmt = balance,
                roiFmt = roi,
                hits = aciertos.toIntOrNull() ?: 0,
                isGreen = balance.contains("+"),
                loterias = loterias
            )

            return ModalidadEfectividad(
                id = paneId,
                clave = clave,
                nombre = name,
                badge = badge,
                multiplicador = mult,
                semanaRoi = roi,
                semanaBalance = balance,
                semanaAciertos = aciertos,
                semanaInversion = inversion,
                semanaPremios = "$0",
                semanaDraws = totalDraws,
                loterias = loterias,
                semanas = listOf(semObj),
                globalDraws = totalDraws,
                globalInversion = inversion,
                globalPremios = "$0",
                globalAciertos = aciertos.toIntOrNull() ?: 0,
                globalBalance = balance,
                globalRoi = roi,
                globalIsGreen = balance.contains("+"),
                recentHits = emptyList(),
                isGreen = isGreenModalidad
            )
        }

        val mod4c = parseModalidad("four-content", "4c", "4 Cifras (1º Premio)", "🏆 4 Cifras (1º Premio)", "3.000x ($3.000.000 por acierto)")
        val mod3c = parseModalidad("three-content", "3c", "3 Cifras (1º Premio)", "🎯 3 Cifras (1º Premio)", "500x ($500.000 por acierto)")
        val mod2Inc = parseModalidad("two-incr-content", "2c_inc", "2 Cifras Incremental", "📈 2 Cifras Incremental", "Incremental Stop-Loss (70x)")
        val mod2Fijo = parseModalidad("all-content", "2c_fijo", "2 Cifras (Fijo)", "📊 2 Cifras Fijo", "70x ($70.000 por acierto)")

        val modalidadesList = listOf(mod4c, mod3c, mod2Inc, mod2Fijo)
        val logros = mutableListOf<LogroDestacado>()
        for (mod in modalidadesList) {
            for (lot in mod.loterias) {
                if (lot.isGreen) {
                    logros.add(
                        LogroDestacado(
                            titulo = "${lot.loteria} — ${mod.nombre}",
                            loteria = lot.loteria,
                            modalidad = mod.nombre,
                            detalle = "${lot.aciertos} acierto(s) en ${lot.sorteos} sorteos",
                            premio = lot.premios,
                            balance = lot.balance,
                            roi = lot.roi
                        )
                    )
                }
            }
        }

        val hayVerdes = logros.isNotEmpty() || modalidadesList.any { it.isGreen }
        val heroTitulo = if (hayVerdes) {
            "✨ Semana con Resultados en Verde"
        } else {
            "📊 Desempeño Semanal Sin Saldo Positivo"
        }
        val heroDesc = if (logros.isNotEmpty()) {
            val top = logros.first()
            "Mejor desempeño de la semana: ${top.loteria} (${top.modalidad}) con ${top.balance} (${top.roi})."
        } else {
            "Ninguna modalidad registró saldo positivo en $semanaLabel. Publicamos las estadísticas reales con total transparencia."
        }

        return EfectividadCompleta(
            modeloGanador = ganadorLive,
            semanaLabel = semanaLabel,
            periodoResumen = semanaLabel,
            hayVerdes = hayVerdes,
            heroTitulo = heroTitulo,
            heroDescripcion = heroDesc,
            logros = logros,
            modalidades = modalidadesList,
            desdeApiGanador = false,
            avisoFallback = "El servidor aún no tiene desplegado /api/efectividad-ganador/: el desglose inferior proviene de /efectividad/ (modelo Principal)."
        )
    }

    fun fetchAciertos(ciudad: String): List<AciertoDia> {
        val url = "$BASE_URL/pronosticos/?ciudad=$ciudad"
        val doc = Jsoup.connect(url)
            .userAgent(USER_AGENT)
            .timeout(15000)
            .get()

        val aside = doc.select("aside.sidebar-aciertos").firstOrNull() ?: return emptyList()
        val dayBlocks = aside.select(".acierto-day-block")
        val listDias = mutableListOf<AciertoDia>()

        for (dayBlock in dayBlocks) {
            val fechaRaw = dayBlock.select(".acierto-day-label").firstOrNull()?.text()?.trim() ?: continue
            val fecha = fechaRaw.replace("📅", "").trim()
            val aciertos = mutableListOf<AciertoItem>()

            val containers = dayBlock.select("> div")
            for (container in containers) {
                if (container.hasClass("acierto-day-label")) continue

                val turnoEl = container.select("div").firstOrNull { !it.hasClass("acierto-card") }
                val turno = turnoEl?.text()?.trim()?.ifEmpty { "Sorteo" } ?: "Sorteo"

                val cards = container.select(".acierto-card")
                for (card in cards) {
                    val salido = card.select(".acierto-salido").text().trim()
                    val cifras = card.select(".acierto-badge-cifras").text().trim()
                    val pred = card.select(".acierto-pred").text().trim()

                    if (salido.isNotEmpty()) {
                        aciertos.add(
                            AciertoItem(
                                turno = turno,
                                numeroSalido = salido,
                                cifrasBadge = cifras,
                                prediccionInfo = pred
                            )
                        )
                    }
                }
            }

            if (aciertos.isNotEmpty()) {
                listDias.add(AciertoDia(fecha, aciertos))
            }
        }

        return listDias
    }

    fun fetchReducidos(ciudad: String): ReducidosData {
        val url = "$BASE_URL/7-reducidos/?ciudad=$ciudad&format=json"

        try {
            val response = Jsoup.connect(url)
                .userAgent(USER_AGENT)
                .ignoreContentType(true)
                .timeout(15000)
                .execute()

            val body = response.body()
            if (body.trimStart().startsWith("{")) {
                val root = org.json.JSONObject(body)
                val loteriasArr = root.optJSONArray("loterias")
                var targetDataObj: org.json.JSONObject? = null

                if (loteriasArr != null) {
                    for (i in 0 until loteriasArr.length()) {
                        val item = loteriasArr.getJSONObject(i)
                        val cName = item.optString("ciudad")
                        if (cName.equals(ciudad, ignoreCase = true) || (ciudad == "Buenos Aires" && cName.contains("Buenos", ignoreCase = true))) {
                            targetDataObj = item.optJSONObject("data")
                            break
                        }
                    }
                    if (targetDataObj == null && loteriasArr.length() > 0) {
                        targetDataObj = loteriasArr.getJSONObject(0).optJSONObject("data")
                    }
                }

                if (targetDataObj != null) {
                    val diaGen = targetDataObj.optString("dia_generacion", "Hoy")
                    val fechaGen = targetDataObj.optString("fecha_generacion", "")
                    val diaDest = targetDataObj.optString("dia_destino", "Mañana")
                    val fechaDest = targetDataObj.optString("fecha_destino", "")
                    val acCabeza = targetDataObj.optInt("aciertos_cabeza", 0)
                    val acCentena3 = targetDataObj.optInt("aciertos_centena_3", 0)
                    val acPleno4 = targetDataObj.optInt("aciertos_pleno_4", 0)
                    val tJugados = targetDataObj.optInt("turnos_jugados", 0)

                    val avisoDom = (ciudad in listOf("Ciudad", "Buenos Aires")) && (diaGen.contains("Sábado", ignoreCase = true) || diaGen.contains("Sabado", ignoreCase = true))

                    val seleccionados = mutableListOf<ReducidoNumero>()
                    val selArr = targetDataObj.optJSONArray("seleccionados")
                    if (selArr != null) {
                        for (i in 0 until selArr.length()) {
                            val s = selArr.getJSONObject(i)
                            seleccionados.add(
                                ReducidoNumero(
                                    rank = s.optInt("rank", i + 1),
                                    numero = s.optString("num_str", "0000"),
                                    ambo = s.optString("two_digits", ""),
                                    centena = s.optString("three_digits", ""),
                                    score = s.optString("score", ""),
                                    hit4 = s.optBoolean("hit_4", false),
                                    hit3 = s.optBoolean("hit_3", false),
                                    hit2 = s.optBoolean("hit_2", false),
                                    turnosAcertados = s.optString("turnos_acertados_str", "")
                                )
                            )
                        }
                    }

                    val turnosStatus = mutableListOf<ReducidoTurnoStatus>()
                    val turnosArr = targetDataObj.optJSONArray("turnos_todos")
                    if (turnosArr != null) {
                        for (i in 0 until turnosArr.length()) {
                            val t = turnosArr.getJSONObject(i)
                            turnosStatus.add(
                                ReducidoTurnoStatus(
                                    turno = t.optString("turno", ""),
                                    publicado = t.optBoolean("publicado", false),
                                    cabeza = if (t.isNull("cabeza")) null else t.optString("cabeza"),
                                    hit4 = t.optBoolean("hit_4", false),
                                    hit3 = t.optBoolean("hit_3", false),
                                    hit2 = t.optBoolean("hit_2", false)
                                )
                            )
                        }
                    }

                    // Historial 10 días
                    val histObj = root.optJSONObject("historial_10_dias")
                    val histDias = mutableListOf<ReducidoDiaHistorial>()
                    var totGrupos = 0
                    var grupAcierto = 0
                    var tasaPos = 0.0
                    var ac2 = 0
                    var ac3 = 0
                    var ac4 = 0
                    var tasaAc = 0.0

                    if (histObj != null) {
                        totGrupos = histObj.optInt("total_grupos_evaluados", 0)
                        grupAcierto = histObj.optInt("grupos_con_acierto", 0)
                        tasaPos = histObj.optDouble("tasa_grupos_positivos", 0.0)
                        ac2 = histObj.optInt("total_aciertos_2", 0)
                        ac3 = histObj.optInt("total_aciertos_3", 0)
                        ac4 = histObj.optInt("total_aciertos_4", 0)
                        tasaAc = histObj.optDouble("tasa_acierto", 0.0)

                        val diasArr = histObj.optJSONArray("dias")
                        if (diasArr != null) {
                            for (i in 0 until diasArr.length()) {
                                val d = diasArr.getJSONObject(i)
                                val lotArr = d.optJSONArray("loterias")
                                val lotList = mutableListOf<ReducidoHistorialLoteria>()
                                if (lotArr != null) {
                                    for (j in 0 until lotArr.length()) {
                                        val l = lotArr.getJSONObject(j)
                                        val tArr = l.optJSONArray("turnos_todos")
                                        val turnosL = mutableListOf<ReducidoHistorialTurno>()
                                        if (tArr != null) {
                                            for (k in 0 until tArr.length()) {
                                                val tt = tArr.getJSONObject(k)
                                                turnosL.add(
                                                    ReducidoHistorialTurno(
                                                        turno = tt.optString("turno", ""),
                                                        cabeza = tt.optString("cabeza", ""),
                                                        acerto = tt.optBoolean("acerto", false),
                                                        hit3 = tt.optBoolean("hit_3", false),
                                                        hit4 = tt.optBoolean("hit_4", false)
                                                    )
                                                )
                                            }
                                        }
                                        val selL = mutableListOf<ReducidoNumero>()
                                        val sArr = l.optJSONArray("seleccionados")
                                        if (sArr != null) {
                                            for (k in 0 until sArr.length()) {
                                                val ss = sArr.getJSONObject(k)
                                                selL.add(
                                                    ReducidoNumero(
                                                        rank = ss.optInt("rank", k + 1),
                                                        numero = ss.optString("num_str", "0000"),
                                                        ambo = ss.optString("two_digits", ""),
                                                        centena = ss.optString("three_digits", ""),
                                                        score = ss.optString("score", ""),
                                                        hit4 = ss.optBoolean("hit_4", false),
                                                        hit3 = ss.optBoolean("hit_3", false),
                                                        hit2 = ss.optBoolean("hit_2", false),
                                                        turnosAcertados = ss.optString("turnos_acertados_str", "")
                                                    )
                                                )
                                            }
                                        }
                                        lotList.add(
                                            ReducidoHistorialLoteria(
                                                ciudad = l.optString("ciudad", ""),
                                                diaDestino = l.optString("dia_destino", ""),
                                                fechaDestino = l.optString("fecha_destino", ""),
                                                aciertosCabeza = l.optInt("aciertos_cabeza", 0),
                                                aciertosCentena3 = l.optInt("aciertos_centena_3", 0),
                                                aciertosPleno4 = l.optInt("aciertos_pleno_4", 0),
                                                turnosJugados = l.optInt("turnos_jugados", 0),
                                                turnos = turnosL,
                                                seleccionados = selL
                                            )
                                        )
                                    }
                                }

                                histDias.add(
                                    ReducidoDiaHistorial(
                                        fechaGeneracion = d.optString("fecha_generacion", ""),
                                        diaGeneracion = d.optString("dia_generacion", ""),
                                        diaAciertos2 = d.optInt("dia_aciertos_2", 0),
                                        diaAciertos3 = d.optInt("dia_aciertos_3", 0),
                                        diaAciertos4 = d.optInt("dia_aciertos_4", 0),
                                        diaTurnos = d.optInt("dia_turnos", 0),
                                        huboAcierto = d.optBoolean("hubo_acierto", false),
                                        loterias = lotList
                                    )
                                )
                            }
                        }
                    }

                    return ReducidosData(
                        ciudad = ciudad,
                        diaGeneracion = diaGen,
                        fechaGeneracion = fechaGen,
                        diaDestino = diaDest,
                        fechaDestino = fechaDest,
                        avisoDomingo = avisoDom,
                        seleccionados = seleccionados,
                        turnosSorteo = turnosStatus,
                        aciertosCabeza = acCabeza,
                        turnosJugados = tJugados,
                        aciertosPleno4 = acPleno4,
                        aciertosCentena3 = acCentena3,
                        historialTotalGrupos = totGrupos,
                        historialGruposAcierto = grupAcierto,
                        historialTasaPositiva = tasaPos,
                        historialAciertos2 = ac2,
                        historialAciertos3 = ac3,
                        historialAciertos4 = ac4,
                        historialTasaAcierto = tasaAc,
                        historialDias = histDias
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return ReducidosData(
            ciudad = ciudad,
            diaGeneracion = "Hoy",
            fechaGeneracion = "",
            diaDestino = "Mañana",
            fechaDestino = "",
            avisoDomingo = false,
            seleccionados = emptyList(),
            turnosSorteo = emptyList(),
            aciertosCabeza = 0,
            turnosJugados = 0,
            aciertosPleno4 = 0,
            aciertosCentena3 = 0
        )
    }

    fun fetchModelosVigentes(
        ciudad: String,
        modelo: String? = null,
        alternativa: String? = null,
        fecha: String? = null
    ): ModelosVigentesResponse {
        val sb = StringBuilder("$BASE_URL/api/modelos-vigentes/?ciudad=")
        sb.append(java.net.URLEncoder.encode(ciudad, "UTF-8"))
        if (!modelo.isNullOrBlank()) {
            sb.append("&modelo=").append(java.net.URLEncoder.encode(modelo, "UTF-8"))
        }
        if (!alternativa.isNullOrBlank()) {
            sb.append("&alternativa=").append(java.net.URLEncoder.encode(alternativa, "UTF-8"))
        }
        if (!fecha.isNullOrBlank()) {
            sb.append("&fecha=").append(java.net.URLEncoder.encode(fecha, "UTF-8"))
        }

        val response = Jsoup.connect(sb.toString())
            .userAgent(USER_AGENT)
            .ignoreContentType(true)
            .ignoreHttpErrors(true)
            .timeout(20000)
            .execute()

        val body = response.body()
        if (!body.trimStart().startsWith("{")) {
            return ModelosVigentesResponse(
                ok = false,
                error = "Respuesta no JSON del servidor (HTTP ${response.statusCode()})"
            )
        }

        val root = org.json.JSONObject(body)
        val ok = root.optBoolean("ok", false)
        if (!ok) {
            return ModelosVigentesResponse(
                ok = false,
                error = root.optString("error", "Error desconocido en API de modelos")
            )
        }

        val fechasDisp = mutableListOf<String>()
        val fArr = root.optJSONArray("fechas_disponibles")
        if (fArr != null) {
            for (i in 0 until fArr.length()) {
                val f = fArr.optString(i)
                if (f.isNotEmpty()) fechasDisp.add(f)
            }
        }

        val modelosDisp = mutableListOf<ModeloOption>()
        val mArr = root.optJSONArray("modelos_disponibles")
        if (mArr != null) {
            for (i in 0 until mArr.length()) {
                val mObj = mArr.getJSONObject(i)
                val alts = mutableListOf<ModeloAlternativaOption>()
                val aArr = mObj.optJSONArray("alternativas")
                if (aArr != null) {
                    for (j in 0 until aArr.length()) {
                        val aObj = aArr.getJSONObject(j)
                        alts.add(
                            ModeloAlternativaOption(
                                id = aObj.optInt("id", 0),
                                perfil = aObj.optString("perfil", "")
                            )
                        )
                    }
                }
                modelosDisp.add(
                    ModeloOption(
                        id = mObj.optString("id", ""),
                        label = mObj.optString("label", ""),
                        alternativas = alts
                    )
                )
            }
        }

        val cabezasDia = mutableListOf<ModeloCabezaDia>()
        val cArr = root.optJSONArray("cabezas_dia")
        if (cArr != null) {
            for (i in 0 until cArr.length()) {
                val cObj = cArr.getJSONObject(i)
                cabezasDia.add(
                    ModeloCabezaDia(
                        turno = cObj.optString("turno", ""),
                        cabeza = cObj.optString("cabeza", "")
                    )
                )
            }
        }

        val bloques = mutableListOf<ModeloBloque>()
        val bArr = root.optJSONArray("bloques")
        if (bArr != null) {
            for (i in 0 until bArr.length()) {
                val bObj = bArr.getJSONObject(i)

                val turnosPron = mutableListOf<ModeloTurnoPronostico>()
                val tpArr = bObj.optJSONArray("turnos_pronostico")
                if (tpArr != null) {
                    for (j in 0 until tpArr.length()) {
                        val tpObj = tpArr.getJSONObject(j)
                        val nums = mutableListOf<ModeloNumeroPred>()
                        val nArr = tpObj.optJSONArray("numeros")
                        if (nArr != null) {
                            for (k in 0 until nArr.length()) {
                                val nObj = nArr.getJSONObject(k)
                                nums.add(
                                    ModeloNumeroPred(
                                        num = nObj.optString("num", "0000"),
                                        cifras = nObj.optInt("cifras", 0)
                                    )
                                )
                            }
                        }
                        turnosPron.add(
                            ModeloTurnoPronostico(
                                turno = tpObj.optString("turno", ""),
                                numeros = nums
                            )
                        )
                    }
                }

                val cruceList = mutableListOf<ModeloCruceSorteado>()
                val csArr = bObj.optJSONArray("cruce_sorteados")
                if (csArr != null) {
                    for (j in 0 until csArr.length()) {
                        val csObj = csArr.getJSONObject(j)
                        val hits = mutableListOf<ModeloCruceAcierto>()
                        val hArr = csObj.optJSONArray("aciertos")
                        if (hArr != null) {
                            for (k in 0 until hArr.length()) {
                                val hObj = hArr.getJSONObject(k)
                                hits.add(
                                    ModeloCruceAcierto(
                                        num = hObj.optString("num", "0000"),
                                        cifras = hObj.optInt("cifras", 0),
                                        origen = hObj.optString("origen", ""),
                                        mismoTurno = hObj.optBoolean("mismo_turno", false)
                                    )
                                )
                            }
                        }
                        cruceList.add(
                            ModeloCruceSorteado(
                                turno = csObj.optString("turno", ""),
                                cabeza = csObj.optString("cabeza", ""),
                                aciertos = hits
                            )
                        )
                    }
                }

                bloques.add(
                    ModeloBloque(
                        modelo = bObj.optString("modelo", ""),
                        modeloLabel = bObj.optString("modelo_label", ""),
                        alternativa = bObj.optInt("alternativa", 0),
                        perfil = bObj.optString("perfil", ""),
                        fechaBase = bObj.optString("fecha_base", ""),
                        totalPronosticos = bObj.optInt("total_pronosticos", 0),
                        cabezasAcertadas = bObj.optInt("cabezas_acertadas", 0),
                        totalSorteados = bObj.optInt("total_sorteados", 0),
                        coincidencias2c = bObj.optInt("coincidencias_2c", 0),
                        coincidencias3c = bObj.optInt("coincidencias_3c", 0),
                        coincidencias4c = bObj.optInt("coincidencias_4c", 0),
                        turnosPronostico = turnosPron,
                        cruceSorteados = cruceList
                    )
                )
            }
        }

        val ganadorObj = root.optJSONObject("modelo_ganador_semanal")
        val ganadorSemanal = if (ganadorObj != null) {
            val roiG = ganadorObj.optDouble("roi_global", 0.0)
            val sign = if (roiG > 0) "+" else ""
            ModeloGanadorInfo(
                modelo = ganadorObj.optString("modelo", ""),
                alternativa = ganadorObj.optInt("alternativa", 0),
                perfil = ganadorObj.optString("perfil", ""),
                etiqueta = ganadorObj.optString("etiqueta", ""),
                roiGlobal = roiG,
                roiGlobalFmt = "${sign}${String.format(java.util.Locale("es", "AR"), "%.2f", roiG)}% ROI"
            )
        } else null

        return ModelosVigentesResponse(
            ok = true,
            ciudad = root.optString("ciudad", ciudad),
            fechaObjetivo = root.optString("fecha_objetivo", ""),
            modeloSeleccionado = root.optString("modelo_seleccionado", ""),
            alternativaSeleccionada = root.optString("alternativa_seleccionada", "todas"),
            modeloGanadorSemanal = ganadorSemanal,
            fechasDisponibles = fechasDisp,
            modelosDisponibles = modelosDisp,
            cabezasDia = cabezasDia,
            bloques = bloques
        )
    }
}

