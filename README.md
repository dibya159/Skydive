# Sky setup

## APK banana
1. GitHub par **private** repo banao (signing key is project mein hai).
2. Is folder ki saari files upload karo. `.github/workflows/build.yml` bhi honi chahiye.
3. Actions tab > Build APK > run complete hone par `sky-apk` download karo, unzip karke install karo.

## Phone
- Accessibility ON karo. "Restricted setting" aaye to: App info > ⋮ > Allow restricted settings.
- App mein API base URL, model aur key daalo.
  - OpenAI: https://api.openai.com/v1
  - Gemini: https://generativelanguage.googleapis.com/v1beta/openai

## Firebase (optional)
1. Project + Android app (`com.sky.agent`) banao.
2. Authentication mein **Anonymous** on karo, Firestore banao, `firestore.rules` paste karo.
3. Project ID, App ID, Web API key app mein daalo (Project settings mein milte hain).

## Naya feature (bina app update)
Firestore > `skills` collection > naya document:
- name (string): WhatsApp reply
- instructions (string): WhatsApp kholo, chat search karo, message type karo, phir send dabao.
- enabled (boolean): true

## Naya phone action
Nayi Kotlin file likho, `Tools.kt` mein ek line jodo, `versionCode` badhao, APK dobara banao.
