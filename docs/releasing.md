# Releasing

Merging a pull request that changes the app or its build publishes a release.
Nothing has to be tagged by hand.

1. Name the branch after the next version, such as `0.7.0`, without a `v`. CI
   rejects a version that is not higher than the latest release.
2. Describe the version in the [changelog](#write-the-changelog). CI fails
   without an entry.
3. Merge the pull request into `main`.
4. The Auto Release workflow creates the tag, here `v0.7.0`, and starts the
   Release APK workflow.
5. That workflow runs the checks and builds the APK without the signing key.
6. GitHub asks the maintainer to approve the release. Open the run, choose
   **Review deployments**, select `release` and approve it.
7. A separate job signs the APK and publishes it with its SHA-256 checksum on
   GitHub Releases.

Pull requests that change only documentation, tests or workflows can use any
branch name and do not publish anything. Dependabot pull requests don't either.

If the release fails because of a download error, such as "429 Too Many
Requests", open the run on GitHub and choose **Re-run failed jobs**. This should
be rare, because the build tries Google's mirror before Maven Central.

## Write the changelog

The release notes come from `CHANGELOG.md` and `CHANGELOG.de.md`. People read them
in the app before they install an update, in German if their app is in German. If
they skipped versions, the app lists the notes of each.
Add the new version at the top of both files:

```markdown
## 0.14.0

- What people can do now, or what works again.
- What they have to do after the update, if anything.
```

- Write for people who ride, not for developers. Say what changes for them and
  leave out how it was built.
- Put the most important point first. Versions up to 0.13.0 show only the first
  four lines.
- Use one to five points of at most 160 characters, each on one line, without
  links or formatting. Both languages need the same number of points.
- If nothing changes for users, say so in one point.

To check an entry and see the finished notes:

```shell
python .github/scripts/release_notes.py 0.14.0
```

To correct the notes of a published version, change the changelog first. Then run:

```shell
python .github/scripts/release_notes.py 0.13.0 > notes.md
gh release edit v0.13.0 --notes-file notes.md
```

## Renaming the repository

Versions up to 0.11.0 only accept downloads from the old repository name and
cannot update once it changes. Later versions accept any repository of the owner.
Rename it only after a release with that change has been out for a while.

Keep the file name `ftms-bridge-<tag>.apk` and its `.sha256`, even if the app gets
a new name, because installed apps look for exactly these files.

## Signing key

Gradle plugins and other dependencies run during the build, and one of them could
be infected. The build job therefore cannot read the key. Only the signing job
can, and it runs no code from this repository or its dependencies.

The key is stored in a GitHub environment named `release`. It accepts only `v*`
tags and needs the maintainer's approval. It has these secrets:

- `ANDROID_RELEASE_KEYSTORE_BASE64`
- `ANDROID_RELEASE_STORE_PASSWORD`
- `ANDROID_RELEASE_KEY_ALIAS`
- `ANDROID_RELEASE_KEY_PASSWORD`

A fork needs its own key, and its own fingerprint in `CERTIFICATE_SHA256` in
`release.yml`. The signing job stops if the two do not match. Create the key
outside the repository:

```shell
keytool -genkeypair -v -keystore ftms-bridge-release.jks -alias ftms-bridge -keyalg RSA -keysize 4096 -validity 10000
base64 --wrap=0 ftms-bridge-release.jks | wl-copy
```

The second command copies the encoded key to the clipboard on Wayland, ready to
paste into the first secret.

Back up the keystore and its passwords. Without them, no future version can be
installed over an existing one.

## Updating Gradle

The wrapper checks the Gradle download against `distributionSha256Sum` in
`gradle-wrapper.properties`. Change it together with the version, using the
checksum from [gradle.org](https://gradle.org/release-checksums/).
