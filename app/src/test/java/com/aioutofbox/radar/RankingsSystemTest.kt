package com.aioutofbox.radar

import com.aioutofbox.radar.data.repository.ModelPricingFormatter
import com.aioutofbox.radar.data.seed.SeedModelDto
import com.aioutofbox.radar.domain.model.RankedModel
import com.aioutofbox.radar.domain.model.RankingCategory
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RankingsSystemTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

    @Test
    fun `seed catalog has 10 plus unique models in every child category with both parent nodes`() {
        val modelsFile = File("src/main/assets/seed/power_index_models.json")
        val catsFile = File("src/main/assets/seed/ranking_categories.json")
        val models = json.decodeFromString<List<SeedModelDto>>(modelsFile.readText())
        val categories = json.decodeFromString<List<RankingCategory>>(catsFile.readText())
            .filter { it.id != "open-weight" }

        assertEquals(models.size, models.map { it.id }.distinct().size)
        assertTrue("Expected rich catalog >= 100 models, got ${models.size}", models.size >= 100)
        assertTrue("Expected commercial models >= 50", models.count { !it.openWeight } >= 50)
        assertTrue("Expected open-weight models >= 50", models.count { it.openWeight } >= 50)

        for (cat in categories) {
            val matches = models.filter { cat.id in it.categories || cat.id in it.primaryScores }
            assertTrue(
                "Category ${cat.id} must have >= 10 models, got ${matches.size}",
                matches.size >= 10,
            )
            assertTrue("Category ${cat.id} must include Commercial models", matches.any { !it.openWeight })
            assertTrue("Category ${cat.id} must include Open-Weight models", matches.any { it.openWeight })
        }
        assertTrue("Image generation should have >= 12 models", models.count { "image-gen" in it.categories } >= 12)
        assertTrue("Video generation should have >= 12 models", models.count { "video-gen" in it.categories } >= 12)
    }

    @Test
    fun `pricing formatter handles USD, INR, media units, and open-weight free self-host`() {
        val apiModel = RankedModel(
            id = "claude-test",
            name = "Claude Test",
            provider = "Anthropic",
            openWeight = false,
            priceInputUsd = 3.0,
            priceOutputUsd = 15.0,
            priceUnit = "per 1M tokens",
        )
        assertEquals("$3.00 in · $15.00 out", ModelPricingFormatter.compactRowPrice(apiModel, "USD"))
        assertEquals("₹254 in · ₹1268 out", ModelPricingFormatter.compactRowPrice(apiModel, "INR"))

        val imgModel = RankedModel(
            id = "img-test",
            name = "Image Test",
            provider = "OpenAI",
            openWeight = false,
            priceInputUsd = 0.08,
            priceOutputUsd = 0.08,
            priceUnit = "per image",
        )
        assertEquals("$0.08/img", ModelPricingFormatter.compactRowPrice(imgModel, "USD"))
        assertEquals("₹6.76/img", ModelPricingFormatter.compactRowPrice(imgModel, "INR"))

        val vidModel = RankedModel(
            id = "vid-test",
            name = "Video Test",
            provider = "Google DeepMind",
            openWeight = false,
            priceInputUsd = 0.40,
            priceOutputUsd = 0.40,
            priceUnit = "per second",
        )
        assertEquals("$0.40/sec", ModelPricingFormatter.compactRowPrice(vidModel, "USD"))
        assertEquals("₹33.80/sec", ModelPricingFormatter.compactRowPrice(vidModel, "INR"))

        val openFree = RankedModel(
            id = "ow-free",
            name = "Open Free",
            provider = "Alibaba Qwen",
            openWeight = true,
            priceInputUsd = 0.0,
            priceOutputUsd = 0.0,
        )
        assertEquals("Free · Self-host", ModelPricingFormatter.compactRowPrice(openFree, "USD"))
        assertEquals("Free · Self-host", ModelPricingFormatter.compactRowPrice(openFree, "INR"))
        assertEquals("Free ($0 / ₹0)", ModelPricingFormatter.dualCurrencyLabel(0.0))
    }
}
