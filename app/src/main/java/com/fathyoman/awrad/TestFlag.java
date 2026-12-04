package com.fathyoman.awrad;

/** Test-only switches. OFF in every real build; the CI screenshot workflow flips it to true in its own build. */
final class TestFlag {
    static final boolean TEST_HOOKS = false;

    private TestFlag() {
    }
}
