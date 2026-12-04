package com.adsurge.mediation.sample.ads;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.adsurge.mediation.api.MediationAd;
import com.adsurge.mediation.api.MediationNativeAdListener;
import com.adsurge.mediation.api.ads.MediationMediaView;
import com.adsurge.mediation.api.ads.MediationNativeAd;
import com.adsurge.mediation.api.ads.MediationNativeAdLoader;
import com.adsurge.mediation.api.ads.MediationNativeAdView;
import com.adsurge.mediation.api.ads.MediationNativeAdViewBinder;
import com.adsurge.mediation.managers.AdSurgeMediationSDK;
import com.adsurge.mediation.sample.R;
import com.adsurge.mediation.sample.SampleAdConfig;
import com.adsurge.mediation.sample.WindowInsetsUtils;
import com.adsurge.mediation.util.AdError;

import java.util.Locale;

/**
 * Native ad sample (v1.9.0+). Load first, then show with one of the two integration styles:
 * <ul>
 *   <li>Basic style: read the assets from {@link MediationNativeAd}, fill your own views,
 *       declare them with {@code setXxxView}, and finally call {@code setNativeAd()}.</li>
 *   <li>Assisted style: declare the view IDs with {@link MediationNativeAdViewBinder} and call
 *       {@code loader.render(adView, ad)}. The SDK fills the text and icon assets, then binds.</li>
 * </ul>
 * One {@link MediationNativeAdLoader} is reused for the whole page: call {@code loadAd()} on it as many
 * times as needed, destroy each ad when it is no longer used, and destroy the loader in {@code onDestroy()}.
 */
public class NativeAdActivity extends Activity {

    private static final String TAG = "NativeAdActivity";

    private MediationNativeAdLoader mLoader;
    /** The ad currently loaded or on screen. Cleared by onAdShowFailed when binding is rejected. */
    private MediationNativeAd mNativeAd;

    private FrameLayout mContainer;
    private TextView mLogText;
    private Button mLoadButton;
    private Button mShowButton;
    private RadioButton mBinderRadio;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_native_ad);
        WindowInsetsUtils.applySystemBarInsets(this);

        mContainer = findViewById(R.id.native_container);
        mLogText = findViewById(R.id.text_log);
        mLoadButton = findViewById(R.id.btn_load);
        mShowButton = findViewById(R.id.btn_show);
        mBinderRadio = findViewById(R.id.radio_binder);
        mShowButton.setEnabled(false);

        createLoader();

        mLoadButton.setOnClickListener(v -> loadNativeAd());
        mShowButton.setOnClickListener(v -> showNativeAd());
        findViewById(R.id.btn_destroy).setOnClickListener(v -> destroyCurrentAd());
    }

    /** Create the page-level loader once. Set the AdChoices corner and the listener BEFORE loadAd(). */
    private void createLoader() {
        mLoader = new MediationNativeAdLoader(this, SampleAdConfig.NATIVE_AD_UNIT_ID);
        // AdChoices is overlaid on this corner of the ad view. setAdChoicesView(ViewGroup) is optional and
        // takes priority over the placement when declared, but AdMob only honors setAdChoicesPlacement.
        mLoader.setAdChoicesPlacement(MediationNativeAdLoader.AD_CHOICES_TOP_RIGHT);
        mLoader.setListener(new MediationNativeAdListener() {
            @Override
            public void onAdLoaded(@NonNull MediationAd mediationAd) {
                // getNativeAd() may be null, always check it.
                MediationNativeAd ad = mediationAd.getNativeAd();
                mLoadButton.setEnabled(true);
                if (ad == null) {
                    appendLog("Ad loaded without a native handle");
                    return;
                }
                mNativeAd = ad;
                appendLog("Ad loaded: " + ad.getTitle());
                runOnUiThread(() -> mShowButton.setEnabled(true));
            }

            @Override
            public void onAdDisplayed(@NonNull MediationAd mediationAd) {
                appendLog("Ad displayed");
            }

            @Override
            public void onAdClicked(@NonNull MediationAd mediationAd) {
                appendLog("Ad clicked");
            }

            @Override
            public void onAdLoadFailed(@NonNull MediationAd mediationAd, @NonNull AdError error) {
                appendLog("Load failed: " + error.errorCode + " - " + error.errorMsg);
                mLoadButton.setEnabled(true);
            }

            // Native ads have no close event (no onAdClosed). onAdShowFailed is called synchronously when
            // binding is rejected (for example the ad was destroyed, or the ADN failed to register the views):
            // clean up and destroy here.
            @Override
            public void onAdShowFailed(@NonNull MediationAd mediationAd, @NonNull AdError error) {
                appendLog("Show failed: " + error.errorCode + " - " + error.errorMsg);
                MediationNativeAd ad = mediationAd.getNativeAd();
                if (ad != null && ad == mNativeAd) {
                    mNativeAd = null;
                    runOnUiThread(() -> mShowButton.setEnabled(false));
                }
                if (ad != null) {
                    ad.destroy();
                }
            }
        });

        // Demonstrates setDevCustomInfo and one-off attribution reporting, same as other ad formats.
        AdSurgeMediationSDK.uploadAttributionInfo("demo_attribution_info");
        mLoader.setDevCustomInfo("demo_custom_info");
        // Demonstrates setCustomExtras (v1.9.0+): pass a JSON object string through to the ADN Adapter.
        // Set it before loadAd(); changes made after a load has started only affect the next load.
        mLoader.setCustomExtras("{\"demo_key\":\"demo_value\"}");
    }

    private void loadNativeAd() {
        // Reuse the same loader: only the previous ad is destroyed.
        destroyCurrentAd();
        // Disable Load until onAdLoaded / onAdLoadFailed, so two requests never overlap.
        mLoadButton.setEnabled(false);
        appendLog("Loading native ad...");
        mLoader.loadAd();
    }

    /** Bind first, attach only after binding succeeded. */
    private void showNativeAd() {
        MediationNativeAd ad = mNativeAd;
        if (ad == null) {
            appendLog("Load an ad first");
            return;
        }
        // The host is responsible for the validity check: the SDK only provides isValid() and does not
        // reject an expired or already-shown ad during binding.
        if (!ad.isValid()) {
            appendLog("Ad not ready, call loadAd() again");
            return;
        }
        mShowButton.setEnabled(false);
        mContainer.removeAllViews();

        MediationNativeAdView adView;
        if (mBinderRadio.isChecked()) {
            adView = buildBinderAdView(ad);
            // Assisted style: render = fill text and icon assets from the binder + setNativeAd.
            mLoader.render(adView, ad);
        } else {
            adView = buildBasicAdView(ad);
            // Basic style: setNativeAd is the only binding entry, call it as the very last step.
            adView.setNativeAd(ad);
        }

        if (mNativeAd != ad) {
            // Binding was rejected and onAdShowFailed already cleaned up: never attach an empty view.
            return;
        }
        // Attaching triggers the impression check, so add the view only after binding succeeded.
        mContainer.addView(adView);
        appendLog("Ad rendered (" + (mBinderRadio.isChecked() ? "assisted" : "basic") + " style, aspect ratio: "
                + (ad.getMediaContent() == null ? "n/a" : ad.getMediaContent().getAspectRatio()) + ")");
    }

    /** Basic style: fill the host layout from the asset getters and declare the views. */
    private MediationNativeAdView buildBasicAdView(@NonNull MediationNativeAd ad) {
        MediationNativeAdView adView = (MediationNativeAdView) LayoutInflater.from(this)
                .inflate(R.layout.item_native_ad_basic, mContainer, false);

        TextView title = adView.findViewById(R.id.native_title);
        TextView advertiser = adView.findViewById(R.id.native_advertiser);
        TextView body = adView.findViewById(R.id.native_body);
        TextView starRating = adView.findViewById(R.id.native_star_rating);
        Button cta = adView.findViewById(R.id.native_cta);
        ImageView icon = adView.findViewById(R.id.native_icon);
        MediationMediaView media = adView.findViewById(R.id.native_media);

        // Fill the assets. A null asset means the ADN did not provide it: hide the matching view.
        fillText(title, ad.getTitle());
        fillText(advertiser, ad.getAdvertiser());
        fillText(body, ad.getBody());
        fillText(cta, ad.getCallToAction());
        if (ad.getIcon() != null) {
            icon.setImageDrawable(ad.getIcon());
            icon.setVisibility(View.VISIBLE);
        } else {
            icon.setVisibility(View.GONE);
        }
        fillStarRating(starRating, ad.getStarRating());

        // Declare the asset views (declared views are clickable). Declare a view only when the ADN
        // provided that asset. setNativeAd() is called by the caller.
        adView.setTitleView(title);
        adView.setAdvertiserView(advertiser);
        adView.setBodyView(body);
        if (ad.getCallToAction() != null) {
            adView.setCallToActionView(cta);
        }
        if (ad.getIcon() != null) {
            adView.setIconView(icon);
        }
        adView.setMediaView(media);
        if (ad.getStarRating() != null) {
            adView.setStarRatingView(starRating);
        }
        return adView;
    }

    /** Assisted style: the view is built from a binder, the SDK fills the text and icon assets in render(). */
    private MediationNativeAdView buildBinderAdView(@NonNull MediationNativeAd ad) {
        MediationNativeAdViewBinder binder = new MediationNativeAdViewBinder.Builder(R.layout.item_native_ad_binder)
                .setTitleTextViewId(R.id.binder_title)
                .setBodyTextViewId(R.id.binder_body)
                .setAdvertiserTextViewId(R.id.binder_advertiser)
                .setIconImageViewId(R.id.binder_icon)
                .setCallToActionButtonId(R.id.binder_cta)
                // The SDK only declares the star rating view and toggles its visibility, it does not fill the value.
                .setStarRatingContentViewGroupId(R.id.binder_star_rating)
                // The media container must be a ViewGroup, MediationMediaView is recommended.
                .setMediaContentViewGroupId(R.id.binder_media)
                .build();
        MediationNativeAdView adView = new MediationNativeAdView(binder, this);
        // The host draws the rating itself from getStarRating().
        TextView starRating = adView.findViewById(R.id.binder_star_rating);
        if (starRating != null && ad.getStarRating() != null) {
            starRating.setText(String.format(Locale.US, "\u2605 %.1f", ad.getStarRating()));
        }
        return adView;
    }

    private void fillText(@Nullable TextView view, @Nullable String text) {
        if (view == null) {
            return;
        }
        if (text != null) {
            view.setText(text);
            view.setVisibility(View.VISIBLE);
        } else {
            view.setVisibility(View.GONE);
        }
    }

    private void fillStarRating(@Nullable TextView view, @Nullable Double rating) {
        if (view == null) {
            return;
        }
        if (rating != null) {
            view.setText(String.format(Locale.US, "\u2605 %.1f", rating));
            view.setVisibility(View.VISIBLE);
        } else {
            view.setVisibility(View.GONE);
        }
    }

    /** Destroy the current ad only. The loader stays alive and can load again. */
    private void destroyCurrentAd() {
        if (mNativeAd != null) {
            mNativeAd.destroy();
            mNativeAd = null;
        }
        mContainer.removeAllViews();
        mShowButton.setEnabled(false);
    }

    @Override
    protected void onDestroy() {
        destroyCurrentAd();
        // Page-level fallback: destroys any in-flight request and every ad not destroyed yet.
        if (mLoader != null) {
            mLoader.destroy();
            mLoader = null;
        }
        super.onDestroy();
    }

    private void appendLog(String message) {
        Log.d(TAG, message);
        runOnUiThread(() -> mLogText.append(message + "\n"));
    }
}
