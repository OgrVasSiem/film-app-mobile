package com.example.film_app_mobile.feature.roomResults.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.models.JointDecision

@Composable
internal fun ChoiceRow(film: Film, answer: JointDecision?, open: () -> Unit) {
    val match = answer?.match == true
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (match) AppTheme.colors.swipeLike.copy(alpha = .12f) else AppTheme.colors.surface)
            .border(1.dp, if (match) AppTheme.colors.swipeLike else AppTheme.colors.border, shape)
            .clickable(onClick = open).padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(44.dp, 66.dp).clip(RoundedCornerShape(8.dp))) {
            Poster(film.posterUrl, Modifier.fillMaxSize(), androidx.compose.ui.layout.ContentScale.Crop)
        }
        Column(Modifier.weight(1f)) {
            AppText(film.title, style = AppTheme.typography.button, maxLines = 2, overflow = TextOverflow.Ellipsis)
            AppText(
                stringResource(
                    when {
                        match -> R.string.joint_confirmed
                        !answer?.answers.isNullOrEmpty() ->
                            if (answer.answers.all { it == "WONT_WATCH" }) R.string.joint_all_skipped
                            else R.string.joint_different
                        answer?.partnerDecision == null -> R.string.joint_pending
                        answer.decision == answer.partnerDecision -> R.string.joint_skip_both
                        else -> R.string.joint_different
                    }
                ),
                style = AppTheme.typography.caption,
                color = if (match) AppTheme.colors.swipeLike else AppTheme.colors.textSecondary,
            )
        }
        if (answer != null && answer.answers.isNotEmpty()) {
            Column {
                answer.answers.chunked(4).forEach { votes -> Row { votes.forEach { VoteIcon(it) } } }
            }
        } else {
            VoteIcon(answer?.decision)
            VoteIcon(answer?.partnerDecision)
        }
    }
}

@Composable
private fun VoteIcon(decision: String?) {
    val (icon, label, color) = when (decision) {
        "WILL_WATCH" -> Triple(R.drawable.decision_heart, R.string.joint_yes, AppTheme.colors.swipeLike)
        "WONT_WATCH" -> Triple(R.drawable.decision_cross, R.string.joint_no, AppTheme.colors.swipeDislike)
        else -> Triple(R.drawable.material_schedule, R.string.joint_pending, AppTheme.colors.textSecondary)
    }
    Icon(
        painterResource(icon), stringResource(label),
        Modifier.size(32.dp).background(color.copy(alpha = .16f), CircleShape).padding(8.dp),
        tint = color,
    )
}
