/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
 *
 * University of Oxford means the Chancellor, Masters and Scholars of the
 * University of Oxford, having an administrative office at Wellington
 * Square, Oxford OX1 2JD, UK.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

plugins {
    id("buildlogic.java-application-conventions")
}

dependencies {
    testImplementation(testFixtures(project(":core")))
    implementation(project(":calibration"))
    implementation(project(":fishing"))
    implementation(project(":regulations"))
    implementation(project(":biology"))
    implementation(project(":io"))
    implementation(project(":gui"))
    implementation(libs.jcommander)
}

val writePeterSnapperScenario = tasks.register("writePeterSnapperScenario", JavaExec::class) {
    dependsOn("classes")
    mainClass.set("uk.ac.ox.poseidon.io.ScenarioWriter")
    classpath = sourceSets["main"].runtimeClasspath
    args(
        "-c", "uk.ac.ox.poseidon.examples.petersnapper.PeterSnapperScenario",
        "-s", "inputs/peter_snapper/scenario.yaml"
    )
}

pitest {
    // Measured 2026-11-25 at approximately 12.8% (6 killed or timed out of 47
    // mutants); the floor sits two points below. Forty-one mutants have no
    // coverage: the calibration and run entry points (PeterSnapperCatchability
    // Calibration, QuickRunner, PeterSnapperScenario) have no tests. The floor
    // measures this module's coverage, not the strength of its tests. Bump
    // this floor up, never down.
    mutationThreshold.set(10)
}
