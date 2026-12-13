package com.texmerch.os.domain

import java.time.LocalDate

enum class FieldKind { TEXT, NUMBER, DATE, CHOICE, LONG }
data class Field(val key: String, val label: String, val kind: FieldKind = FieldKind.TEXT, val options: List<String> = emptyList())

data class Tracker(
    val key: String,
    val title: String,
    val icon: String,
    val titleLabel: String,
    val statuses: List<String>,
    val doneStatuses: Set<String>,
    val dueLabel: String?,
    val fields: List<Field>
)

/** A tracker entry. [due] is an epoch day. */
data class Record(
    val id: Long = 0,
    val type: String,
    val title: String,
    val status: String,
    val due: Long? = null,
    val fields: Map<String, String> = emptyMap(),
    val demo: Boolean = false
)

private fun t(k: String, l: String) = Field(k, l)
private fun n(k: String, l: String) = Field(k, l, FieldKind.NUMBER)
private fun d(k: String, l: String) = Field(k, l, FieldKind.DATE)
private fun c(k: String, l: String, vararg o: String) = Field(k, l, FieldKind.CHOICE, o.toList())
private fun long(k: String, l: String) = Field(k, l, FieldKind.LONG)

object Trackers {
    private val contact = listOf(t("country", "Country"), t("contact", "Contact person"), t("email", "Email"), t("phone", "Phone"), long("notes", "Notes"))

    val all = listOf(
        Tracker("buyer", "Buyers", "people", "Buyer name", listOf("Active", "Prospect", "Inactive"), setOf("Inactive"), null, contact),
        Tracker("supplier", "Suppliers", "people", "Supplier name", listOf("Approved", "Trial", "Blocked"), setOf("Blocked"), null, listOf(t("supplies", "Supplies")) + contact),
        Tracker("style", "Styles and orders", "shirt", "Style number", listOf("Inquiry", "Confirmed", "In production", "Shipped", "Cancelled"), setOf("Shipped", "Cancelled"), "Ship date",
            listOf(t("buyer", "Buyer"), t("po", "PO number"), t("item", "Item"), n("qty", "Order quantity"), n("fob", "FOB per piece (USD)"), t("fabric", "Fabric"), long("notes", "Notes"))),
        Tracker("sample", "Samples", "pattern", "Style number", listOf("Pending", "Submitted", "Approved", "Rejected"), setOf("Approved"), "Due date",
            listOf(c("stage", "Sample type", "Proto", "Fit", "SMS", "PP", "TOP"), t("buyer", "Buyer"), d("sent", "Sent on"), long("comments", "Buyer comments"))),
        Tracker("fabric", "Fabric booking", "roll", "Style / booking number", listOf("To book", "Booked", "Partly received", "Received", "Cancelled"), setOf("Received", "Cancelled"), "In-house date",
            listOf(t("supplier", "Mill / supplier"), t("construction", "Construction"), t("color", "Colour"), n("required", "Required (kg)"), n("booked", "Booked (kg)"), n("received", "Received (kg)"), long("notes", "Notes"))),
        Tracker("trims", "Trims booking", "trims", "Trim item", listOf("To book", "Booked", "Partly received", "Received", "Cancelled"), setOf("Received", "Cancelled"), "In-house date",
            listOf(t("style", "Style"), t("supplier", "Supplier"), n("required", "Required quantity"), n("booked", "Booked quantity"), n("received", "Received quantity"), long("notes", "Notes"))),
        Tracker("tna", "T&A calendar", "calendar", "Milestone", listOf("Open", "In progress", "Done"), setOf("Done"), "Plan date",
            listOf(t("style", "Style"), t("owner", "Responsible"), d("actual", "Actual date"), long("notes", "Notes"))),
        Tracker("production", "Production follow-up", "production", "Style number", listOf("Planned", "Cutting", "Sewing", "Finishing", "Packed"), setOf("Packed"), "Finish date",
            listOf(t("line", "Line / factory"), n("plan", "Order quantity"), n("cut", "Cut"), n("sewn", "Sewn"), n("finished", "Finished"), n("packed", "Packed"), long("notes", "Notes"))),
        Tracker("quality", "Quality and inspection", "quality", "Style / lot", listOf("Scheduled", "Passed", "Failed", "Re-inspection"), setOf("Passed"), "Inspection date",
            listOf(c("kind", "Inspection", "Inline", "Mid-line", "Pre-final", "Final", "Fabric 4-point"), n("lot", "Lot quantity"), n("sample", "Sample size"), n("defects", "Defects found"), t("inspector", "Inspector"), long("notes", "Findings"))),
        Tracker("shipment", "Shipment and documents", "shipment", "Invoice / shipment", listOf("Booking", "Stuffing", "Customs", "Sailed", "Delivered"), setOf("Delivered"), "Ex-factory / ETD",
            listOf(t("style", "Style / PO"), c("mode", "Mode", "Sea", "Air", "Sea-Air", "Road"), n("cartons", "Cartons"), t("forwarder", "Forwarder"), t("bl", "B/L or AWB number"),
                c("invoice", "Commercial invoice", "Pending", "Ready"), c("packing", "Packing list", "Pending", "Ready"), c("coo", "Certificate of origin", "Pending", "Ready"), c("inspection", "Inspection certificate", "Pending", "Ready"), long("notes", "Notes"))),
        Tracker("task", "Tasks", "task", "Task", listOf("To do", "Doing", "Done"), setOf("Done"), "Due date", listOf(c("priority", "Priority", "Normal", "High", "Low"), long("notes", "Details"))),
        Tracker("note", "Notes", "note", "Title", listOf("Note"), emptySet(), null, listOf(long("body", "Note"))),
        Tracker("career", "Career log", "career", "Skill, goal or achievement", listOf("Planned", "In progress", "Achieved"), setOf("Achieved"), "Target date",
            listOf(c("kind", "Kind", "Goal", "Skill", "Training", "Certification", "Achievement"), long("notes", "Evidence / notes")))
    )

    fun byKey(key: String): Tracker = all.first { it.key == key }
}

/** Summaries shared by the home screen, widgets and reminders. */
object Summaries {
    fun isOpen(r: Record): Boolean = r.status !in Trackers.byKey(r.type).doneStatuses

    fun open(records: List<Record>, type: String): List<Record> =
        records.filter { it.type == type && isOpen(it) }.sortedBy { it.due ?: Long.MAX_VALUE }

    /** Every dated, unfinished item due within [days], overdue included. */
    fun deadlines(records: List<Record>, today: Long, days: Long): List<Record> =
        records.filter { r -> r.due != null && r.due <= today + days && isOpen(r) }.sortedBy { it.due }

    private fun Record.num(key: String) = fields[key]?.toDoubleOrNull() ?: 0.0

    data class FabricBalance(val toBook: Double, val toReceive: Double)

    fun fabricBalance(records: List<Record>): FabricBalance {
        val open = open(records, "fabric")
        return FabricBalance(
            open.sumOf { (it.num("required") - it.num("booked")).coerceAtLeast(0.0) },
            open.sumOf { (it.num("booked") - it.num("received")).coerceAtLeast(0.0) }
        )
    }

    fun relative(due: Long?, today: Long): String = when {
        due == null -> "No date"
        due < today -> "${today - due}d overdue"
        due == today -> "Today"
        due == today + 1 -> "Tomorrow"
        else -> "In ${due - today}d"
    }

    fun formatDay(day: Long): String = LocalDate.ofEpochDay(day).toString()

    fun parseDay(text: String): Long? = runCatching { LocalDate.parse(text.trim()).toEpochDay() }.getOrNull()
}

/** Standard time-and-action plan counted back from the ship date. */
object TnaPlan {
    private val milestones = listOf(
        "Order confirmation" to 90, "Lab dip approval" to 75, "Fit sample approval" to 65, "Fabric booking" to 60,
        "Trims booking" to 55, "PP sample approval" to 40, "Fabric in-house" to 35, "Trims in-house" to 30,
        "PP meeting" to 28, "Cutting start" to 26, "Sewing start" to 23, "TOP sample" to 18,
        "Finishing and packing" to 8, "Final inspection" to 4, "Ex-factory" to 0
    )

    fun generate(style: String, shipDay: Long): List<Record> = milestones.map { (name, before) ->
        Record(type = "tna", title = name, status = "Open", due = shipDay - before, fields = mapOf("style" to style))
    }
}

object DemoData {
    fun records(today: Long): List<Record> {
        fun r(type: String, title: String, status: String, due: Long?, vararg f: Pair<String, String>) =
            Record(type = type, title = title, status = status, due = due?.let { today + it }, fields = f.toMap(), demo = true)
        return listOf(
            r("buyer", "Demo Buyer Nordic", "Active", null, "country" to "Sweden", "email" to "buyer@example.com"),
            r("supplier", "Demo Knit Mills", "Approved", null, "supplies" to "Single jersey, rib", "country" to "Bangladesh"),
            r("style", "DEMO-TS-101", "In production", 24, "buyer" to "Demo Buyer Nordic", "qty" to "12000", "fob" to "2.85", "item" to "Crew neck tee"),
            r("style", "DEMO-PL-204", "Confirmed", 55, "buyer" to "Demo Buyer Nordic", "qty" to "6000", "item" to "Pique polo"),
            r("sample", "DEMO-PL-204", "Pending", 3, "stage" to "Fit", "buyer" to "Demo Buyer Nordic"),
            r("sample", "DEMO-TS-101", "Submitted", 1, "stage" to "PP"),
            r("fabric", "DEMO-BK-01", "Partly received", 6, "construction" to "Single Jersey 160 GSM", "required" to "3200", "booked" to "3200", "received" to "1800"),
            r("fabric", "DEMO-BK-02", "To book", 18, "construction" to "Pique 220 GSM", "required" to "1900", "booked" to "0"),
            r("tna", "Fabric in-house", "Open", 2, "style" to "DEMO-TS-101"),
            r("shipment", "DEMO-INV-77", "Booking", 24, "style" to "DEMO-TS-101", "mode" to "Sea", "invoice" to "Pending"),
            r("task", "Send lab dip comments", "To do", 0, "priority" to "High")
        )
    }
}
