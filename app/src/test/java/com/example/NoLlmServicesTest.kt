package com.example

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * AI Wire intentionally makes no AI/LLM API calls and sends no article text to any such service
 * (BUILD_SHEET.md → Fixed constraints). This guard fails the build if Gemini / Firebase AI or other
 * LLM SDKs, endpoints or keys reappear — e.g. after an AI Studio sync re-adds them.
 *
 * News *keywords* such as "gemini" (the model people report on) are allowed: only exact
 * dependency coordinates, endpoints and key names are matched.
 */
class NoLlmServicesTest {

    private val forbidden = listOf(
        "firebase-ai",
        "firebase.ai",
        "generativeai",
        "generativelanguage.googleapis.com",
        "aiplatform.googleapis.com",
        "GEMINI_API_KEY",
        "MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API",
        "api.openai.com",
        "api.anthropic.com",
        "com.openai",
        "com.anthropic"
    )

    private val projectRoot: File by lazy {
        generateSequence(File(System.getProperty("user.dir") ?: ".").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }
    }

    private fun scannedFiles(): List<File> {
        val fixed = listOf(
            "app/build.gradle.kts",
            "build.gradle.kts",
            "settings.gradle.kts",
            "gradle/libs.versions.toml",
            "metadata.json",
            ".env.example"
        ).map { File(projectRoot, it) }.filter { it.exists() }
        val mainSources = File(projectRoot, "app/src/main").walkTopDown()
            .filter { it.isFile && it.extension in setOf("kt", "java", "xml", "json", "properties") }
            .toList()
        return fixed + mainSources
    }

    @Test
    fun `no LLM service dependencies, endpoints or keys are present`() {
        val files = scannedFiles()
        assertTrue("Scanner found no files; project root detection is broken", files.size > 10)

        val hits = files.flatMap { file ->
            val text = file.readText()
            forbidden.filter { text.contains(it, ignoreCase = true) }
                .map { "${file.relativeTo(projectRoot)} contains \"$it\"" }
        }
        assertTrue(
            "LLM services are not allowed in AI Wire (see BUILD_SHEET.md). Found:\n" +
                hits.joinToString("\n"),
            hits.isEmpty()
        )
    }

    @Test
    fun `personal use flag is defined`() {
        // Compile-time reference: fails to build if the flag is removed from build.gradle.kts.
        val flag: Boolean = BuildConfig.PERSONAL_USE
        assertTrue(flag || !flag)
    }
}
