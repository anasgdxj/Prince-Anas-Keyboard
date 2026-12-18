# Third-party notices

## Legacy LatinIME native engine (Apache License 2.0)
`modern_app/native/latinime_legacy/upstream/` contains the C++ dictionary/correction engine from
the Android Open Source Project LatinIME input method (Copyright (C) 2008-2011 The Android Open
Source Project), obtained from https://github.com/phuang/LatinIME at commit
`ea575f0e110d829f479805b8aa4b117dc4e349e2`. It is licensed under the Apache License 2.0
(`LICENSES/Apache-2.0.txt`).

Files modified by Prince Anas Keyboard are marked with `PRINCE PATCH` comments:
- `src/unigram_dictionary.cpp`: bounds fixes found with AddressSanitizer (input over-read in
  `testCharGroupForContinuedLikeness`; one-element stack under-allocation in
  `getSplitTwoWordsSuggestion`).
- `modern_app/native/latinime_legacy/source/` JNI adapters: 64-bit-safe handle registry, class path
  adaptation, and error-path cleanup.

## Original application
Keyboard layouts, dictionaries, themes and Smali code come from the original application that
Prince Anas Keyboard is derived from. Rights in those assets remain with their original authors;
publisher notices present in the original application are preserved until their basis has been
reviewed. The Prince Anas branding (name, gold "A" on navy icon) is the work of the project owner.
