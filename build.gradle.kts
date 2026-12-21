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

buildscript {
    dependencies {
        // node-gradle (latest release, 7.1.0) brings a vulnerable Jackson 2 onto the build
        // classpath; drop once a node-gradle release brings 2.18.11 or later
        classpath(platform(libs.jackson2.bom))
    }
}

plugins {
    base
    alias(libs.plugins.node.gradle)
    alias(libs.plugins.spotless)
}

node {
    download = true
    version = libs.versions.nodejs
    // Downloaded through the Node.js repository declared in settings.gradle.kts
    distBaseUrl = null
}

// Prettier versions come from package.json, which IntelliJ's Prettier integration also uses, so
// that formatting in the IDE and in the build always agree
@Suppress("UNCHECKED_CAST")
val npmPackages = (groovy.json.JsonSlurper().parse(file("package.json")) as Map<String, Any>)
    .getValue("devDependencies") as Map<String, String>
val isWindows = System.getProperty("os.name").startsWith("Windows")

spotless {
    java {
        target(subprojects.map { "${it.name}/src/**/*.java" })
        removeUnusedImports()
        prettier(npmPackages)
            .nodeExecutable(
                tasks.nodeSetup.get().nodeDir.get()
                    .file(if (isWindows) "node.exe" else "bin/node").asFile
            )
            .npmExecutable(
                tasks.npmSetup.get().npmDir.get()
                    .file(if (isWindows) "npm.cmd" else "bin/npm").asFile
            )
            .configFile(".prettierrc")
            .npmInstallCache()
        // Existing years are kept as they are; IntelliJ's copyright profile updates them on edit
        licenseHeader(
            """
            /*
             * POSEIDON: an agent-based model of fisheries
             * Copyright (c) ${'$'}YEAR, University of Oxford.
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
            """.trimIndent() + "\n\n"
        )
    }
    format("markdown") {
        target("**/*.md")
        targetExclude("**/.*/**", "**/build/**", "**/bin/**", "**/out/**", "**/node_modules/**")
        prettier(npmPackages)
            .nodeExecutable(
                tasks.nodeSetup.get().nodeDir.get()
                    .file(if (isWindows) "node.exe" else "bin/node").asFile
            )
            .npmExecutable(
                tasks.npmSetup.get().npmDir.get()
                    .file(if (isWindows) "npm.cmd" else "bin/npm").asFile
            )
            .config(mapOf("parser" to "markdown", "proseWrap" to "always", "printWidth" to 80))
            .npmInstallCache()
    }
}

listOf("spotlessJava", "spotlessMarkdown").forEach {
    tasks.named(it) { dependsOn(tasks.nodeSetup, tasks.npmSetup) }
}

tasks.named("check") {
    dependsOn(subprojects.map { it.tasks.named("test") })
    // Javadoc errors otherwise surface only in CI
    dependsOn(subprojects.map { it.tasks.named("javadoc") })
}

allprojects {
    // Missing comments are not reported, and any other Javadoc problem fails the build
    tasks.withType<Javadoc>().configureEach {
        // Delombok copies every file of the source folders, such as .editorconfig, which Javadoc
        // would read as packages
        include("**/*.java")
        (options as StandardJavadocDocletOptions).apply {
            // MASON's jar contains .java files as well as .class files. Without a source path,
            // Javadoc finds those sources on the classpath and runs doclint on them, which fails
            // on the <tt> tags in MASON's comments. Pointing the source path at an empty
            // directory makes it use only the .class files.
            addStringOption("sourcepath", temporaryDir.path)
            addBooleanOption("Xdoclint:all,-missing", true)
            addBooleanOption("Werror", true)
        }
    }
}

subprojects {
    tasks.withType<Jar>().configureEach {
        archiveBaseName.set("${rootProject.name}-${project.name}")
    }
}

tasks.register<Javadoc>("aggregateJavadoc") {
    group = "documentation"
    description = "Generates aggregated Javadoc across all subprojects."
    dependsOn(subprojects.map { it.tasks.named("javadoc") })
    subprojects.forEach { sub ->
        source(sub.tasks.named("delombok"))
    }
    classpath = files(subprojects.map { it.configurations.getByName("compileClasspath") })
    setDestinationDir(layout.buildDirectory.dir("docs/javadoc").get().asFile)
    // Javadoc fetches each link's element-list at build time, so a host that is down fails this
    // task. javadoc.io serves the files of every released version; each version comes from the
    // catalog so that the links follow the libraries
    (options as StandardJavadocDocletOptions).links(
        "https://javadoc.io/static/com.google.guava/guava/${libs.versions.guava.get()}/",
        "https://javadoc.io/static/javax.measure/unit-api/${libs.versions.unit.api.get()}/",
        "https://javadoc.io/static/tech.tablesaw/tablesaw-core/${libs.versions.tablesaw.get()}/",
        "https://javadoc.jitpack.io/com/github/Dgzt/gdx-ai/${libs.versions.gdxai.get()}/javadoc/"
    )
}
