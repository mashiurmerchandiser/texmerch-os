package com.texmerch.os

import com.texmerch.os.domain.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainTest {
    private fun run(id: String, vararg over: Pair<String, String>): Map<String, Double> {
        val c = Calculators.byId(id)
        val input = c.inputs.associate { it.key to it.default } + over
        return c.compute(input).associate { it.label to it.value }
    }

    @Test fun yarnConversion() {
        val r = run("yarn")
        assertEquals(19.683, r.getValue("Tex"), 0.001)
        assertEquals(177.15, r.getValue("Denier"), 0.01)
        assertEquals(30.0, r.getValue("Ne"), 1e-9)
        assertEquals(50.8044, r.getValue("Nm"), 0.001)
    }

    @Test fun gsmAndWeight() {
        assertEquals(160.0, run("gsm").getValue("GSM"), 1e-9)
        val w = run("weight")
        assertEquals(292.608, w.getValue("Weight"), 0.001)
        assertEquals(3.4175, w.getValue("Yield"), 0.001)
        assertEquals(134.436, run("knitgsm").getValue("Estimated GSM"), 0.001)
    }

    @Test fun consumptionAndShrinkage() {
        val s = run("shrinkage")
        assertEquals(5.0, s.getValue("Length shrinkage"), 1e-9)
        assertEquals(3.0, s.getValue("Width shrinkage"), 1e-9)
        assertEquals(4.0, s.getValue("Spirality"), 1e-9)
        assertEquals(75.789, s.getValue("Cut length to meet spec"), 0.001)
    }

    @Test fun knitConsumptionExact() {
        // (72+22+8) x (52+4) x 2 x 160 x 12 / 1e7
        assertEquals(2.193408, run("consumption").getValue("Net before wastage"), 1e-9)
    }

    @Test fun processLossAndFob() {
        assertEquals(1247.62, run("wastage").getValue("Yarn to book"), 0.5)
        val f = run("fob")
        assertEquals(f.getValue("FOB per dozen") / 12, f.getValue("FOB per piece"), 1e-9)
        assertEquals(f.getValue("FOB per dozen") * 0.10, f.getValue("Margin per dozen"), 1e-9)
    }

    @Test fun aqlPlans() {
        assertEquals(Aql.Plan(125, 7, 8), Aql.plan(3000, "2.5"))
        assertEquals(Aql.Plan(80, 7, 8), Aql.plan(1000, "4.0"))
        assertEquals(Aql.Plan(2, 0, 1), Aql.plan(2, "2.5"))
    }

    @Test fun everyCalculatorRunsOnDefaultsAndRejectsBlank() {
        for (c in Calculators.all) {
            assertTrue(c.id, run(c.id).values.all { it.isFinite() })
            assertThrows(IllegalArgumentException::class.java) { c.compute(emptyMap()) }
        }
    }

    @Test fun summariesAndTna() {
        val records = DemoData.records(20000)
        val balance = Summaries.fabricBalance(records)
        assertEquals(1900.0, balance.toBook, 1e-9)
        assertEquals(1400.0, balance.toReceive, 1e-9)
        assertEquals(1, Summaries.deadlines(records, 20000, 0).size)
        val plan = TnaPlan.generate("S1", 20100)
        assertEquals(20100L, plan.last().due)
        assertEquals(plan.map { it.due!! }.sorted(), plan.map { it.due!! })
        assertEquals("2d overdue", Summaries.relative(8, 10))
        assertEquals(null, Summaries.parseDay("31/12/2026"))
    }

    @Test fun librariesAreComplete() {
        assertEquals(7, Knowledge.fabrics.size)
        assertTrue(Knowledge.libraries.all { lib -> lib.entries.all { it.body.isNotBlank() } })
        for (t in Trackers.all) assertTrue(t.key, t.statuses.containsAll(t.doneStatuses))
        for (r in DemoData.records(0)) assertTrue(r.status in Trackers.byKey(r.type).statuses)
    }
}
