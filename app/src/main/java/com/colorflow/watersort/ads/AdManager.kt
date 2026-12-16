package com.colorflow.watersort.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.colorflow.watersort.BuildConfig
import com.colorflow.watersort.core.GameConfig
import com.colorflow.watersort.save.SaveManager
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

object AdManager {
    private const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    private const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    private const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

    private const val PROD_BANNER_ID = "ca-app-pub-6827648916951660/3151242982"
    private const val PROD_INTERSTITIAL_ID = "ca-app-pub-6827648916951660/8263968869"
    private const val PROD_REWARDED_ID = "ca-app-pub-6827648916951660/5968978012"

    private var initialized = false
    private var levelsSinceInterstitial = 0
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var loadingInterstitial = false
    private var loadingRewarded = false

    fun getBannerUnitId(): String = if (BuildConfig.DEBUG) TEST_BANNER_ID else PROD_BANNER_ID
    fun getInterstitialUnitId(): String = if (BuildConfig.DEBUG) TEST_INTERSTITIAL_ID else PROD_INTERSTITIAL_ID
    fun getRewardedUnitId(): String = if (BuildConfig.DEBUG) TEST_REWARDED_ID else PROD_REWARDED_ID

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        if (BuildConfig.DEBUG) {
            val cfg = RequestConfiguration.Builder()
                .setTestDeviceIds(listOf("25ECC6648018704A88081500562549CB"))
                .build()
            MobileAds.setRequestConfiguration(cfg)
        }
        MobileAds.initialize(context.applicationContext) {
            loadInterstitial(context.applicationContext)
            loadRewarded(context.applicationContext)
        }
    }

    fun buildAdRequest(): AdRequest {
        val builder = AdRequest.Builder()
        if (!SaveManager.current.settings.personalizedAdsConsent) {
            val extras = Bundle().apply { putString("npa", "1") }
            builder.addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
        }
        return builder.build()
    }

    fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    fun loadInterstitial(context: Context) {
        if (SaveManager.current.removeAds || loadingInterstitial || interstitialAd != null) return
        if (!isNetworkAvailable(context)) return
        loadingInterstitial = true
        InterstitialAd.load(
            context.applicationContext,
            getInterstitialUnitId(),
            buildAdRequest(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    loadingInterstitial = false
                    interstitialAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingInterstitial = false
                    interstitialAd = null
                }
            }
        )
    }

    fun loadRewarded(context: Context) {
        if (loadingRewarded || rewardedAd != null) return
        if (!isNetworkAvailable(context)) return
        loadingRewarded = true
        RewardedAd.load(
            context.applicationContext,
            getRewardedUnitId(),
            buildAdRequest(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    loadingRewarded = false
                    rewardedAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingRewarded = false
                    rewardedAd = null
                }
            }
        )
    }

    fun maybeShowInterstitialOnLevelComplete(activity: Activity?, completedLevelId: Int) {
        if (activity == null || activity.isFinishing || activity.isDestroyed || SaveManager.current.removeAds) return
        if (completedLevelId in 1..GameConfig.INTERSTITIAL_GRACE_LEVELS) return

        levelsSinceInterstitial++
        if (levelsSinceInterstitial < GameConfig.INTERSTITIAL_FREQUENCY_LEVELS) return

        val ad = interstitialAd
        if (ad == null) {
            loadInterstitial(activity)
            return
        }
        levelsSinceInterstitial = 0
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                loadInterstitial(activity)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitialAd = null
                loadInterstitial(activity)
            }
        }
        ad.show(activity)
    }

    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            return
        }
        val ad = rewardedAd
        if (ad == null) {
            loadRewarded(activity)
            onUnavailable()
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                loadRewarded(activity)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                loadRewarded(activity)
                if (!earned) onUnavailable()
            }
        }
        ad.show(activity) {
            earned = true
            onRewardEarned()
        }
    }
}

@Composable
fun AdMobBannerBar(modifier: Modifier = Modifier) {
    if (SaveManager.current.removeAds) return
    val context = LocalContext.current
    val hasNetwork = remember(context) { AdManager.isNetworkAvailable(context) }
    if (!hasNetwork) return

    val unitId = remember { AdManager.getBannerUnitId() }
    val adView = remember {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val widthDp = (context.resources.displayMetrics.widthPixels / density).toInt().coerceAtLeast(320)
        val adaptive = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
        val adSize = if (adaptive == AdSize.INVALID) AdSize.BANNER else adaptive
        AdView(context).apply {
            adUnitId = unitId
            setAdSize(adSize)
            loadAd(AdManager.buildAdRequest())
        }
    }

    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { adView }
    )
    DisposableEffect(adView) {
        onDispose {
            adView.destroy()
        }
    }
}
