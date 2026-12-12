# MrNothing Wallet for Android (read-only preview)

An Android balance viewer for public EVM addresses. It does not hold recovery phrases or private keys, sign payments, swap assets, or ask for a wallet connection. A failed balance lookup is displayed separately from a verified zero.

This is the 0.5.0 QA source candidate, derived from the 0.3 Android preview. It is not a store release. Compilation and host tests passed; a real Android device launch has not passed yet. The historical Android binaries are not built from this snapshot. This snapshot does not include iOS.

## Build locally

Install a JDK (17 or newer), Android SDK platform 35, and Android build tools 35.0.0. Set ANDROID_SDK_ROOT, then run:

    bash build-android.sh

The script writes an **unsigned** APK. Test it only after signing it with your own local development certificate using the Android SDK. Keep signing credentials outside the repository. Never reuse a preview or shared key.

## Host tests

    bash test-host.sh

Tests cover malformed results, RPC chain mismatches, failover and verified zero. They use local mock servers unless a separate live fixture is selected. Live balance queries send the requested public address to the named RPC provider.

## License

MIT. MrNothing branding does not imply endorsement of redistributed builds.
