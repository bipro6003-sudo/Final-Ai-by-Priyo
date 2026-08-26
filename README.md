# PRIYO_CODEX

This is a complete Android source project with:
- PRIYO_CODEX branding
- Animated logo splash on launch
- "WELCOME TO PRIYO_CODEX" welcome screen
- Keyboard-safe chat composer (`adjustResize`)
- Text chat through a backend endpoint
- Speech-to-text voice input
- Long-press assistant replies for text-to-speech
- Backend server using Gemini through `GEMINI_API_KEY`
- GitHub Actions APK build

## Important
Do not put a Gemini API key inside the Android app. Keep it on the backend as `GEMINI_API_KEY`.

Before building, replace `BuildConfig.BACKEND_URL` in `app/build.gradle.kts` with your deployed HTTPS backend URL.

The backend model defaults to `gemini-2.5-flash`; set `GEMINI_MODEL` if your account supports another Gemini model. Do not hard-code a model name that your API account does not provide.
