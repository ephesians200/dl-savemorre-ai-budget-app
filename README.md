# DL Savemorre AI Budget App

A personal budgeting app for Android with an AI budget coach, built with Kotlin and Jetpack Compose. It started as a final-year project in Information and Communication Technology at Datalink, Tema, Ghana (2026).

## Features
**Budgeting**
- Sign up and sign in with Supabase Auth
- Budget categories you can create, edit and delete
- Expense logging with date, description, amount and category, and swipe-to-delete
- Savings goals with progress tracking and deposits
- Multi-currency support (GHS, USD, EUR, GBP, NGN)
- Notifications and report export

**AI features (Groq)**
- **AI Budget Coach:** a chat that knows your real budget and spending
- **Smart expense parser:** type an expense in plain words and the amount and category are extracted
- **AI spending analysis:** a one-tap monthly report

**Analytics**
- Six-month spending bar chart
- Category breakdown with animated progress bars
- Day-of-week spending pattern and top spending days
- Summary cards for spent, daily average, projected spending and savings rate

## How it is built
| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose and Material 3 |
| Architecture | MVVM with StateFlow |
| Database and auth | Supabase (PostgreSQL) |
| AI | Groq API (Llama 3.3 70B) |
| HTTP | Ktor |
| Charts | Vico |
| Navigation | Navigation Compose |

```
app/src/main/java/com/datalink/savemorre
├── MainActivity.kt, SaveMorreApp.kt
├── data/         api (Supabase, Groq clients), models, repository, preferences
├── navigation/
├── notifications/, export/
└── ui/           theme, components, screens (auth, dashboard, expenses, savings, analytics, AI coach)
```

## Set it up with your own keys
The app needs its own Supabase project and Groq key. No keys are stored in this repository.

1. Copy `local.properties.example` to `local.properties` in the project root (this file is ignored by Git).
2. Fill in your own values:
   ```properties
   SUPABASE_URL=https://YOUR-PROJECT.supabase.co
   SUPABASE_ANON_KEY=your-supabase-anon-key
   GROQ_API_KEY=your-groq-api-key
   ```
3. Create the database tables in your Supabase project (the schema is not part of this repository).
4. Open the folder in Android Studio (JDK 17), let Gradle sync, and run on a device or emulator with Android 8.0 (API 26) or newer.

Keys placed in an app can be extracted from the built APK, so for a public release the Groq calls should go through your own server.

## Author
**Prince Oppong**, software and web developer and tech educator.
[Portfolio](https://princeoppong.safeoddsfootballtips.com/) · [LinkedIn](https://www.linkedin.com/in/ohenebaoppong/)
