package com.devinetech.mizu.ui.screens

import androidx.compose.ui.res.vectorResource
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.Drink
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.Update
import com.devinetech.mizu.data.UpdateKind
import com.devinetech.mizu.data.isAllWater
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.data.waterText
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.components.DrinkInfo
import com.devinetech.mizu.ui.components.DrinkPicker
import com.devinetech.mizu.ui.components.MenuRow
import com.devinetech.mizu.ui.components.MizuField
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.components.ServingButtons
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

/** Full screens that open on top of the tabs. */
enum class Page(@StringRes val titleRes: Int, val icon: ImageVector) {
    MEALS(R.string.page_meals, Icons.Filled.ShoppingCart),
    CALENDAR(R.string.page_calendar, Icons.Filled.DateRange),
    CREW(R.string.page_crew, Icons.Filled.Face),
    DOJO(R.string.page_dojo, Icons.Filled.Person),
    REMINDERS(R.string.page_reminders, Icons.Filled.Notifications),
    PREMIUM(R.string.page_premium, Icons.Filled.Star),
    APPEARANCE(R.string.page_appearance, Icons.Filled.Create),
    SETTINGS(R.string.page_settings, Icons.Filled.Settings),
    GUIDE(R.string.page_guide, Icons.Filled.Info),
    ACCOUNT(R.string.page_account, Icons.Filled.AccountCircle),

    /** Settings > Island. Opened from Settings, not the menu. */
    ISLAND(R.string.page_island, Icons.Filled.Place),

    /** Pro's Grove shop and naming a plot, opened from Mori, never from a menu. */
    MORI_SHOP(R.string.mori_shop, Icons.Filled.ShoppingCart),
    MORI_NAME(R.string.mori_name_title, Icons.Filled.Create),

    /** The coin history, opened from a coin chip (Today, Mori and the shop). */
    COINS(R.string.coins_title, Icons.Filled.Star),

    /** Redeeming a Google Play promo code, opened from Premium and the paywall. */
    PROMO(R.string.promo_title, Icons.Filled.Star)
}

/** Pages that only open from their own screen (Mori's, or a coin chip), so the menus leave them out. */
val Page.inMenus: Boolean get() = this != Page.MORI_SHOP && this != Page.MORI_NAME && this != Page.COINS && this != Page.PROMO

/** The buddies' and the island's pages. Focus hides them (nothing is removed). */
val Page.playfulOnly: Boolean get() = this == Page.CREW || this == Page.ISLAND

/** The page's icon: Appearance uses the palette line icon, the others a Material icon. */
val Page.vector: ImageVector
    @Composable get() = if (this == Page.APPEARANCE) ImageVector.vectorResource(R.drawable.sym_palette) else icon

/** The page's name in the app's language. */
val Page.title: String
    @Composable get() = stringResource(titleRes)

/** The menu behind the button at the top left of Home. */
@Composable
fun MenuDrawer(data: AppData, onPage: (Page) -> Unit) {
    ModalDrawerSheet(drawerContainerColor = MizuColors.Sheet, drawerContentColor = MizuColors.Text) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Row(
                Modifier.padding(Space.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                CharacterCanvas(data.todayBuddy(), 1f, Modifier.height(76.dp))
                Column {
                    Text(
                        "Mizu", color = MizuColors.Text, fontSize = 26.sp,
                        fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                    )
                    if (data.premium != Premium.NONE) {
                        Text(stringResource(R.string.package_name, data.premium.label), color = MizuColors.AmberText, fontSize = 14.sp)
                    }
                }
            }
            HorizontalDivider(color = MizuColors.Line)
            Page.entries.filter { it != Page.ISLAND && it.inMenus && !(MizuColors.isFocus && it.playfulOnly) }
                .forEach { page -> MenuRow(page.vector, page.title) { onPage(page) } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MizuSheet(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MizuColors.Sheet,
        contentColor = MizuColors.Text
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen)
                .padding(bottom = Space.xl)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Space.l)
        ) {
            Text(
                title, modifier = Modifier.semantics { heading() },
                color = MizuColors.Text, fontSize = 24.sp, fontFamily = HeadingFont,
                fontWeight = FontWeight.SemiBold
            )
            content()
        }
    }
}

/** The raised + button: the usual servings, or any amount. */
@Composable
/** [focusAmount] puts the cursor in "another amount" (Pro's long-press on its add button). */
fun AddWaterSheet(onAdd: (Drink, Int) -> Unit, onDismiss: () -> Unit, focusAmount: Boolean = false) {
    MizuSheet(stringResource(R.string.add_water_label), onDismiss) { AddWaterContent(onAdd, onDismiss, focusAmount = focusAmount) }
}

/** The amounts allowed in the "Another amount" box. */
internal val CUSTOM_ML = 10..2000

@Composable
internal fun AddWaterContent(
    onAdd: (Drink, Int) -> Unit, onDismiss: () -> Unit, startDrink: Int = 0, startAmount: String = "",
    focusAmount: Boolean = false
) {
    var drinkIndex by rememberSaveable { mutableIntStateOf(startDrink) }
    var amount by rememberSaveable { mutableStateOf(startAmount) }
    val amountFocus = remember { FocusRequester() }
    LaunchedEffect(focusAmount) { if (focusAmount) runCatching { amountFocus.requestFocus() } }
    val drink = DRINKS[drinkIndex]
    val ml = amount.toIntOrNull()?.takeIf { it in CUSTOM_ML }

    Column(verticalArrangement = Arrangement.spacedBy(Space.l)) {
        DrinkPicker(drinkIndex, { drinkIndex = it })
        DrinkInfo(drink)
        ServingButtons(drink, onAdd = {
            onAdd(drink, it)
            onDismiss()
        })
        SectionLabel(stringResource(R.string.another_amount))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            MizuField("ml", amount, { amount = it.filter(Char::isDigit).take(4) }, Modifier.weight(1f).focusRequester(amountFocus))
            Button(
                onClick = {
                    ml?.let { onAdd(drink, it) }
                    onDismiss()
                },
                enabled = ml != null,
                modifier = Modifier.heightIn(min = 56.dp),
                shape = MizuShapes.Control,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MizuColors.Button, contentColor = MizuColors.OnButton
                )
            ) { Text(stringResource(R.string.add), fontWeight = FontWeight.SemiBold, fontSize = 17.sp) }
        }
        if (ml != null && !drink.isAllWater) {
            Text(
                drink.waterText(ml).text(), color = MizuColors.Link, fontSize = 14.sp, lineHeight = 18.sp,
                fontWeight = FontWeight.Bold
            )
        } else {
            Text(
                stringResource(R.string.custom_range, CUSTOM_ML.first, CUSTOM_ML.last), color = MizuColors.Muted, fontSize = 13.sp
            )
        }
    }
}

/** The bell. */
@Composable
fun UpdatesSheet(updates: List<Update>, onOpen: (UpdateKind) -> Unit, onDismiss: () -> Unit) {
    MizuSheet(stringResource(R.string.updates_title), onDismiss) { UpdatesContent(updates, onOpen) }
}

@Composable
internal fun UpdatesContent(updates: List<Update>, onOpen: (UpdateKind) -> Unit) {
    Column {
        updates.forEachIndexed { i, update ->
            if (i > 0) HorizontalDivider(color = MizuColors.Line)
            val icon = when (update.kind) {
                UpdateKind.GOAL -> Icons.Filled.Favorite
                UpdateKind.STREAK -> Icons.Filled.Star
                UpdateKind.MEALS -> Icons.Filled.ShoppingCart
                UpdateKind.REMINDERS -> Icons.Filled.Notifications
            }
            MenuRow(icon, update.title.text(), update.text.text()) { onOpen(update.kind) }
        }
    }
}
