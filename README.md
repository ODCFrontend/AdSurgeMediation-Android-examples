# AdSurgeMediation Android Sample (Java)

An official sample project for developers, demonstrating how to integrate the AdSurgeMediation SDK (formerly known as TAN, Serafino) and call its ad formats.

## Features

- SDK initialization (`MainActivity`)
- Privacy compliance configuration (COPPA / CCPA / GDPR, on `MainActivity`)
- Rewarded video (`RewardedAdActivity`), including Server-Side Verification (SSV) params
- Interstitial (`InterstitialAdActivity`)
- Banner (320x50) / MREC (300x250) with runtime format switch (`BannerAdActivity`)
- Native (`NativeAdActivity`, v1.9.0+): basic style (fill assets and declare views yourself) and assisted style (`MediationNativeAdViewBinder` + `loader.render()`, the SDK fills text and icon assets)
- Developer custom info reporting (`setDevCustomInfo`) and attribution info reporting
  (`AdSurgeMediationSDK.uploadAttributionInfo`) on every ad format
- Custom parameter pass-through to ADN Adapters (`setCustomExtras`, v1.9.0+) on rewarded, interstitial, banner and native
- Integrated with AdMob as a sample ADN

## Project Structure

```text
app/src/main/java/com/adsurge/mediation/sample/
├── SampleAdConfig.java             App ID and ad unit ID configuration
├── MainActivity.java               Home screen: SDK initialization + privacy settings
├── WindowInsetsUtils.java          Keeps page content below the status bar and the action bar
└── ads/                            Ad format sample Activities
    ├── RewardedAdActivity.java
    ├── InterstitialAdActivity.java
    ├── BannerAdActivity.java
    └── NativeAdActivity.java
```

## Dependency Setup

AdSurgeMediation artifacts are hosted on GitHub Packages. You need a GitHub account with read access to the repository plus a Personal Access Token.
You can obtain these from the platform: https://www.adsurge.com/mediation/sdk_download

## Configure Ad Parameters

Fill in your own App ID and ad unit IDs (obtained from the AdSurgeMediation dashboard) in `SampleAdConfig.java`:

```java
public static final String APP_ID = "...";
public static final String REWARDED_AD_UNIT_ID = "...";
public static final String INTERSTITIAL_AD_UNIT_ID = "...";
public static final String BANNER_AD_UNIT_ID = "...";
public static final String MREC_AD_UNIT_ID = "...";
public static final String NATIVE_AD_UNIT_ID = "...";
```

## Native Ads (v1.9.0+)

`NativeAdActivity` loads an ad first and then shows it with one of the two integration styles.

- Create one `MediationNativeAdLoader` per page and reuse it: `loadAd()` can be called on the same loader multiple times.
- Set the listener and `setAdChoicesPlacement` on the loader before calling `loadAd()`.
- In `onAdLoaded`, get the assets with `mediationAd.getNativeAd()` (it can be `null`, always check it).
- Basic style: fill your own views from the asset getters (including the star rating from `getStarRating()`), declare them with `setXxxView`, then call `setNativeAd()` as the last step.
- Assisted style: build a `MediationNativeAdViewBinder`, create `new MediationNativeAdView(binder, context)` and call `loader.render(adView, ad)`. The SDK only fills the text and icon assets; for the star rating it only declares the view and toggles its visibility, so set the value yourself from `getStarRating()`. The media container must be a `ViewGroup` (`MediationMediaView` is recommended). `loader.loadAd(adView)` is also available to render automatically once loaded.
- Bind first, attach after: call `setNativeAd()` / `render()` before adding the view to the hierarchy, and only add it if binding succeeded. Check `isValid()` before binding: the SDK only provides this check and does not reject an expired or already-shown ad during binding. If binding is rejected, `onAdShowFailed` is reported synchronously and the sample cleans up and destroys the ad.
- Pass custom parameters to the ADN Adapters with `loader.setCustomExtras(json)` before calling `loadAd()`.
- AdChoices is overlaid on the corner set by `setAdChoicesPlacement`. `setAdChoicesView(ViewGroup)` is optional and takes priority when declared, but AdMob only honors `setAdChoicesPlacement`.
- Native ads have no close event (no `onAdClosed`).
- Destroy each ad with `nativeAd.destroy()` when it is no longer used, and call `loader.destroy()` when the page exits.

## AdMob Adapter Lines (v1.9.0+)

The `admob-adapter` artifact has two version lines distinguished only by version number: `25.x.x.x` (legacy Google Mobile Ads SDK) and `1.x.x.x` (GMA Next-Gen SDK, requires `minSdk` 24 or higher and `compileSdk` 35 or higher). Declare only one of them. This sample keeps the legacy line; its `minSdk` is already 24 so you can switch to the Next-Gen line by changing the version.
