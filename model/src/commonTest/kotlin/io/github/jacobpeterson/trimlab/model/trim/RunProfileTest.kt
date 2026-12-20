package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import kotlin.test.Test
import kotlin.test.assertEquals

class RunProfileTest {
    private val runs: List<RunSpec> =
        listOf(
            Baseboard(Length.inches(5)),
            ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3)),
            Crown(Length.inches(4)),
        )

    @Test
    fun everyRunTakesEveryProfile() {
        runs.forEach { run ->
            Profile.entries.forEach { profile ->
                assertEquals(profile, run.withProfile(profile).profile)
            }
        }
    }

    @Test
    fun aNewProfileKeepsTheRunsMeasurements() {
        runs.forEach { run ->
            val reshaped = run.withProfile(Profile.COLONIAL)

            assertEquals(run.kind, reshaped.kind)
            assertEquals(run.measurements, reshaped.measurements)
        }
    }
}
