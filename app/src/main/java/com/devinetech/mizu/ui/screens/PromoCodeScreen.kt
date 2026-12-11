package com.devinetech.mizu.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.cleanPromoCode
import com.devinetech.mizu.data.promoRedeemUrl
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes

/**
 * Premium and purchases › Redeem a promo code. A full page, because a text box in a dialog never
 * settles in the tests. Mizu doesn't check the code: Redeem opens Google Play's own redeem page with
 * it filled in, and Google Play checks it. The unlock arrives like a purchase, when Mizu is next in
 * front (every resume asks Google Play).
 */
@Composable
fun PromoCodeScreen(onBack: () -> Unit, startCode: String = "") {
    val context = LocalContext.current
    var code by rememberSaveable { mutableStateOf(cleanPromoCode(startCode)) }
    var noStore by remember { mutableStateOf(false) }
    val redeem = {
        noStore = try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(promoRedeemUrl(code))))
            false
        } catch (e: ActivityNotFoundException) {
            true
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(stringResource(R.string.promo_title), onBack)
        Text(stringResource(R.string.promo_text), color = MizuColors.Text, fontSize = 16.sp)
        OutlinedTextField(
            value = code,
            onValueChange = { code = cleanPromoCode(it) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.promo_field)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { redeem() }),
            shape = MizuShapes.Control,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MizuColors.Accent, unfocusedBorderColor = MizuColors.Line,
                focusedContainerColor = MizuColors.Card, unfocusedContainerColor = MizuColors.Card,
                focusedLabelColor = MizuColors.Link, unfocusedLabelColor = MizuColors.Muted, cursorColor = MizuColors.Accent
            )
        )
        Button(
            onClick = { redeem() },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MizuShapes.Pill,
            colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
        ) { Text(stringResource(R.string.promo_redeem), fontSize = 16.sp) }
        Text(stringResource(R.string.promo_note), color = MizuColors.Muted, fontSize = 14.sp)
        if (noStore) Text(
            stringResource(R.string.promo_no_store), color = MizuColors.Red, fontSize = 15.sp,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}
