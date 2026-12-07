Minimal stand-ins for the Paper 1.21.1 API types that UnderholdPlugin uses, so the plugin
can be compile-checked offline (dev/run_tests.sh). Signatures follow the Paper API as used;
they are NOT the real API. The real compile check is the Gradle build (dev/release.sh, CI).
When UnderholdPlugin uses a new API member, add it here with the real signature.
