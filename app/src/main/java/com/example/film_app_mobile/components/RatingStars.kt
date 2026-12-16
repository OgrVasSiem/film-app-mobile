package com.example.film_app_mobile.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun ratingLabel(value: Int?): String =
    if (value == null) stringResource(R.string.rating_empty)
    else stringResource(R.string.rating_out_of_ten, value)

@Composable
internal fun RatingStars(
    value: Int?,
    modifier: Modifier = Modifier,
    onChange: ((Int?) -> Unit)? = null,
) {
    val label = ratingLabel(value)
    val star = painterResource(R.drawable.material_star)
    Row(
        modifier.fillMaxWidth()
            .height(if (onChange == null) 24.dp else 48.dp)
            .testTag("rating-stars")
            .semantics { if (onChange == null) contentDescription = label },
    ) {
        repeat(5) { index ->
            val points = ((value ?: 0) - index * 2).coerceIn(0, 2)
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                if (points < 2) {
                    Icon(
                        star,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        tint = AppTheme.colors.textSecondary.copy(alpha = .4f),
                    )
                }
                if (points > 0) {
                    Icon(
                        star,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().drawWithContent {
                            clipRect(right = size.width * points / 2f) {
                                this@drawWithContent.drawContent()
                            }
                        },
                        tint = AppTheme.colors.gold,
                    )
                }
                if (onChange != null) {
                    Row(Modifier.matchParentSize()) {
                        repeat(2) { half ->
                            val score = index * 2 + half + 1
                            val description = ratingLabel(score)
                            Box(
                                Modifier.weight(1f).fillMaxHeight()
                                    .semantics {
                                        contentDescription = description
                                        selected = score == value
                                    }
                                    .clickable(role = Role.Button) {
                                        onChange(if (score == value) null else score)
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}
