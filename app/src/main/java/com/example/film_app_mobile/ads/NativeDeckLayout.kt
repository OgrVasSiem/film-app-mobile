package com.example.film_app_mobile.ads

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.LinearLayout.LayoutParams
import android.widget.TextView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.theme.AppColors
import com.yandex.mobile.ads.common.AdBindingResult
import com.yandex.mobile.ads.nativeads.MediaView
import com.yandex.mobile.ads.nativeads.NativeAd
import com.yandex.mobile.ads.nativeads.NativeAdAssets
import com.yandex.mobile.ads.nativeads.NativeAdView
import com.yandex.mobile.ads.nativeads.NativeAdViewBinder
import kotlin.math.ceil
import kotlin.math.roundToInt

/** All clickable assets belong to Yandex. The swipe and skip controls stay outside this view. */
internal class NativeDeckLayout(
    private val context: Context,
    private val palette: AppColors,
    private val compact: Boolean,
    private val cardHeight: Int,
) {
    val view = NativeAdView(context)
    private val inset = dp(if (compact) 12 else 16)
    private val column = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(palette.backgroundSecondary.toArgb())
        view.addView(this, MATCH_PARENT, MATCH_PARENT)
    }

    fun bind(ad: NativeAd): AdBindingResult {
        val assets = ad.adAssets
        val header = row().apply { setPadding(inset, dp(4), dp(8), dp(4)) }
        val sponsored = label(12, palette.accent, bold = true).apply {
            if (assets.sponsored.isNullOrBlank()) setText(R.string.deck_ad_label)
        }
        val age = label(12).apply { visibleWhen(!assets.age.isNullOrBlank()) }
        val menu = ImageView(context).apply {
            setPadding(dp(7), dp(7), dp(7), dp(7))
            visibleWhen(assets.isFeedbackAvailable)
        }
        header.addView(sponsored, LayoutParams(0, WRAP_CONTENT, 1f))
        header.addView(age)
        header.addView(menu, dp(34), dp(34))
        column.addView(header, MATCH_PARENT, WRAP_CONTENT)

        val media = MediaView(context)
        val frame = MediaFrame(context, media, assets)
        column.addView(frame, LayoutParams(MATCH_PARENT, 0, 1f))

        val brand = row().apply { setPadding(inset, dp(10), inset, dp(3)) }
        val icon = ImageView(context).apply { visibleWhen(assets.icon != null) }
        val title = label(if (compact) 15 else 20, palette.textPrimary, bold = true, lines = 2)
        brand.addView(icon, LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(10) })
        brand.addView(title, LayoutParams(0, WRAP_CONTENT, 1f))
        column.addView(brand, MATCH_PARENT, WRAP_CONTENT)

        val source = row().apply { setPadding(inset, 0, inset, dp(4)) }
        val domain = label(if (compact) 11 else 12, lines = 2).apply {
            visibleWhen(!assets.domain.isNullOrBlank())
        }
        val price = label(12, palette.textPrimary, bold = true).apply {
            visibleWhen(!assets.price.isNullOrBlank())
        }
        source.addView(domain, LayoutParams(0, WRAP_CONTENT, 1f).apply {
            if (price.visibility == View.VISIBLE) marginEnd = dp(8)
        })
        source.addView(price)
        column.addView(source, MATCH_PARENT, WRAP_CONTENT)

        val binder = NativeAdViewBinder.Builder(view)
            .setTitleView(title)
            .setDomainView(domain)
            .setAgeView(age)
            .setSponsoredView(sponsored)
            .setFeedbackView(menu)
            .setIconView(icon)
            .setPriceView(price)
            .setMediaView(media)

        if (!compact && !assets.body.isNullOrBlank()) {
            val body = label(14, lines = 2).apply { setPadding(inset, dp(2), inset, 0) }
            column.addView(body, MATCH_PARENT, WRAP_CONTENT)
            binder.setBodyView(body)
        }
        if (!assets.callToAction.isNullOrBlank()) {
            val action = label(15, palette.onAccent, bold = true).apply {
                gravity = Gravity.CENTER
                minHeight = dp(44)
                background = GradientDrawable().apply {
                    cornerRadius = dp(14).toFloat()
                    setColor(palette.accent.toArgb())
                }
            }
            column.addView(action, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                setMargins(inset, dp(8), inset, 0)
            })
            binder.setCallToActionView(action)
        }
        val warning = assets.warning
        if (warning != null) {
            val notice = label(11, lines = Int.MAX_VALUE).apply {
                gravity = Gravity.CENTER
                val area = warning.minimumRequiredArea
                val fraction = if (area > 1f) area / 100f else area
                minHeight = ceil(cardHeight * fraction).toInt()
                setPadding(inset, dp(4), inset, 0)
            }
            column.addView(notice, MATCH_PARENT, WRAP_CONTENT)
            binder.setWarningView(notice)
        }
        column.setPadding(0, 0, 0, inset)
        return ad.bindNativeAd(binder.build())
    }

    private fun label(
        size: Int,
        color: Color = palette.textSecondary,
        bold: Boolean = false,
        lines: Int = 1,
    ) = TextView(context).apply {
        textSize = size.toFloat()
        setTextColor(color.toArgb())
        if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        maxLines = lines
        ellipsize = TextUtils.TruncateAt.END
    }

    private fun row() = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun View.visibleWhen(show: Boolean) {
        visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun dp(value: Int) = (value * context.resources.displayMetrics.density).roundToInt()
}

/** Fit the creative into the space left after measuring text and mandatory notices. */
private class MediaFrame(
    context: Context,
    private val media: MediaView,
    assets: NativeAdAssets,
) : FrameLayout(context) {
    private val ratio = assets.media?.aspectRatio?.takeIf { it > 0f }
        ?: assets.image?.let { it.width.toFloat() / it.height.coerceAtLeast(1) }
        ?: 0f

    init {
        addView(media, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT, Gravity.CENTER))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        if (ratio <= 0f || !ratio.isFinite()) return
        val width = minOf(measuredWidth, (measuredHeight * ratio).roundToInt())
        val height = minOf(measuredHeight, (measuredWidth / ratio).roundToInt())
        media.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
        )
    }
}
