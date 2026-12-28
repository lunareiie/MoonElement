./gradlew :app:assembleFdroidScInternalRelease
~/Android/Sdk/build-tools/34.0.0/apksigner sign --ks ~/elemoon.jks --out ~/Elemoon.apk app/build/outputs/apk/fdroidScInternal/release/app-fdroid-sc-internal-arm64-v8a-release.apk
gh release create moon-1.2.8 ~/Elemoon.apk -R lunareiie/MoonElement --target deep-violet --title "Elemoon 1.2.8" --notes "Small change"
