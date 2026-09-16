package com.photo.editor.presentation.common.components

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.toColorInt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.libraries.ads.mobile.sdk.common.AdChoicesView
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView
import com.photo.editor.core.ads.NexGenAdManager
import com.photo.editor.core.ui.theme.PrimaryColor
import com.photo.editor.presentation.states.NativeAdState

val Native_Ad_bg = Color(0xFF1A1A1A)
val TextColor = Color.White
val SubTextColor = Color.Gray

@Composable
fun NativeAdMedium(
    state: NativeAdState,
    modifier: Modifier = Modifier,
    isResumed: Boolean
) {
    // Determine if we should reserve space for the ad to avoid layout jumps (collapsing)
    // We show the container for Loading, Loaded and Failed to maintain layout stability
    val shouldReserveSpace = when (state) {
        is NativeAdState.Idle -> false
        else -> true
    }

    if (shouldReserveSpace) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(Native_Ad_bg)
                .height(130.dp)
        ) {
            when (state) {
                is NativeAdState.Loading -> NativeAdShimmer()
                is NativeAdState.Loaded -> {
                    if (isResumed) {
                        NativeAdContent(state.nativeAd, state.tag)
                    } else {
                        NativeAdShimmer()
                    }
                }
                is NativeAdState.Failed -> {
                    // Maintain height but show nothing or a small placeholder
                    // to avoid "ad collapsing" as requested
                }
                else -> {}
            }
        }
    }
}

@Composable
fun NativeAdShimmer() {
    val shimmerColors = listOf(
        Color.LightGray.copy(alpha = 0.6f),
        Color.LightGray.copy(alpha = 0.2f),
        Color.LightGray.copy(alpha = 0.6f),
    )

    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer"
    )

    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset.Zero,
        end = Offset(x = translateAnim.value, y = translateAnim.value)
    )

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Native_Ad_bg)
            .padding(vertical = 5.dp)
    ) {
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(brush)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.fillMaxHeight()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .background(brush)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(15.dp)
                    .background(brush)
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(brush)
            )
        }
    }
}

@Composable
fun NativeAdContent(nativeAd: NativeAd, tag: String) {
    DisposableEffect(nativeAd) {
        onDispose {
            // Recommendation: Destroy native ads when no longer in use.
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val nativeAdView = NativeAdView(ctx)
            val relativeLayout = RelativeLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ctx.dpToPx(130)
                )
                setPadding(0, ctx.dpToPx(5), 0, ctx.dpToPx(5))
                setBackgroundColor(Native_Ad_bg.toArgb())
            }

            // MediaView: 120x120dp, aligned to the start, rounded corners
            val mediaView = MediaView(ctx).apply {
                id = View.generateViewId()
                layoutParams = RelativeLayout.LayoutParams(ctx.dpToPx(120), ctx.dpToPx(120)).apply {
                    addRule(RelativeLayout.ALIGN_PARENT_START)
                    addRule(RelativeLayout.CENTER_VERTICAL)
                    marginStart = ctx.dpToPx(8)
                }
                clipToOutline = true
                outlineProvider = ViewOutlineProvider.BACKGROUND
                background = GradientDrawable().apply {
                    cornerRadius = ctx.dpToPx(16).toFloat()
                    setColor(android.graphics.Color.LTGRAY)
                }
            }
            relativeLayout.addView(mediaView)

            // Right Container (to the right of MediaView)
            val contentLayout = LinearLayout(ctx).apply {
                id = View.generateViewId()
                orientation = LinearLayout.VERTICAL
                layoutParams = RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.MATCH_PARENT,
                    RelativeLayout.LayoutParams.MATCH_PARENT
                ).apply {
                    addRule(RelativeLayout.END_OF, mediaView.id)
                    marginStart = ctx.dpToPx(8)
                    marginEnd = ctx.dpToPx(8)
                }
            }
            relativeLayout.addView(contentLayout)

            // AdChoices/Info Icon container at the top right
            val adChoicesContainer = AdChoicesView(ctx).apply {
                id = View.generateViewId()
                layoutParams = RelativeLayout.LayoutParams(
                    ctx.dpToPx(20),
                    ctx.dpToPx(20)
                ).apply {
                    addRule(RelativeLayout.ALIGN_PARENT_END)
                    addRule(RelativeLayout.ALIGN_PARENT_TOP)
                    marginEnd = ctx.dpToPx(4)
                }
            }
            relativeLayout.addView(adChoicesContainer)

            // Top Row: AD Badge and Headline
            val topRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            contentLayout.addView(topRow)

            // Ad Badge: Text "AD", size 10sp, dark border, rounded corners
            val adBadge = TextView(ctx).apply {
                text = "AD"
                textSize = 10f
                setTypeface(null, Typeface.BOLD)
                val color = "#444444".toColorInt()
                setTextColor(color)
                setPadding(ctx.dpToPx(4), 0, ctx.dpToPx(4), 0)
                background = GradientDrawable().apply {
                    setStroke(ctx.dpToPx(1), color)
                    cornerRadius = ctx.dpToPx(4).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = ctx.dpToPx(8)
                }
            }
            topRow.addView(adBadge)

            // Headline: 18sp, Bold
            val headlineView = TextView(ctx).apply {
                id = View.generateViewId()
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
                setTextColor(TextColor.toArgb())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }
            topRow.addView(headlineView)

            // Middle Row: Icon and Body
            val middleRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                ).apply {
                    topMargin = ctx.dpToPx(4)
                }
            }
            contentLayout.addView(middleRow)

            // Icon: 40x40dp, rounded
            val iconView = ImageView(ctx).apply {
                id = View.generateViewId()
                layoutParams = LinearLayout.LayoutParams(ctx.dpToPx(40), ctx.dpToPx(40)).apply {
                    marginEnd = ctx.dpToPx(8)
                }
                clipToOutline = true
                outlineProvider = ViewOutlineProvider.BACKGROUND
                background = GradientDrawable().apply {
                    cornerRadius = ctx.dpToPx(10).toFloat()
                }
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            middleRow.addView(iconView)

            // Body: 14sp, Max 2 lines
            val bodyView = TextView(ctx).apply {
                id = View.generateViewId()
                textSize = 14f
                setTextColor(SubTextColor.toArgb())
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }
            middleRow.addView(bodyView)

            // CTA Button: Blue background, white bold text, rounded corners
            val ctaButton = Button(ctx).apply {
                id = View.generateViewId()
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    ctx.dpToPx(35)
                ).apply {
                    topMargin = ctx.dpToPx(4)
                }
                background = GradientDrawable().apply {
                    setColor(PrimaryColor.toArgb())
                    cornerRadius = ctx.dpToPx(8).toFloat()
                }
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(android.graphics.Color.WHITE)
                isAllCaps = false
                setPadding(0, 0, 0, 0)
            }
            contentLayout.addView(ctaButton)

            // Set views to NativeAdView
            nativeAdView.headlineView = headlineView
            nativeAdView.bodyView = bodyView
            nativeAdView.callToActionView = ctaButton
            nativeAdView.iconView = iconView
            nativeAdView.adChoicesView = adChoicesContainer
            
            // Populate data
            headlineView.text = nativeAd.headline
            bodyView.text = nativeAd.body
            ctaButton.text = nativeAd.callToAction
            nativeAd.icon?.let { iconView.setImageDrawable(it.drawable) }

            nativeAdView.addView(relativeLayout)
            nativeAdView.registerNativeAd(nativeAd, mediaView)

            nativeAdView
        }
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, tag) {
        Log.d("NativeAdMedium", "LaunchedEffect started for tag: $tag")
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            Log.d("NativeAdMedium", "Lifecycle RESUMED for tag: $tag. Recording impression.")
            NexGenAdManager.recordNativeImpression(tag)
        }
    }
}

fun Context.dpToPx(dp: Int): Int {
    return (dp * resources.displayMetrics.density).toInt()
}

fun Color.toArgb(): Int {
    return (this.alpha * 255.0f + 0.5f).toInt() shl 24 or
            ((this.red * 255.0f + 0.5f).toInt() shl 16) or
            ((this.green * 255.0f + 0.5f).toInt() shl 8) or
            (this.blue * 255.0f + 0.5f).toInt()
}
