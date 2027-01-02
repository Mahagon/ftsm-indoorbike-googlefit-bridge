# Contributing

Thanks for helping. Bug reports, ideas, documentation fixes and code are all
welcome. One of the most useful things you can share is whether your bike works.

By taking part you agree to follow the [code of conduct](CODE_OF_CONDUCT.md).

## Report a problem or an idea

[Open an issue](https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/issues/new/choose) and pick a template. Please search the
existing issues first.

Issues are public, so remove Bluetooth addresses and personal data from logs and
screenshots. Report security problems privately, as described in
[SECURITY.md](SECURITY.md).

## Change the code

For anything larger than a small fix, open an issue first so we can agree on the
approach.

1. Fork the repository and set it up as described in
   [Development](docs/development.md).
2. Create a branch from `main`. If you change the app or its build, name it after
   the next version, such as `0.7.0`, because merging it publishes that version.
   Ask in the issue which version to use. Other changes can use any name.
   A new version also needs an entry in the
   [changelog](docs/releasing.md#write-the-changelog).
3. Keep the pull request to one topic, with small commits that can be reverted
   on their own. Sign your commits; `main` only accepts
   [verified signatures](https://docs.github.com/en/authentication/managing-commit-signature-verification).
4. Write commit messages as
   [conventional commits](https://www.conventionalcommits.org/), such as `feat:`,
   `fix:` or `docs:`. Use the body to explain why.
5. Add or update tests, and run the checks:

   ```shell
   ./gradlew spotlessApply
   ./gradlew spotlessCheck testDebugUnitTest lintDebug
   ```

6. Open the pull request and fill in the template.

Text in the app exists in English and German. If you can't write one of them,
say so in the pull request.

Bluetooth, recording, Health Connect and updates behave differently on real
hardware. Test such changes on a phone if you can, and say what you could not
test.

## License of contributions

By contributing, you agree that your contribution is licensed under the
repository's [GNU General Public License v3.0](LICENSE).
