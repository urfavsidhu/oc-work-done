# Troubleshooting

## Launcher says Java 25 is required

Install a Java 25 runtime and make sure the intended `java.exe` is first on `PATH`. Check `java -version` in a new PowerShell window, then launch again. Java 8, 21, and other versions are not supported by this release profile.

## Port 8080 is occupied

Close the application currently using port 8080. The preview intentionally uses one fixed loopback port so the frontend and API share one origin. If health/tool checks identify an existing OC Work Done instance, the launcher opens it instead of starting a duplicate.

## Browser did not open

Open `http://127.0.0.1:8080` manually after the launcher reports readiness. Keep the launcher running. If the page is unavailable, check whether the launcher reported a Java startup error and review the console output.

## A direct route refresh returns an error

The release profile forwards `/passport-photo` to the React entry point. If this route does not load, verify the JAR was built with `scripts\package-windows.ps1` and that the launcher is using the release profile. Development backend runs do not serve the frontend.

## Face detection or automatic crop is unavailable

This is a known product limitation. Use manual crop. The local face detector is not configured.

## Background removal reports the model is unavailable

The model is optional and is not included in the preview distribution. Install the hash-pinned MODNet model according to `INSTALLATION.md`; the backend also verifies its expected SHA-256 before loading.

## The app stops after closing the launcher

This is expected. The launcher owns the backend process. Press Ctrl+C in its console for the documented clean-shutdown path.

## Security software blocks the JAR

The app is a locally run Java process, not a signed Windows installer. Do not bypass organizational security policy. Check the JAR origin and project checksum/signature supplied by the distributor before running a future release.
