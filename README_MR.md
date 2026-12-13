# ULTRON PRIME — Android APK Starter

हा प्रकल्प फक्त Android फोनवरून वापरता येईल अशा ULTRON PRIME ॲपचा सुरुवातीचा source project आहे.

## महत्त्वाचे
- या ZIP मध्ये तयार APK नाही. APK GitHub Actions च्या cloud build मधून तयार होईल.
- APK build करण्यासाठी Android Studio/PC लागत नाही; मात्र GitHub खाते आणि repository तयार करण्यासाठी मोबाईल browser वापरावा लागेल.
- AI साठी स्वतंत्र backend deploy करणे आवश्यक आहे. Gemini/OpenAI API keys APK मध्ये ठेवू नका.
- Hybrid backend: Gemini प्रथम; उपलब्ध नसल्यास OpenAI-compatible provider fallback. API keys server environment variables मध्ये ठेवा.

## मोबाईलवरून APK बनवण्याची पद्धत

1. ZIP extract न करता GitHub वर नवीन repository तयार करा: `ultron-prime`.
2. या ZIP मधील सर्व फाइल्स repository च्या root मध्ये upload करा.
3. GitHub repository मध्ये **Actions** उघडा आणि workflow run करा (`Build Android APK`).
4. Build पूर्ण झाल्यावर workflow run च्या **Artifacts** विभागातून `ultron-prime-debug-apk` डाउनलोड करा.
5. ZIP मधून `app-debug.apk` काढून Android मध्ये install करा. फोनने विचारल्यास browser/files app साठी "Install unknown apps" परवानगी द्या.
6. AI chat वापरण्यापूर्वी backend deploy करून HTTPS URL मिळवा. ॲपमधील Server URL मध्ये तो URL द्या.

## Backend चालवणे / deploy करणे
`backend/` मधील FastAPI service deploy करा. Environment variables:
- `GEMINI_API_KEY` — Gemini API key
- `OPENAI_API_KEY` — optional OpenAI-compatible provider key
- `OPENAI_BASE_URL` — optional; उदा. OpenAI-compatible API base URL
- `OPENAI_MODEL` — optional; default `gpt-4o-mini`
- `APP_AUTH_TOKEN` — optional bearer token shared with app (production मध्ये अनिवार्य ठेवा)

सुरुवातीला backend `APP_AUTH_TOKEN` नसतानाही dev mode मध्ये चालतो. सार्वजनिक deployment साठी strong token सेट करणे अनिवार्य आहे. API keys कधीही Android app मध्ये किंवा GitHub repository मध्ये commit करू नका.

## सध्याच्या आवृत्तीतील सुविधा
- Android native Kotlin + Jetpack Compose UI
- Marathi/English text chat
- Android speech recognition (फोनचे speech service उपलब्ध असल्यास)
- Android Text-to-Speech
- फोटो निवडण्याची मूलभूत UI पुढील टप्प्यासाठी राखीव
- Gemini → OpenAI-compatible fallback असलेला backend
- GitHub Actions cloud APK build

## मर्यादा
ही पहिली MVP starter आवृत्ती आहे. Camera vision, local encrypted memory, notifications, wake-word आणि advanced tools अद्याप जोडलेले नाहीत. Chat history सध्या app session मध्ये आहे; कायमस्वरूपी memory पुढील टप्प्यात जोडू.
