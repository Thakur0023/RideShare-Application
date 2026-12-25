# Android cloud build

Run gradlew.bat assembleDebug testDebugUnitTest on Windows. The default build connects to https://rideshare-api-production-66bca3d7.up.railway.app and only accepts HTTPS. The app checks /api/health when opened and retries while the host starts. Live trip updates use WSS. Keep the app in the foreground during tracking. Use a separate rider and driver account. The cloud database is independent of the local demo.

To target another host, set -PbackendUrl=https://your-domain.example when building. To run the local demo, build with -PlocalDemo=true and use the emulator host alias or set up adb reverse tcp:8080 tcp:8080 for a USB phone.
