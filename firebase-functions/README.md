# Firebase Functions (AI Enhance endpoint)

This folder contains a minimal Firebase Cloud Functions setup to provide an HTTP endpoint for the Android app's **AI Enhance** feature.

## What it does

- Exposes `aiEnhance` as an HTTPS function
- Accepts `multipart/form-data` with a file field named `image`
- Returns enhanced image bytes as `image/jpeg`
- Requires Firebase **App Check** token via `X-Firebase-AppCheck` header (emulator bypasses this)

> Note: The current implementation is a **placeholder** enhancement pipeline using `sharp` (brightness/saturation/sharpen).
> You can later replace it with a real AI provider call (Vertex AI / external API) while keeping the same request/response contract.

## Prerequisites

- Firebase project created (Firebase Console)
- Billing may be required depending on region/usage
- Firebase CLI installed: `npm i -g firebase-tools`

## Setup

1) Copy `.firebaserc.example` to `.firebaserc` and set your project id.

2) Login and select project:

- `firebase login`
- `firebase use`

3) Install dependencies and deploy:

- `cd functions`
- `npm i`
- `npm run deploy`

## App Check (required)

This endpoint verifies the `X-Firebase-AppCheck` header.

- In Firebase Console, enable **App Check** for your Android app.
- For local/debug builds, use the **Debug** provider and register the debug token in the App Check section.
- For release builds, the app uses **Play Integrity**.

## Function URL

After deploy, Firebase CLI prints the URL for `aiEnhance`.
Set that URL into Remote Config `ai_enhance_endpoint` and set `ai_enhance_enabled=true`.

## Quick test

```bash
curl -X POST \
  -F "image=@/path/to/photo.jpg" \
  "https://<region>-<project-id>.cloudfunctions.net/aiEnhance" \
  --output out.jpg
```
