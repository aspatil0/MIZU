package com.devinetech.mizu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Facts
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.Space

private const val LOOPS = 200

/** Today's fact. Swipe either way for more: the pages loop. */
@Composable
fun FactCard(epochDay: Long, modifier: Modifier = Modifier) {
    val count = Facts.all.size
    // The key moves the pager to the new fact when the day changes while the app is open.
    key(epochDay) {
        val pager = rememberPagerState(initialPage = count * (LOOPS / 2) + Facts.indexForDay(epochDay)) {
            count * LOOPS
        }
        GlassSurface(modifier) {
            Box(
                Modifier.background(
                    Brush.linearGradient(listOf(MizuColors.Accent2.copy(alpha = 0.18f), Color.Transparent, Color(0x1FB79CFF)))
                )
            ) {
                HorizontalPager(state = pager, verticalAlignment = Alignment.Top) { page ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp)
                            .semantics(mergeDescendants = true) {}
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(Space.s)
                    ) {
                        Row {
                            Text(
                                stringResource(R.string.fact_title), modifier = Modifier.weight(1f),
                                color = MizuColors.Link, fontSize = 15.sp, fontWeight = FontWeight.Bold
                            )
                            Text(stringResource(R.string.fact_swipe), color = MizuColors.Muted, fontSize = 12.sp)
                        }
                        Text(
                            Facts.all[page % count],
                            color = MizuColors.Text, fontSize = 15.sp, lineHeight = 21.sp
                        )
                    }
                }
            }
        }
    }
}
