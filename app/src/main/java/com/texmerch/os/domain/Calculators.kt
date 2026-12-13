package com.texmerch.os.domain

import kotlin.math.floor

data class Input(val key: String, val label: String, val default: String = "", val options: List<String> = emptyList())
data class Out(val label: String, val value: Double, val unit: String = "", val decimals: Int = 2)
data class Calculator(
    val id: String,
    val title: String,
    val formula: String,
    val inputs: List<Input>,
    val compute: (Map<String, String>) -> List<Out>
)

private fun Map<String, String>.num(key: String): Double =
    this[key]?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() } ?: throw IllegalArgumentException("Enter a number for: $key")

private fun Map<String, String>.pos(key: String): Double =
    num(key).also { require(it > 0) { "$key must be greater than zero" } }

private fun Map<String, String>.nonNeg(key: String): Double =
    num(key).also { require(it >= 0) { "$key cannot be negative" } }

private fun Map<String, String>.pct(key: String): Double =
    num(key).also { require(it >= 0 && it < 100) { "$key must be from 0 to below 100" } }

object Yarn {
    val systems = listOf("Ne", "Nm", "Tex", "Denier")

    fun toTex(value: Double, system: String): Double {
        require(value > 0) { "Count must be greater than zero" }
        return when (system) {
            "Ne" -> 590.5 / value
            "Nm" -> 1000.0 / value
            "Tex" -> value
            "Denier" -> value / 9.0
            else -> throw IllegalArgumentException("Unknown count system: $system")
        }
    }

    fun fromTex(tex: Double, system: String): Double = when (system) {
        "Ne" -> 590.5 / tex
        "Nm" -> 1000.0 / tex
        "Tex" -> tex
        "Denier" -> tex * 9.0
        else -> throw IllegalArgumentException("Unknown count system: $system")
    }
}

/** ISO 2859-1 single sampling, normal inspection, general level II. */
object Aql {
    data class Plan(val sample: Int, val accept: Int, val reject: Int)

    private val lotUpper = intArrayOf(8, 15, 25, 50, 90, 150, 280, 500, 1200, 3200, 10000, 35000, 150000)
    private val aql25 = listOf(5 to 0, 5 to 0, 5 to 0, 5 to 0, 20 to 1, 20 to 1, 32 to 2, 50 to 3, 80 to 5, 125 to 7, 200 to 10, 315 to 14, 500 to 21)
    private val aql40 = listOf(3 to 0, 3 to 0, 3 to 0, 13 to 1, 13 to 1, 20 to 2, 32 to 3, 50 to 5, 80 to 7, 125 to 10, 200 to 14, 315 to 21, 315 to 21)

    fun plan(lot: Int, aql: String): Plan {
        require(lot in 2..150000) { "Lot size must be 2 to 150000" }
        val table = if (aql == "4.0") aql40 else aql25
        val (n, ac) = table[lotUpper.indexOfFirst { lot <= it }]
        return Plan(minOf(n, lot), ac, ac + 1)
    }
}

object Calculators {
    val all: List<Calculator> = listOf(
        Calculator(
            "yarn", "Yarn count converter", "Tex = 590.5/Ne = 1000/Nm = Denier/9",
            listOf(Input("count", "Yarn count", "30"), Input("system", "Given in", "Ne", Yarn.systems))
        ) { m ->
            val tex = Yarn.toTex(m.pos("count"), m["system"] ?: "Ne")
            Yarn.systems.map { Out(it, Yarn.fromTex(tex, it)) }
        },
        Calculator(
            "gsm", "GSM from cut sample", "GSM = sample weight (g) ÷ sample area (m²)",
            listOf(Input("weight", "Total weight (g)", "1.6"), Input("area", "Area of one cut (cm²)", "100"), Input("pieces", "Number of cuts", "1"))
        ) { m -> listOf(Out("GSM", m.pos("weight") / (m.pos("area") * m.pos("pieces") / 10000.0), "g/m²", 1)) },
        Calculator(
            "knitgsm", "Knit GSM estimate (single jersey)", "GSM = WPC × CPC × stitch length (mm) × Tex ÷ 100",
            listOf(Input("wpi", "Wales per inch", "34"), Input("cpi", "Courses per inch", "48"), Input("sl", "Stitch length (mm)", "2.7"), Input("ne", "Yarn count (Ne)", "30"))
        ) { m ->
            val tex = Yarn.toTex(m.pos("ne"), "Ne")
            listOf(Out("Estimated GSM", (m.pos("wpi") / 2.54) * (m.pos("cpi") / 2.54) * m.pos("sl") * tex / 100.0, "g/m²", 1))
        },
        Calculator(
            "wovengsm", "Woven GSM estimate", "Warp + weft mass per m², including crimp",
            listOf(
                Input("epi", "Ends per inch", "133"), Input("ppi", "Picks per inch", "72"),
                Input("warp", "Warp count (Ne)", "40"), Input("weft", "Weft count (Ne)", "40"),
                Input("cw", "Warp crimp %", "6"), Input("cf", "Weft crimp %", "8")
            )
        ) { m ->
            val warp = m.pos("epi") * 39.3701 * (1 + m.pct("cw") / 100) * Yarn.toTex(m.pos("warp"), "Ne") / 1000
            val weft = m.pos("ppi") * 39.3701 * (1 + m.pct("cf") / 100) * Yarn.toTex(m.pos("weft"), "Ne") / 1000
            listOf(Out("GSM", warp + weft, "g/m²", 1), Out("Warp share", warp, "g/m²", 1), Out("Weft share", weft, "g/m²", 1))
        },
        Calculator(
            "consumption", "Knit top consumption", "(body + sleeve length + allowance) × (½ chest + allowance) × 2 × GSM × 12 ÷ 10⁷, plus wastage",
            listOf(
                Input("body", "Body length (cm)", "72"), Input("sleeve", "Sleeve length (cm)", "22"),
                Input("chest", "Half chest (cm)", "52"), Input("lallow", "Length allowance (cm)", "8"),
                Input("wallow", "Width allowance (cm)", "4"), Input("gsm", "Fabric GSM", "160"), Input("waste", "Wastage %", "8")
            )
        ) { m ->
            val net = (m.pos("body") + m.pos("sleeve") + m.nonNeg("lallow")) * (m.pos("chest") + m.nonNeg("wallow")) * 2 * m.pos("gsm") * 12 / 1e7
            val gross = net * (1 + m.pct("waste") / 100)
            listOf(Out("Per dozen", gross, "kg", 3), Out("Per piece", gross * 1000 / 12, "g", 1), Out("Net before wastage", net, "kg/dz", 3))
        },
        Calculator(
            "marker", "Woven consumption (marker)", "marker length ÷ pieces in marker × (1 + wastage)",
            listOf(Input("length", "Marker length (m)", "9.2"), Input("pieces", "Garments per marker", "8"), Input("waste", "Wastage %", "4"), Input("order", "Order quantity", "5000"))
        ) { m ->
            val per = m.pos("length") / m.pos("pieces") * (1 + m.pct("waste") / 100)
            listOf(Out("Per piece", per, "m", 3), Out("Per dozen", per * 12, "m"), Out("For order", per * m.pos("order"), "m", 0))
        },
        Calculator(
            "shrinkage", "Shrinkage and spirality", "Shrinkage = (before − after) ÷ before. Spirality = offset ÷ reference length",
            listOf(
                Input("lb", "Length before (cm)", "50"), Input("la", "Length after (cm)", "47.5"),
                Input("wb", "Width before (cm)", "50"), Input("wa", "Width after (cm)", "48.5"),
                Input("offset", "Side seam offset (cm)", "2"), Input("ref", "Reference length (cm)", "50"),
                Input("spec", "Required finished length (cm)", "72")
            )
        ) { m ->
            val l = (m.pos("lb") - m.pos("la")) / m.pos("lb") * 100
            val w = (m.pos("wb") - m.pos("wa")) / m.pos("wb") * 100
            require(l < 100) { "Length shrinkage must be below 100%" }
            listOf(
                Out("Length shrinkage", l, "%"), Out("Width shrinkage", w, "%"),
                Out("Spirality", m.nonNeg("offset") / m.pos("ref") * 100, "%"),
                Out("Cut length to meet spec", m.pos("spec") / (1 - l / 100), "cm")
            )
        },
        Calculator(
            "weight", "Fabric weight and yield", "kg = length (m) × width (m) × GSM ÷ 1000",
            listOf(Input("length", "Length (m)", "1000"), Input("width", "Width (inch)", "72"), Input("gsm", "GSM", "160"))
        ) { m ->
            val width = m.pos("width") * 0.0254
            listOf(Out("Weight", m.pos("length") * width * m.pos("gsm") / 1000, "kg"), Out("Yield", 1000 / (m.pos("gsm") * width), "m/kg", 3))
        },
        Calculator(
            "wastage", "Process loss and greige requirement", "input = net ÷ ((1 − knit) × (1 − dye) × (1 − cut))",
            listOf(Input("net", "Net fabric in garments (kg)", "1000"), Input("knit", "Knitting loss %", "1"), Input("dye", "Dyeing loss %", "8"), Input("cut", "Cutting wastage %", "12"))
        ) { m ->
            val net = m.pos("net")
            val cutIn = net / (1 - m.pct("cut") / 100)
            val grey = cutIn / (1 - m.pct("dye") / 100)
            val yarn = grey / (1 - m.pct("knit") / 100)
            listOf(Out("Finished fabric to cut", cutIn, "kg"), Out("Greige fabric", grey, "kg"), Out("Yarn to book", yarn, "kg"), Out("Total loss", (yarn - net) / yarn * 100, "%"))
        },
        Calculator(
            "fob", "Costing and FOB", "FOB/pc = (materials + CM + other) × (1 + commercial) ÷ (1 − profit) ÷ 12",
            listOf(
                Input("cons", "Fabric kg per dozen", "2.6"), Input("rate", "Fabric price per kg (USD)", "5.2"),
                Input("trims", "Trims per dozen", "2.4"), Input("print", "Print / embroidery per dozen", "1.5"),
                Input("wash", "Wash per dozen", "0"), Input("cm", "CM per dozen", "9"),
                Input("other", "Test and other per dozen", "0.6"), Input("commercial", "Commercial cost %", "3"), Input("profit", "Profit margin % of FOB", "10")
            )
        ) { m ->
            val fabric = m.pos("cons") * m.pos("rate")
            val base = fabric + m.nonNeg("trims") + m.nonNeg("print") + m.nonNeg("wash") + m.nonNeg("cm") + m.nonNeg("other")
            val cost = base * (1 + m.pct("commercial") / 100)
            val fob = cost / (1 - m.pct("profit") / 100)
            listOf(Out("FOB per piece", fob / 12, "USD", 3), Out("FOB per dozen", fob, "USD"), Out("Fabric per dozen", fabric, "USD"), Out("Margin per dozen", fob - cost, "USD"))
        },
        Calculator(
            "target", "SMV line target", "hourly target = operators × 60 × efficiency ÷ SMV",
            listOf(Input("ops", "Operators", "35"), Input("smv", "Garment SMV", "8.5"), Input("eff", "Efficiency %", "60"), Input("hours", "Working hours", "10"), Input("order", "Order quantity", "12000"))
        ) { m ->
            val hourly = m.pos("ops") * 60 * (m.pos("eff") / 100) / m.pos("smv")
            val daily = floor(hourly * m.pos("hours"))
            require(daily >= 1) { "Daily output is below one piece" }
            listOf(Out("Hourly target", floor(hourly), "pcs", 0), Out("Daily output", daily, "pcs", 0), Out("Days for order", kotlin.math.ceil(m.pos("order") / daily), "days", 0))
        },
        Calculator(
            "aql", "AQL inspection plan", "ISO 2859-1, level II, normal. Confirm the buyer's own standard.",
            listOf(Input("lot", "Lot size (pcs)", "3000"), Input("aql", "AQL", "2.5", listOf("2.5", "4.0")))
        ) { m ->
            val p = Aql.plan(m.pos("lot").toInt(), m["aql"] ?: "2.5")
            listOf(Out("Sample size", p.sample.toDouble(), "pcs", 0), Out("Accept up to", p.accept.toDouble(), "defects", 0), Out("Reject from", p.reject.toDouble(), "defects", 0))
        }
    )

    fun byId(id: String): Calculator = all.first { it.id == id }
}
