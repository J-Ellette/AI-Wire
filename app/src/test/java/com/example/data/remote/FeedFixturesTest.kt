package com.example.data.remote

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Guards the committed feed fixtures used by parser tests (Session 01+).
 *
 * The repository is public, so committed fixtures must be made up or heavily trimmed
 * (BUILD_SHEET.md → Session 00 fixture rule). Each fixture carries a "Made-up fixture" marker and
 * stays small; untrimmed real captures belong in the git-ignored feeds/real/ folder.
 */
class FeedFixturesTest {

    private val xmlFixtures = listOf(
        "rss_content_encoded.xml",
        "atom_published_updated.xml",
        "substack.xml",
        "rss_entities_cdata.xml",
        "rss_bad_date.xml",
        "rss_empty.xml",
        "arxiv_api.xml"
    )
    private val jsonFixtures = listOf("hf_daily_papers.json")

    private fun read(name: String): String {
        val stream = javaClass.classLoader!!.getResourceAsStream("feeds/$name")
        assertNotNull("Missing fixture feeds/$name", stream)
        return stream!!.bufferedReader().use { it.readText() }
    }

    @Test
    fun `xml fixtures are well formed`() {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        for (name in xmlFixtures) {
            val doc = factory.newDocumentBuilder().parse(read(name).byteInputStream())
            assertNotNull(name, doc.documentElement)
        }
    }

    @Test
    fun `json fixtures parse`() {
        for (name in jsonFixtures) {
            val parsed = Json.parseToJsonElement(read(name))
            assertTrue("$name should be a JSON array", parsed is JsonArray)
        }
    }

    @Test
    fun `fixtures follow the public repo fixture rule`() {
        for (name in xmlFixtures + jsonFixtures) {
            val text = read(name)
            assertTrue("$name must carry the 'Made-up fixture' marker", text.contains("Made-up fixture"))
            assertTrue("$name is ${text.length} chars; trim it (limit 6000)", text.length <= 6000)
        }
    }

    @Test
    fun `only expected fixtures are committed at top level`() {
        val dir = javaClass.classLoader!!.getResource("feeds")?.let { File(it.toURI()) }
        assertNotNull(dir)
        val present = dir!!.listFiles()!!.filter { it.isFile }.map { it.name }.toSet()
        assertEquals(
            "Add new fixtures to this test's lists (and follow the fixture rule)",
            (xmlFixtures + jsonFixtures).toSet(),
            present
        )
    }
}
