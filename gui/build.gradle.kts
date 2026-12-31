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
    implementation(project(":core"))
    implementation(project(":io"))
    implementation(project(":biology"))
    implementation(project(":fishing"))
    testImplementation(testFixtures(project(":core")))
    testImplementation(testFixtures(project(":geography")))

    implementation(libs.flatlaf)
    implementation("com.formdev:flatlaf:${libs.versions.flatlaf.get()}:linux-x86_64@so")
    implementation("com.formdev:flatlaf:${libs.versions.flatlaf.get()}:macos-arm64@dylib")
    implementation("com.formdev:flatlaf:${libs.versions.flatlaf.get()}:macos-x86_64@dylib")
    implementation("com.formdev:flatlaf:${libs.versions.flatlaf.get()}:windows-x86_64@dll")
    implementation("com.formdev:flatlaf:${libs.versions.flatlaf.get()}:windows-arm64@dll")

    implementation(libs.bundles.batik) // Apache batik for SVG handling
}

pitest {
    // Measured 2026-11-25 at approximately 16.9% (23 killed or timed out of 136
    // mutants); the floor sits two points below. Eighty-eight mutants have no
    // coverage, mostly in SimulationWithUI, DisplayWrapper2D, PaletteColorMap
    // and the portrayal factories. The 25 survivors are in PaletteColorMap,
    // NumberGridPortrayalFactory and SpeciesBiomassFieldsPortrayalFactory. The
    // floor measures this module's coverage, not the strength of its tests.
    // Bump this floor up, never down.
    mutationThreshold.set(14)
}
