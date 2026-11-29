package com.example

import com.example.data.repository.SunnahRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SunnahRepositoryTest {

  @Test
  fun narratorNamesHaveBothAppLanguages() {
    SunnahRepository.authenticSunnahs.forEach { item ->
      assertFalse("${item.id}: Arabic narrator must not contain an English name", item.narratorAr.any { it in 'A'..'Z' || it in 'a'..'z' })
      assertTrue("${item.id}: original English name is preserved", item.narrator.any { it in 'A'..'Z' })
      assertTrue("${item.id}: Arabic narrator includes a name", item.narratorAr.substringBefore('(').trim().length > 2)
    }
  }

  @Test
  fun testAuthenticSunnahCollection() {
    val sunnahs = SunnahRepository.authenticSunnahs
    assertFalse("Sunnah collection must not be empty", sunnahs.isEmpty())

    // Verify all have authentic citations
    sunnahs.forEach { item ->
      assertNotNull("Title Arabic must not be null", item.titleAr)
      assertTrue("Title Arabic must not be blank", item.titleAr.isNotBlank())
      assertTrue("Arabic hadith must not be blank", item.arabicHadith.isNotBlank())
      assertTrue("Reference must not be blank", item.reference.isNotBlank())
      assertTrue(
        "Reference must mention authentic source like Bukhari, Muslim, Abu Dawud, Tirmidhi, or Nasa'i",
        item.reference.contains("البخاري") ||
            item.reference.contains("مسلم") ||
            item.reference.contains("الترمذي") ||
            item.reference.contains("النسائي") ||
            item.reference.contains("أبي داود") ||
            item.reference.contains("ابن خزيمة") ||
            item.reference.contains("الترغيب") ||
            item.reference.contains("الطبراني") ||
            item.reference.contains("الجامع")
      )
    }
  }

  @Test
  fun testContainsSunanRawatib() {
    val rawatib = SunnahRepository.authenticSunnahs.find { it.id == "sunan_rawatib" }
    assertNotNull("Must include 12 Sunan Rawatib hadith", rawatib)
    assertTrue("Must mention Muslim", rawatib!!.reference.contains("مسلم"))
  }
}
