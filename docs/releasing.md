# Releasing

Merging a pull request that changes the app or its build publishes a release.
Nothing has to be tagged by hand.

1. Name the branch after the next version, such as `0.7.0`, without a `v`. CI
   rejects a version that is not higher than the latest release.
2. Merge the pull request into `main`.
3. The Auto Release workflow creates the tag, here `v0.7.0`, and starts the
   Release APK workflow.
4. That workflow runs the checks, builds and signs the APK, and publishes it with
   its SHA-256 checksum on GitHub Releases.

Pull requests that change only documentation, tests or workflows can use any
branch name and do not publish anything. Dependabot pull requests don't either.

If the release fails because of a download error, such as "429 Too Many
Requests" from Maven Central, open the run on GitHub and choose **Re-run failed
jobs**.

## Signing key

The workflow reads the key from a protected GitHub environment named `release`
with these secrets:

- `ANDROID_RELEASE_KEYSTORE_BASE64`
- `ANDROID_RELEASE_STORE_PASSWORD`
- `ANDROID_RELEASE_KEY_ALIAS`
- `ANDROID_RELEASE_KEY_PASSWORD`

A fork needs its own key. Create it outside the repository:

```shell
keytool -genkeypair -v -keystore ftms-bridge-release.jks -alias ftms-bridge -keyalg RSA -keysize 4096 -validity 10000
base64 --wrap=0 ftms-bridge-release.jks | wl-copy
```

The second command copies the encoded key to the clipboard on Wayland, ready to
paste into the first secret.

Back up the keystore and its passwords. Without them, no future version can be
installed over an existing one.
