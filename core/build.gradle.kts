import groovy.json.JsonSlurper

plugins {
    id("buildsrc.convention.kotlin-multiplatform")
    kotlin("plugin.serialization")
}

// Single source of truth for the app version. Stable local builds default to the
// value in gradle.properties; CI overrides it (e.g. -Pmelo.version=2.5.0-nightly.20260923).
val meloVersion: String = providers.gradleProperty("melo.version").getOrElse("2.7.0")

// Generate MeloVersion.kt so the version baked into every binary matches the
// `melo.version` property used by the build (stable vs nightly).
val generateMeloVersion =
    tasks.register("generateMeloVersion") {
        group = "build"
        description = "Generates MeloVersion.kt from the melo.version build property"
        val outputDir = layout.buildDirectory.dir("generated/melo-version/kotlin")
        outputs.dir(outputDir)
        inputs.property("meloVersion", meloVersion)
        doLast {
            val packageDir = outputDir.get().file("com/github/adriianh/core/util").asFile
            packageDir.mkdirs()
            File(packageDir, "MeloVersion.kt").writeText(
                """
                package com.github.adriianh.core.util

                object MeloVersion {
                    const val CURRENT = "$meloVersion"
                }
                """.trimIndent() + "\n",
            )
        }
    }

// Generate ActionIds and GeneratedActionCatalog from the declarative JSON catalog.
val actionCatalogJsonFile = layout.projectDirectory.file("src/commonMain/resources/shortcuts/actions_catalog.json")
val generateActionCatalog =
    tasks.register("generateActionCatalog") {
        group = "build"
        description = "Generates ActionIds and GeneratedActionCatalog from actions_catalog.json"
        val outputDir = layout.buildDirectory.dir("generated/action-catalog/kotlin")
        inputs.file(actionCatalogJsonFile)
        outputs.dir(outputDir)
        doLast {
            @Suppress("UNCHECKED_CAST")
            val root = JsonSlurper().parse(actionCatalogJsonFile.asFile) as Map<String, Any>

            @Suppress("UNCHECKED_CAST")
            val actions = root["actions"] as List<Map<String, Any>>

            fun toConstName(id: String): String =
                id
                    .replace(Regex("([a-z0-9])([A-Z])"), "$1_$2")
                    .replace('.', '_')
                    .uppercase()

            fun escapeKotlinString(value: String): String =
                value
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("$", "\\$")

            fun renderBinding(binding: Map<String, Any>): String {
                val args = mutableListOf<String>()
                val charVal = binding["char"] as? String
                val namedVal = binding["named"] as? String
                val factory =
                    when {
                        charVal != null -> {
                            args += "\"${escapeKotlinString(charVal)}\""
                            "KeyBinding.char"
                        }
                        namedVal != null -> {
                            args += "NamedKey.$namedVal"
                            "KeyBinding.named"
                        }
                        else -> error("Binding must specify either 'char' or 'named': $binding")
                    }
                if (binding["mod"] == true) args += "mod = true"
                if (binding["ctrl"] == true) args += "ctrl = true"
                if (binding["alt"] == true) args += "alt = true"
                if (binding["shift"] == true) args += "shift = true"
                return "$factory(${args.joinToString(", ")})"
            }

            val constLines =
                actions.joinToString("\n") { action ->
                    val id = action["id"] as String
                    "    const val ${toConstName(id)} = \"${escapeKotlinString(id)}\""
                }

            val actionEntries =
                actions.joinToString("\n") { action ->
                    val id = action["id"] as String
                    val constName = toConstName(id)
                    val category = action["category"] as String
                    val context = action["context"] as String

                    @Suppress("UNCHECKED_CAST")
                    val bindings = (action["defaultBindings"] as? List<Map<String, Any>>).orEmpty()
                    val bindingsExpr =
                        if (bindings.isEmpty()) {
                            "emptyList()"
                        } else {
                            "listOf(\n" +
                                bindings.joinToString(",\n") { "                        ${renderBinding(it)}" } +
                                ",\n                    )"
                        }
                    val allowRepeat = action["allowRepeat"] == true
                    val desktopOnly = action["desktopOnly"] == true
                    val gestureOnly = action["gestureOnly"] == true
                    val editable = action["editable"] != false

                    @Suppress("UNCHECKED_CAST")
                    val gestureSlots = (action["supportedGestureSlots"] as? List<String>).orEmpty()
                    val gesturesExpr =
                        if (gestureSlots.isEmpty()) {
                            "emptySet()"
                        } else {
                            "setOf(\n" +
                                gestureSlots.joinToString(",\n") { "                        MobileGestureSlot.$it" } +
                                ",\n                    )"
                        }
                    buildString {
                        appendLine("            AppAction(")
                        appendLine("                id = ActionIds.$constName,")
                        appendLine("                category = ShortcutCategory.$category,")
                        appendLine("                context = ShortcutContext.$context,")
                        appendLine("                defaultBindings = $bindingsExpr,")
                        if (allowRepeat) appendLine("                allowRepeat = true,")
                        if (desktopOnly) appendLine("                desktopOnly = true,")
                        if (gestureOnly) appendLine("                gestureOnly = true,")
                        if (!editable) appendLine("                editable = false,")
                        if (gestureSlots.isNotEmpty()) appendLine("                supportedGestureSlots = $gesturesExpr,")
                        append("            ),")
                    }
                }

            val packageDir = outputDir.get().file("com/github/adriianh/core/domain/shortcuts").asFile
            packageDir.mkdirs()
            File(packageDir, "GeneratedActionCatalog.kt").writeText(
                """
                package com.github.adriianh.core.domain.shortcuts

                import com.github.adriianh.core.domain.model.shortcuts.AppAction
                import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
                import com.github.adriianh.core.domain.model.shortcuts.MobileGestureSlot
                import com.github.adriianh.core.domain.model.shortcuts.NamedKey
                import com.github.adriianh.core.domain.model.shortcuts.ShortcutCategory
                import com.github.adriianh.core.domain.model.shortcuts.ShortcutContext

                object ActionIds {
                $constLines
                }

                internal object GeneratedActionCatalog {
                    val actions: List<AppAction> =
                        listOf(
                $actionEntries
                        )
                }
                """.trimIndent() + "\n",
            )
        }
    }

kotlin {
    sourceSets {
        commonMain {
            kotlin.srcDir(generateMeloVersion.map { it.outputs.files.singleFile })
            kotlin.srcDir(generateActionCatalog.map { it.outputs.files.singleFile })
            dependencies {
                implementation(libs.kotlinxDatetime)
                implementation(libs.kotlinxSerialization)
                implementation(libs.kotlinxCoroutines)
                implementation(libs.koinCore)
            }
        }
        val androidMain by getting {
            dependencies {
                implementation(libs.androidx.media3.exoplayer)
                implementation(libs.androidx.media3.exoplayer.hls)
            }
        }
        val jvmMain by getting {
            dependencies {
                implementation(libs.vlcj)
                implementation(libs.jmtc)
                implementation(libs.ktorClientCore)
            }
        }
        commonTest {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.kotlinxCoroutinesTest)
            }
        }
        jvmTest {
            dependencies {
                implementation(libs.mockk)
            }
        }
    }
}
