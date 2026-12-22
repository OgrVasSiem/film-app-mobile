package com.example.film_app_mobile.components.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.RatingStars
import com.example.film_app_mobile.components.ratingLabel
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun RatingStarsDialog(
    filmTitle: String,
    current: Int?,
    save: (Int?) -> Unit,
    dismiss: () -> Unit,
    visible: Boolean = true,
) {
    if (!visible) return
    var selection by rememberSaveable(filmTitle, current) { mutableStateOf(current) }

    AppDialog(visible = visible, dismiss = dismiss) {
        Column(
            Modifier.widthIn(max = 312.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AppTheme.colors.sheet)
                .border(1.dp, AppTheme.colors.border, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppText(
                    stringResource(R.string.rate_dialog_title),
                    style = AppTheme.typography.title,
                    textAlign = TextAlign.Center,
                )
                AppText(
                    "«$filmTitle»",
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                RatingStars(value = selection, onChange = { selection = it })

                AppText(
                    text = ratingLabel(selection),
                    style = AppTheme.typography.button,
                    color = if (selection == null) AppTheme.colors.textSecondary else AppTheme.colors.gold,
                )

                AppText(
                    stringResource(R.string.rate_dialog_hint),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier.weight(1f)
                        .clip(CircleShape)
                        .background(AppTheme.colors.textField)
                        .clickable(role = Role.Button, onClick = dismiss)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        stringResource(R.string.cancel),
                        style = AppTheme.typography.button,
                        color = AppTheme.colors.textPrimary,
                    )
                }
                Box(
                    Modifier.weight(1f)
                        .clip(CircleShape)
                        .background(AppTheme.colors.accent)
                        .clickable(role = Role.Button) {
                            save(selection)
                            dismiss()
                        }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        stringResource(R.string.save),
                        style = AppTheme.typography.button,
                        color = AppTheme.colors.onAccent,
                    )
                }
            }
        }
    }
}
