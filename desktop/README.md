# CodeLab on Windows and Linux

Preview 5 adds **Book labs** between Examples and Project labs. Each lab pairs an original explanation and worked table with editable code, sample input, a knowledge check and an optional marking guide. Try the question before opening the guide. The lab choices keep their order if you retry or reopen the lab. Book labs leave your ten-lesson progress unchanged. The page references point to *Principles of Programming* compiled by Rogers Mushabe. The PDF is not included.

Preview 4 adds **Mixed practice** above the lesson list. Each round draws five questions from five topics, shuffles the answer choices and skips the previous round's questions. Close the window and reopen Mixed practice to continue with the same choices, selection and score. Practice does not change course completion or exam grades. Run `node test-practice.cjs` in this directory to check the shared question bank and round selection.

Preview 3 adds [guided lesson stages](LESSON_REVIEW.md) for both tracks. Read the explanation and compare the trace to the starter code. Make a prediction, select Check, then answer the four-choice question. The lesson resumes at the last stage after relaunch. Progress and accuracy count actual answers. The compiler displays elapsed time while it works. Select Stop to cancel.

Open Settings with Ctrl+, to choose an appearance, accent, reading size, motion and button sounds. Sounds start off. Reduced motion follows the system and can also be selected in the app. Restore defaults leaves your coursework and source files intact.

These portable x64 builds are for offline testing. The archive contains the Electron runtime, notices, and this application's assets. It is unsigned. Extract the complete archive and start `CodeLab.exe` on Windows or `./CodeLab` on Linux. Run as a regular user with the Chromium sandbox enabled. Keep the application directory intact.

CodeLab uses the Android curriculum, projects, logo and WebAssembly compiler. The preparation step exports the lessons from Java and adapts the compiler worker to decompress the bundled binaries before integrity verification. Drafts and imported files stay in the current desktop profile. Save copies before switching profiles. Online exams, certificates and account synchronization are outside this preview.

## Build from the repository root

Use Node.js 24, npm, Python 3.12, JDK 17 with java and javac on PATH and a graphical session. The first build needs network access for dependencies and the Electron release archive. To use a predownloaded runtime, set `ELECTRON_ZIP_DIR` to the folder containing the official Electron 45.8.2 x64 ZIP. The packager verifies its SHA-256 before extraction.

```sh
cd desktop
npm ci --ignore-scripts
npm run build
python package.py
node smoke.cjs
```

Use `xvfb-run -a -s "-screen 0 1600x1000x24" node smoke.cjs` for a headless Linux test. Tests open the extracted executable with a temporary profile and write only synthetic fixtures under `build/qa`. The test covers C input, C++ output, diagnostics, draft recovery, Stop and saving a local copy.

The archive and checksum appear in `build/packages`. The optional `--platform linux` and `--platform win32` packaging flags can create archives on another OS. Run the smoke test on the matching OS before accepting a candidate. CI retains passing builds for seven days. Release approval still requires signing, clean-machine tests, and a review of bundled licenses.
