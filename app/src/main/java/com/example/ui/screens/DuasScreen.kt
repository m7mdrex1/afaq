package com.example.ui.screens

import com.example.R

import androidx.compose.ui.res.stringResource

import com.example.ui.components.enterStagger
import com.example.ui.components.pressScale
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DuaItem
import com.example.ui.theme.SakeenBlue
import com.example.ui.theme.SakeenCardBg
import com.example.ui.theme.SakeenCardBorder
import com.example.ui.theme.SakeenGold
import com.example.ui.theme.SakeenNavyDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.viewmodel.PrayerViewModel
import com.example.ui.viewmodel.NavTab

data class AthkarCategoryItem(
  val id: String,
  val titleAr: String,
  val titleEn: String,
  val count: Int,
  val icon: ImageVector,
  val iconTint: Color,
  val iconBg: Color
)

@Composable
fun DuasScreen(
  viewModel: PrayerViewModel,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsState()
  val showEnglish = uiState.settings.showEnglishTranslation
  if (uiState.currentTab == NavTab.TASBIH) {
    val leaveTasbih = { viewModel.setTab(NavTab.DUAS) }
    BackHandler(onBack = leaveTasbih)
    TasbihScreen(uiState, viewModel, onBack = leaveTasbih, modifier = modifier)
    return
  }

  var selectedCategory by remember { mutableStateOf<AthkarCategoryItem?>(null) }

  BackHandler(enabled = selectedCategory != null) {
    selectedCategory = null
  }

  val athkarCategories = remember {
    listOf(
      AthkarCategoryItem("morning", "أذكار الصباح", "Morning Adhkar", 45, Icons.Default.WbSunny, Color(0xFFF59E0B), Color(0x22F59E0B)),
      AthkarCategoryItem("evening", "أذكار المساء", "Evening Adhkar", 42, Icons.Default.NightsStay, Color(0xFF818CF8), Color(0x226366F1)),
      AthkarCategoryItem("after_prayer", "أذكار بعد الصلاة", "After Prayer Adhkar", 28, Icons.Default.Mosque, Color(0xFF60A5FA), Color(0x223B82F6)),
      AthkarCategoryItem("sleep", "أذكار النوم", "Sleep Adhkar", 20, Icons.Default.Bed, Color(0xFF34D399), Color(0x2210B981)),
      AthkarCategoryItem("wake", "أذكار الاستيقاظ", "Waking Adhkar", 12, Icons.Default.WbTwilight, Color(0xFFF97316), Color(0x22F97316)),
      AthkarCategoryItem("quran_dua", "أدعية من القرآن الكريم", "Quranic Supplications", 36, Icons.Default.MenuBook, Color(0xFF2DD4BF), Color(0x2214B8A6)),
      AthkarCategoryItem("general", "أذكار وأدعية عامة", "General Supplications", 50, Icons.Default.MoreHoriz, Color(0xFFFBBF24), Color(0x22F59E0B))
    )
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(SakeenNavyDark)
  ) {
    val categorySel = selectedCategory
    if (categorySel == null) {
      // Main Athkar Overview Screen
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp)
      ) {
        // 1. Header
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            // Quick Language / Translation Toggle Pill
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = if (showEnglish) Color(0x2A10B981) else SakeenCardBg,
              border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (showEnglish) Color(0xFF10B981) else SakeenCardBorder
              ),
              modifier = Modifier
                .clickable {
                  val updated = uiState.settings.copy(showEnglishTranslation = !showEnglish)
                  viewModel.updateSettings(updated)
                }
                .testTag("athkar_lang_toggle")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Default.Language,
                  contentDescription = null,
                  tint = if (showEnglish) Color(0xFF10B981) else TextMuted,
                  modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (showEnglish) stringResource(R.string.duas_english_on) else stringResource(R.string.duas_arabic_only),
                  color = if (showEnglish) Color(0xFF10B981) else TextMuted,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }

            Text(
              text = if (showEnglish) stringResource(R.string.duas_title_bilingual) else stringResource(R.string.duas_title),
              color = TextWhite,
              fontSize = 20.sp,
              fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.size(36.dp))
          }

          Spacer(modifier = Modifier.height(18.dp))
        }

        item {
          OutlinedButton(
            onClick = { viewModel.setTab(NavTab.TASBIH) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_tasbih")
          ) {
            Text(stringResource(R.string.tasbih_title), color = SakeenBlue, fontWeight = FontWeight.SemiBold)
          }
        }

        // 2. Category blocks: two per row, no search / filters (only a handful of categories)
        itemsIndexed(athkarCategories.chunked(2)) { rowIndex, pair ->
          Row(
            modifier = Modifier.fillMaxWidth().enterStagger(rowIndex).padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            pair.forEach { cat ->
              val countInCat = viewModel.allDuas.count { it.category == cat.id }
              AthkarBlock(
                cat = cat,
                count = if (countInCat > 0) countInCat else cat.count,
                showEnglish = showEnglish,
                onClick = { selectedCategory = cat },
                modifier = Modifier.weight(1f)
              )
            }
            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
          }
        }

        item {
          Spacer(modifier = Modifier.height(96.dp))
        }
      }
    } else {
      // 5. Category Detail Screen: Showing Individual Duas
      val currentCategory = categorySel
      val categoryDuas = viewModel.allDuas.filter { it.category == currentCategory.id }
      val counterMap = remember { mutableStateMapOf<String, Int>() }

      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp)
      ) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            IconButton(
              onClick = { selectedCategory = null },
              modifier = Modifier.testTag("athkar_back_button")
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.a11y_back),
                tint = TextWhite
              )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = currentCategory.titleAr,
                color = TextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )
              if (showEnglish) {
                Text(
                  text = currentCategory.titleEn,
                  color = TextMuted,
                  fontSize = 11.sp
                )
              }
            }

            Spacer(modifier = Modifier.size(48.dp))
          }

          Spacer(modifier = Modifier.height(14.dp))
        }

        itemsIndexed(categoryDuas) { staggerIndex, dua ->
        Column(modifier = Modifier.enterStagger(staggerIndex)) {
          val count = counterMap[dua.id] ?: 0
          val isCompleted = count >= dua.repeatCount

          Card(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 6.dp)
              .testTag("dua_card_${dua.id}"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = SakeenCardBg),
            border = androidx.compose.foundation.BorderStroke(
              1.dp,
              if (isCompleted) Color(0xFF10B981).copy(alpha = 0.6f) else SakeenCardBorder
            )
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              // Arabic Text
              Text(
                text = dua.arabic,
                color = TextWhite,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                lineHeight = 28.sp,
                modifier = Modifier.fillMaxWidth()
              )

              // Optional English translation (Only when enabled in settings)
              if (showEnglish) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = dua.translation,
                  color = TextMuted,
                  fontSize = 12.sp,
                  lineHeight = 18.sp
                )
              }

              Spacer(modifier = Modifier.height(12.dp))

              // Bottom Row: Reference + Copy Button + Interactive Counter
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                  Text(
                    text = stringResource(R.string.sunnah_source) + dua.reference,
                    color = TextMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.weight(1f, fill = false)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Dhikr", dua.arabic + "\n\nالمصدر: " + dua.reference)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, context.getString(R.string.duas_dhikr_copied), Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(48.dp)
                  ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.a11y_copy), tint = TextMuted, modifier = Modifier.size(17.dp))
                  }
                }

                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = if (isCompleted) Color(0xFF10B981) else SakeenBlue,
                  modifier = Modifier
                    .clickable {
                      val current = counterMap[dua.id] ?: 0
                      if (current < dua.repeatCount) {
                        counterMap[dua.id] = current + 1
                      }
                    }
                    .testTag("counter_button_${dua.id}")
                ) {
                  Text(
                    text = if (isCompleted) stringResource(R.string.duas_done) else "${dua.repeatCount - count}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                  )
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

/** A square-ish tile for one adhkar category: tinted icon, title, count. */
@Composable
private fun AthkarBlock(
  cat: AthkarCategoryItem,
  count: Int,
  showEnglish: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = SakeenCardBg,
    border = androidx.compose.foundation.BorderStroke(1.dp, cat.iconTint.copy(alpha = 0.35f)),
    modifier = modifier
      .height(136.dp)
      .pressScale()
      .clip(RoundedCornerShape(22.dp))
      .clickable(onClick = onClick)
      .testTag("athkar_category_${cat.id}")
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          androidx.compose.ui.graphics.Brush.verticalGradient(listOf(cat.iconBg, Color.Transparent))
        )
        .padding(14.dp)
    ) {
     Column(modifier = Modifier.fillMaxSize()) {
      Surface(shape = RoundedCornerShape(14.dp), color = cat.iconBg, modifier = Modifier.size(40.dp)) {
        Box(contentAlignment = Alignment.Center) {
          Icon(cat.icon, contentDescription = null, tint = cat.iconTint, modifier = Modifier.size(24.dp))
        }
      }
      Spacer(modifier = Modifier.weight(1f))
      Column {
        Text(
          text = cat.titleAr, color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold,
          maxLines = 2, lineHeight = 20.sp, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
        if (showEnglish) Text(text = cat.titleEn, color = TextMuted, fontSize = 10.sp, maxLines = 1)
        Text(text = stringResource(R.string.duas_count, count.toString()), color = cat.iconTint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
      }
     }
    }
  }
}
