package com.example.film_app_mobile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

// Алерт оценки по спеке дизайнера: заголовок + название фильма, 5 звёзд 48dp (иконка 32),
// повторный тап по своей звезде снимает оценку, сохранение явной кнопкой.
@Composable
internal fun RatingStarsDialog(
    filmTitle: String,
    current: Int?,
    save: (Int?) -> Unit,
    dismiss: () -> Unit,
) {
    var selection by remember(filmTitle, current) { mutableStateOf(current) }
    Dialog(onDismissRequest = dismiss) {
        Column(
            Modifier.widthIn(max = 312.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AppTheme.colors.sheet)
                .border(1.dp, AppTheme.colors.border, RoundedCornerShape(16.dp))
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

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(5) { index ->
                    val star = index + 1
                    val filled = (selection ?: 0) >= star
                    Box(
                        Modifier.size(48.dp)
                            .clip(CircleShape)
                            .then(
                                if (selection == star)
                                    Modifier.background(AppTheme.colors.textField)
                                else Modifier
                            )
                            .clickable(role = Role.Button) {
                                selection = if (selection == star) null else star
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.material_star),
                            contentDescription = "$star",
                            modifier = Modifier.size(32.dp),
                            colorFilter =
                                ColorFilter.tint(
                                    if (filled) AppTheme.colors.gold
                                    else AppTheme.colors.textSecondary
                                ),
                        )
                    }
                }
            }

            AppText(
                stringResource(R.string.rate_dialog_hint),
                style = AppTheme.typography.caption,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )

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
