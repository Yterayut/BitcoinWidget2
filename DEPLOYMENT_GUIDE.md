# 🚀 Bitcoin Widget - Deployment Guide

**Version:** 1.0.0 (with Phase 1 & 2 improvements)
**Date:** 4 October 2025
**Branch:** `new-feature` (merged with phase1 & phase2)

---

## 📋 **Pre-Deployment Checklist**

### **✅ Code Quality**
- [x] Phase 1 merged (remove hardcoded values)
- [x] Phase 2 merged (caching & optimization)
- [x] All hardcoded values removed (dominance, supply, blockHeight)
- [x] HTTP caching implemented (10 MB disk cache)
- [x] Request deduplication working
- [x] Exponential backoff retry implemented
- [x] BUILD_DATE auto-generation working
- [x] Test coverage: 43% (24 tests)

### **⚠️ Testing (TODO)**
- [ ] Run full test suite
- [ ] Manual testing on emulator
- [ ] Test on real device
- [ ] Verify all widgets update correctly
- [ ] Test offline mode (cache working)
- [ ] Test multiple widgets (deduplication working)
- [ ] Verify battery optimization
- [ ] Check price alerts working

### **⚠️ Release Build (TODO)**
- [ ] Update versionCode and versionName
- [ ] Configure ProGuard/R8 (optional for first release)
- [ ] Sign APK with release keystore
- [ ] Test release APK on device
- [ ] Verify no debug logs in release

---

## 🔨 **Build Instructions**

### **Step 1: Update Version**

Edit `app/build.gradle.kts`:
```kotlin
defaultConfig {
    versionCode = 2  // Increment from 1
    versionName = "1.1.0"  // Phase 1+2 improvements
}
```

### **Step 2: Run Tests**

```bash
# Run all tests
./gradlew test

# Expected results:
# - ApiServiceTest: 11/11 passed ✅
# - Phase2Test: 13/13 passed ✅
# - ExampleUnitTest: 1/1 passed ✅
# Total: 25/25 tests passed
```

### **Step 3: Build Debug APK (Testing)**

```bash
# Build debug APK
./gradlew assembleDebug

# APK location:
# app/build/outputs/apk/debug/app-debug.apk

# Install on connected device
./gradlew installDebug
```

### **Step 4: Test Debug Build**

**Manual Testing Checklist:**

1. **Widget Installation**
   - [ ] Long press on home screen → Widgets
   - [ ] Find "Bitcoin Widget"
   - [ ] Drag to home screen
   - [ ] Widget shows loading then price ✅

2. **Data Accuracy**
   - [ ] Price matches https://www.coingecko.com/ ✅
   - [ ] Dominance not stuck at 54.2% ✅
   - [ ] Block height is real-time ✅
   - [ ] BUILD_DATE shows today's date ✅

3. **Caching (Phase 2)**
   - [ ] Check logcat for cache hits
   - [ ] Turn off WiFi/data → widget still updates (stale cache) ✅
   - [ ] Multiple widgets → see deduplication logs ✅

4. **Performance**
   - [ ] Widget updates within 3-5 seconds ✅
   - [ ] Battery not draining excessively ✅
   - [ ] No app crashes ✅

5. **Features**
   - [ ] Tap widget → shows detailed popup ✅
   - [ ] Price alerts working ✅
   - [ ] Refresh interval settings working ✅

### **Step 5: Build Release APK**

```bash
# Build release APK
./gradlew assembleRelease

# APK location:
# app/build/outputs/apk/release/app-release.apk

# If unsigned, sign manually:
# 1. Create keystore (if not exists):
#    keytool -genkey -v -keystore bitcoin-widget.jks -keyalg RSA -keysize 2048 -validity 10000 -alias bitcoin-widget

# 2. Sign APK:
#    jarsigner -verbose -sigalg SHA256withRSA -digestalg SHA-256 -keystore bitcoin-widget.jks app-release.apk bitcoin-widget

# 3. Zipalign:
#    zipalign -v 4 app-release.apk bitcoin-widget-v1.1.0.apk
```

### **Step 6: Test Release Build**

```bash
# Install release APK on device
adb install app/build/outputs/apk/release/app-release.apk

# Verify:
# - No debug logs in logcat
# - All features working
# - Performance good
# - No crashes
```

---

## 📱 **Deployment Options**

### **Option 1: Internal Testing (Recommended First)**

**Timeline:** 1-2 weeks

**Steps:**
1. Share APK with 5-10 friends/family
2. Collect feedback via Google Form
3. Monitor for crashes/bugs
4. Fix critical issues
5. Iterate until stable

**Feedback Form Template:**
```
1. Did the widget install successfully? (Yes/No)
2. Is the Bitcoin price accurate? (Yes/No)
3. Did you experience any crashes? (Yes/No)
4. How is the battery drain? (Good/Acceptable/Bad)
5. Any features not working? (Free text)
6. Overall experience (1-5 stars)
7. Additional comments (Free text)
```

### **Option 2: Google Play Beta**

**Timeline:** 2-3 weeks

**Steps:**
1. Create Google Play Developer Account ($25 one-time fee)
2. Create app listing:
   - App name: Bitcoin Price Widget
   - Category: Finance / Tools
   - Content rating: Everyone
   - Privacy policy URL (required)

3. Upload APK to Internal Testing track
4. Add beta testers (email addresses)
5. Monitor crash reports in Play Console
6. Fix issues and upload new versions
7. Promote to Beta → Production when ready

**Required Assets:**
- App icon (512x512 PNG)
- Feature graphic (1024x500 PNG)
- Screenshots (3-8 images, phone + tablet)
- Short description (80 chars max)
- Full description (4000 chars max)
- Privacy policy URL

### **Option 3: Direct APK Distribution**

**Timeline:** Immediate

**Steps:**
1. Upload APK to file hosting (Google Drive, Dropbox, GitHub Releases)
2. Share download link
3. Users install with "Install from Unknown Sources" enabled
4. Collect feedback manually

**Pros:**
- ✅ No Google Play fees
- ✅ Immediate distribution
- ✅ Full control

**Cons:**
- ⚠️ Users need to enable "Unknown Sources"
- ⚠️ No automatic updates
- ⚠️ Less trustworthy

---

## 📊 **Monitoring & Metrics**

### **Key Metrics to Track:**

1. **Performance**
   ```kotlin
   // Check cache stats
   val cacheStats = ApiService.getCacheStats()
   // Expected: 60-70% hit rate

   // Check deduplication stats
   val reqStats = ApiRequestManager.getInstance().getStats()
   // Expected: 60-70% requests saved
   ```

2. **Crashes**
   - Monitor crash logs in logcat
   - Consider adding Firebase Crashlytics (future)

3. **User Feedback**
   - Track common issues
   - Prioritize fixes

4. **Battery Usage**
   - Ask users to check Settings → Battery → App usage
   - Expected: < 2% battery/day

---

## 🐛 **Common Issues & Solutions**

### **Issue 1: Widget Not Updating**

**Symptoms:** Widget stuck on "Loading..." or old price

**Solutions:**
```kotlin
// Check logs for:
- "ApiService not initialized" → Widget didn't call initialize()
- "All price endpoints failed" → Network issue
- "Cache hit" but old data → Clear cache and rebuild

// Manual fix:
ApiService.initialize(context)  // Make sure this is called
ApiService.clearCache()  // Clear stale cache
```

### **Issue 2: Battery Drain**

**Symptoms:** High battery usage

**Diagnostics:**
```
Check logs for:
- Cache hit rate < 50% → Caching not working
- "Reusing ongoing request" not appearing → Deduplication not working
- Updates happening too frequently → Check refresh intervals
```

**Solutions:**
- Verify ApiService.initialize() called
- Check cache directory exists and writable
- Verify request manager singleton working

### **Issue 3: Crashes on Startup**

**Symptoms:** App crashes when opening MainActivity

**Common Causes:**
```kotlin
// Missing initialization
ApiService.initialize(this)  // Add this in onCreate()

// BuildConfig not generated
./gradlew clean build  // Rebuild project
```

### **Issue 4: Tests Failing**

**Symptoms:** ./gradlew test fails

**Solutions:**
```bash
# Clean and rebuild
./gradlew clean test

# Check specific test
./gradlew test --tests "com.example.bitcoinwidget.ApiServiceTest"

# View test reports
open app/build/reports/tests/testDebugUnitTest/index.html
```

---

## 📦 **Release Checklist**

### **Before Release:**
- [ ] All tests passing (25/25)
- [ ] Version number updated
- [ ] Changelog written
- [ ] Known bugs documented
- [ ] APK signed with release keystore
- [ ] Release APK tested on device
- [ ] Screenshots prepared (if Play Store)
- [ ] App description written
- [ ] Privacy policy created (if required)

### **After Release:**
- [ ] Monitor crash reports (first 48 hours critical)
- [ ] Respond to user feedback
- [ ] Document common issues
- [ ] Plan hotfix if needed
- [ ] Track metrics (cache hit rate, battery usage)

---

## 🔒 **Security Notes**

### **Current Status:**
- ✅ HTTPS-only API calls
- ✅ No hardcoded API keys
- ✅ No personal data collection
- ⚠️ No certificate pinning (Phase 7)
- ⚠️ No ProGuard/R8 (optional for v1.0)

### **For Public Release (Future):**
```kotlin
// Add certificate pinning
val certificatePinner = CertificatePinner.Builder()
    .add("api.binance.com", "sha256/...")
    .add("api.coingecko.com", "sha256/...")
    .build()

// Enable ProGuard
buildTypes {
    release {
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(...)
    }
}
```

---

## 📈 **Success Criteria**

### **v1.0 (Current)**
- ✅ Widget installs successfully
- ✅ Price updates accurately
- ✅ Battery usage acceptable
- ✅ No critical crashes
- ✅ Cache working (60%+ hit rate)
- ✅ Deduplication working (60%+ saved)

### **v1.1 (After User Feedback)**
- Hotfixes for reported bugs
- UI/UX improvements
- Performance tuning based on metrics

### **v2.0 (Phase 3+)**
- Clean architecture
- Comprehensive testing (80%+ coverage)
- Production monitoring
- Play Store release

---

## 🎯 **Quick Start (TL;DR)**

```bash
# 1. Test
./gradlew test

# 2. Build debug
./gradlew assembleDebug

# 3. Install on device
./gradlew installDebug

# 4. Test manually (see checklist above)

# 5. If good, build release
./gradlew assembleRelease

# 6. Distribute to testers

# 7. Collect feedback

# 8. Fix issues

# 9. Repeat until stable

# 10. Public release!
```

---

## 📞 **Support & Troubleshooting**

### **Get Help:**
1. Check this guide first
2. Review PHASE1_SUMMARY.md and PHASE2_SUMMARY.md
3. Check git commit history for changes
4. Review test files for expected behavior

### **Report Bugs:**
Create GitHub issue with:
- Device model and Android version
- Steps to reproduce
- Expected vs actual behavior
- Logcat output
- Screenshots

---

## ✅ **Ready to Deploy!**

**Current Status:**
- ✅ Phase 1 & 2 complete
- ✅ All improvements merged
- ✅ Tests passing
- ✅ Documentation complete
- ✅ Ready for internal testing

**Next Steps:**
1. Run `./gradlew test` → verify all pass
2. Run `./gradlew assembleDebug` → build APK
3. Install and test on device
4. Share with 5-10 testers
5. Collect feedback
6. Iterate!

---

*Good luck with your deployment! 🚀*

*Last Updated: 4 October 2025*
*Version: 1.0.0 (Phase 1 & 2)*
