package com.example.ui.screens

import com.example.R

import androidx.compose.ui.res.stringResource

import com.example.ui.components.enterStagger
import androidx.compose.foundation.lazy.itemsIndexed
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SunnahCategory
import com.example.data.model.SunnahItem
import com.example.data.repository.SunnahRepository
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenNavyDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.viewmodel.PrayerViewModel

data class SunnahChapterItem(
  val id: String,
  val titleAr: String,
  val titleEn: String,
  val category: SunnahCategory,
  val icon: ImageVector,
  val iconTint: Color,
  val iconBg: Color
)

@Composable
fun SunnahScreen(
  viewModel: PrayerViewModel,
  isArabic: Boolean,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val showEnglish = viewModel.uiState.value.settings.showEnglishTranslation

  var selectedFilter by remember { mutableStateOf("all") }
  var searchQuery by remember { mutableStateOf("") }
  var selectedChapter by remember { mutableStateOf<SunnahChapterItem?>(null) }

  BackHandler(enabled = selectedChapter != null) {
    selectedChapter = null
  }

  val chapters = remember {
    listOf(
      SunnahChapterItem("athkar", "الأذكار والأدعية", "Adhkar & Supplications", SunnahCategory.DHIKR_DUA, Icons.Default.VolunteerActivism, Color(0xFF60A5FA), Color(0x223B82F6)),
      SunnahChapterItem("prayer", "الصلاة والسنن الرواتب", "Prayer & Voluntary Prayers", SunnahCategory.PRAYER, Icons.Default.Mosque, Color(0xFF34D399), Color(0x2210B981)),
      SunnahChapterItem("fasting", "الصيام والسنن المستحبة", "Fasting", SunnahCategory.FASTING, Icons.Default.WbSunny, Color(0xFFFBBF24), Color(0x22F59E0B)),
      SunnahChapterItem("charity", "الزكاة والصدقة", "Charity & Sadaqah", SunnahCategory.CHARITY, Icons.Default.VolunteerActivism, Color(0xFF2DD4BF), Color(0x2214B8A6)),
      SunnahChapterItem("eating", "آداب الطعام والشراب", "Etiquette of Food & Drink", SunnahCategory.EATING, Icons.Default.Restaurant, Color(0xFFF97316), Color(0x22F97316)),
      SunnahChapterItem("sleep", "آداب النوم والاستيقاظ", "Sleep & Waking", SunnahCategory.SLEEP, Icons.Default.NightsStay, Color(0xFF818CF8), Color(0x226366F1)),
      SunnahChapterItem("manners", "الأخلاق والآداب", "Manners & Good Character", SunnahCategory.CHARACTER, Icons.Default.Psychology, Color(0xFFE879F9), Color(0x22C084FC)),
      SunnahChapterItem("family", "الأسرة والمجتمع", "Family & Society", SunnahCategory.FAMILY, Icons.Default.FamilyRestroom, Color(0xFF38BDF8), Color(0x220284C7))
    )
  }

  val filterPills = listOf(
    "all" to stringResource(R.string.sunnah_filter_all),
    "worship" to stringResource(R.string.sunnah_filter_worship),
    "manners" to stringResource(R.string.sunnah_filter_manners),
    "daily" to stringResource(R.string.sunnah_filter_daily)
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(SakeenNavyDark)
  ) {
    val chapterSel = selectedChapter
    if (chapterSel == null) {
      // Main Sunnah Screen (Exact Match to Screen 3 in Mockup)
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp)
      ) {
        // 1. Header (from Mockup)
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Spacer(modifier = Modifier.size(36.dp))

            Text(
              text = stringResource(R.string.sunnah_title),
              color = TextWhite,
              fontSize = 20.sp,
              fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.size(36.dp))
          }

          Spacer(modifier = Modifier.height(18.dp))

          // 2. Search Bar
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
              Text(text = stringResource(R.string.sunnah_search_hint), color = TextMuted, fontSize = 14.sp)
            },
            leadingIcon = {
              Icon(Icons.Default.Search, contentDescription = stringResource(R.string.a11y_search), tint = TextMuted)
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("sunnah_search_field"),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = SakeenCardBg,
              unfocusedContainerColor = SakeenCardBg,
              focusedBorderColor = SakeenBlue,
              unfocusedBorderColor = SakeenCardBorder,
              focusedTextColor = TextWhite,
              unfocusedTextColor = TextWhite
            ),
            singleLine = true
          )

          Spacer(modifier = Modifier.height(14.dp))

          // 3. Filter Pills Horizontal Row (from Mockup)
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            items(filterPills) { (id, title) ->
              val isSelected = selectedFilter == id
              Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) SakeenBlue else SakeenCardBg,
                border = androidx.compose.foundation.BorderStroke(
                  1.dp,
                  if (isSelected) SakeenBlue else SakeenCardBorder
                ),
                modifier = Modifier
                  .clickable { selectedFilter = id }
                  .testTag("sunnah_filter_$id")
              ) {
                Text(
                  text = title,
                  color = if (isSelected) Color.White else TextMuted,
                  fontSize = 12.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(18.dp))
        }

        // 4. Chapters List (Matching Screen 3 in Mockup)
        val filteredList = chapters.filter { chapter ->
          val matchesFilter = when (selectedFilter) {
            "worship" -> chapter.category in listOf(SunnahCategory.PRAYER, SunnahCategory.FASTING, SunnahCategory.CHARITY, SunnahCategory.DHIKR_DUA)
            "manners" -> chapter.category in listOf(SunnahCategory.CHARACTER, SunnahCategory.FAMILY)
            "daily" -> chapter.category in listOf(SunnahCategory.EATING, SunnahCategory.SLEEP)
            else -> true
          }
          val matchesSearch = searchQuery.isBlank() || chapter.titleAr.contains(searchQuery) || chapter.titleEn.contains(searchQuery, ignoreCase = true)
          matchesFilter && matchesSearch
        }

        itemsIndexed(filteredList) { staggerIndex, chapter ->
        Column(modifier = Modifier.enterStagger(staggerIndex)) {
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 5.dp)
              .clickable { selectedChapter = chapter }
              .testTag("sunnah_chapter_${chapter.id}"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = SakeenCardBg),
            border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              // Left: Icon + Chapter Title
              Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = chapter.iconBg,
                  modifier = Modifier.size(44.dp)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = chapter.icon,
                      contentDescription = null,
                      tint = chapter.iconTint,
                      modifier = Modifier.size(22.dp)
                    )
                  }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                  text = chapter.titleAr,
                  color = TextWhite,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }

              // Chevron Arrow
              Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      }

        item {
          Spacer(modifier = Modifier.height(96.dp))
        }
      }
    } else {
      // Detailed Sunnah Items for selected Chapter
      val chapter = chapterSel
      val sunnahItems = SunnahRepository.authenticSunnahs.filter {
        it.category == chapter.category || chapter.id == "athkar"
      }

      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp)
      ) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            IconButton(
              onClick = { selectedChapter = null },
              modifier = Modifier.size(36.dp).testTag("back_to_sunnah_overview")
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.a11y_back), tint = TextWhite)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = chapter.titleAr,
              color = TextWhite,
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold
            )
          }

          Spacer(modifier = Modifier.height(16.dp))
        }

        itemsIndexed(sunnahItems) { staggerIndex, sunnah ->
        Column(modifier = Modifier.enterStagger(staggerIndex)) {
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 6.dp)
              .testTag("sunnah_card_${sunnah.id}"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = SakeenCardBg),
            border = androidx.compose.foundation.BorderStroke(1.dp, SakeenCardBorder)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = sunnah.titleAr,
                color = SakeenBlue,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
              )

              Spacer(modifier = Modifier.height(8.dp))

              Text(
                text = sunnah.arabicHadith,
                color = TextWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.End,
                lineHeight = 26.sp,
                modifier = Modifier.fillMaxWidth()
              )

              if (showEnglish) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = sunnah.englishTranslation,
                  color = TextMuted,
                  fontSize = 12.sp,
                  lineHeight = 17.sp
                )
              }

              Spacer(modifier = Modifier.height(10.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                  Text(
                    text = stringResource(R.string.sunnah_narrator, if (isArabic) sunnah.narratorAr else sunnah.narrator),
                    color = TextMuted,
                    fontSize = 11.sp
                  )
                  Text(
                    text = (stringResource(R.string.sunnah_source)) + sunnah.reference,
                    color = TextMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                  )
                }

                IconButton(
                  onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Sunnah", "${sunnah.titleAr}\n${sunnah.arabicHadith}\nالراوي: ${sunnah.narratorAr}\nالمصدر: ${sunnah.reference}"))
                    Toast.makeText(context, context.getString(R.string.sunnah_hadith_copied), Toast.LENGTH_SHORT).show()
                  },
                  modifier = Modifier.size(48.dp)
                ) {
                  Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.a11y_copy), tint = TextMuted, modifier = Modifier.size(17.dp))
                }
              }
            }
          }
        }
      }

        item {
          Spacer(modifier = Modifier.height(96.dp))
        }
      }
    }
  }
}
