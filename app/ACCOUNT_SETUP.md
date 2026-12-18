# Connect Google account sign-in

Guest features do not require OAuth. The Android app uses **Sign in with Google through Credential Manager**. It never asks for a Google password, service-account key, client secret, or keystore.

1. In Google Cloud Console, select one project, set up the OAuth consent screen and its audience. If in testing, add only consenting testers.
2. Create an **Android OAuth client** for package `in.edu.jdsgcollege.bokakhat` and the **SHA-1 fingerprint of the certificate that actually signs the installed APK**. Run `gradle :app:signingReport` from `app/` to identify your local debug or release certificate. For Play distributions use the Play Console **app signing** SHA-1, not the upload key. Register separate Android clients for different signing certificates as needed. A CI debug build may not use your local debug key; use a stable, authorized test signer for device testing. Do not upload the keystore or commit any private keys.
3. In the **same project**, create a **Web application OAuth client**. Its public client ID, not the Android client ID, is the audience requested by the Android app and verified by the companion Worker.
4. Build the Android app with `JDSG_API_BASE_URL=https://<your-worker-host>` (HTTPS origin only) and `WEB_CLIENT_ID=<your-web-client-id>.apps.googleusercontent.com` as environment variables or entries in `app/local.properties`. Do not ship placeholders. Set the Worker variable `GOOGLE_CLIENT_ID` to this exact web client ID as described in [the Worker setup](../worker/README.md). Neither value authorizes the app to act as college staff.
5. Verify a configured build on a Google Play Services device: sign in, cancel the picker, retry, save a synthetic display name, relaunch, sign out, and confirm private details disappear. Use a separate consenting test account if testing deletion. A build with the sign-in config missing must continue to work as a guest and must not launch the picker.

A fresh nonce from the Worker is supplied to both the Google picker and the token exchange. The app accepts only an unexpired server session. It stores the opaque session in Android Keystore-backed AES-GCM protected storage bound to this server and OAuth project. Profile fields and images are not stored in preferences. A request for teacher status is not verification. Sign-out always drops local access; a network failure is explicitly shown if server revocation cannot be confirmed.

No production Google project, signing certificate, deployment or live login is created or tested by these instructions.

Official references: [Credential Manager Sign in with Google](https://developer.android.com/identity/sign-in/credential-manager-siwg-implementation) and [Android client authentication / SHA-1](https://developers.google.com/android/guides/client-auth).
