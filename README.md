\# MedNotify – Offline Medication Reminder



MedNotify is an offline Android application that helps users manage medication schedules through timely notifications, voice reminders and snooze functionality.



Built using Java and SQLite, the application stores medication details locally without requiring an internet connection for core reminder functionality.



\## Features



\- Add and edit medication reminders

\- Schedule medication alerts

\- Voice reminders using Text-to-Speech (TTS)

\- Notifications with Taken and Snooze actions

\- Ten-minute snooze functionality

\- Local data storage using SQLite

\- Alarm rescheduling after device reboot



\## Technology Stack



| Technology | Purpose |

|------------|---------|

| Java | Application logic |

| XML | User interface |

| SQLite | Local database |

| AlarmManager | Reminder scheduling |

| Text-to-Speech | Voice reminders |

| Android Notifications | Medication alerts |

| Gradle | Build automation |



\## Project Structure



```text

mednotify/

├── app/

│   ├── src/main/

│   │   ├── java/com/example/mednotify/

│   │   │   ├── MainActivity.java

│   │   │   ├── AddMedicationActivity.java

│   │   │   ├── AlarmReceiver.java

│   │   │   ├── BootReceiver.java

│   │   │   ├── DatabaseHelper.java

│   │   │   ├── Medicine.java

│   │   │   └── MedicineAdapter.java

│   │   ├── res/

│   │   └── AndroidManifest.xml

│   └── build.gradle

├── gradle/

│   └── wrapper/

├── build.gradle

├── gradle.properties

├── gradlew

├── gradlew.bat

├── settings.gradle

├── .gitignore

└── README.md

```



\## Getting Started



\### Prerequisites



\- Android Studio

\- Java Development Kit (JDK) 17

\- Android SDK 34

\- Android device or emulator running Android 7.0 (API 24) or later



\### Installation



1\. Clone the repository.



```bash

git clone https://github.com/CodeSiren1/mednotify.git

```



2\. Open the project in Android Studio.



3\. Allow Gradle to sync and download dependencies.



4\. Connect an Android device or start an emulator.



5\. Run the application.



6\. Enable notification and exact alarm permissions where required.



\## How It Works



1\. The user enters medication details and selects a reminder time.

2\. Medication information is stored locally using SQLite.

3\. AlarmManager schedules the reminder.

4\. At the scheduled time, the application triggers a notification and voice reminder.

5\. The user can acknowledge the reminder or snooze it for ten minutes.



\## Current Limitations



\- Medication data is stored locally on the device.

\- Cloud backup and cross-device synchronisation are not implemented.

\- Reminder delivery depends on Android permissions and device battery optimisation settings.

\- Voice reminders depend on the availability of a compatible Text-to-Speech engine.



\## Future Improvements



\- Medication adherence tracking

\- Recurring medication schedules

\- Multilingual voice reminders

\- Medication history and analytics

\- Customisable snooze intervals



\## Disclaimer



MedNotify is an educational project and should not be relied upon as the sole method of managing medication schedules.



\## Author



S K Shreedharsha



\[GitHub](https://github.com/CodeSiren1) | \[LinkedIn](https://www.linkedin.com/in/shreedharsha-sk/)

