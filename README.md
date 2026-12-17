# MedNotify

**Offline medication reminders for Android · v2.1**

Schedule a reminder once, every day or on selected weekdays. When it appears, choose **Taken**, **Skipped** or **Snooze** directly from the notification. Open **History** to see when a reminder was scheduled and when you responded.

| Schedule | Notification | Activity history |
|:---:|:---:|:---:|
| <img src="screenshots/homepage.webp" height="420" alt="Next alarm and saved daily reminder"> | <img src="screenshots/notification.webp" height="420" alt="Notification with response and snooze buttons"> | <img src="screenshots/activityhistory.webp" height="420" alt="History showing one reminder marked taken"> |

## Set up a reminder

1. Tap **Add reminder** and enter a name and instructions.
2. Choose a time and open **Repeat** to select the days. Tap **Save**.
3. On the schedule screen, choose a snooze interval and optionally enable spoken reminders. Android reads the text as entered using an installed offline voice. Changing the voice does not translate the text.

| New reminder | Repeat days |
|:---:|:---:|
| <img src="screenshots/new-reminder.webp" width="220" alt="Name, instructions, time and repeat settings"> | <img src="screenshots/repeat.webp" width="220" alt="Weekday selection with Daily and Once shortcuts"> |

## Read the history

Search by medicine name or review the last 7 days, 30 days or all time. Use **Log a past dose** to record a previous dose manually.

The percentage shows how often you chose **Taken** among reminders you answered. For example, three taken and one skipped gives 75%. Unanswered alerts, snoozes and manual entries do not affect that percentage. All responses are self-reported.

## Build and run

Use Android Studio with JDK 17, Android SDK 34 and a phone or emulator running Android 7.0 (API 24) or later.

```bash
git clone https://github.com/CodeSiren1/mednotify.git
cd mednotify
```

Open the cloned folder in Android Studio, let Gradle sync, select a device and click **Run**. The first build may need internet access to download dependencies.

Allow notifications and enable **Alarms & reminders** for precise scheduling where available. Without exact alarm access, delivery may be delayed. Device battery settings can also affect timing.

To test, schedule a sample reminder a few minutes ahead. Tap **Taken** when it appears and check that History shows both the alert and your response.

## Implementation

| Java class | Responsibility |
|---|---|
| MainActivity | Schedule, reminder editor and history screens |
| Store | Local SQLite storage for reminders and activity |
| Timing | Next scheduled occurrence |
| AlarmReceiver | Notifications, spoken alerts and reminder actions |
| BootReceiver | Rescheduling after a device restart |

The application ID is `com.example.mednotify.preview`. Schedules and history are local to this installation. MedNotify has no cloud sync. Spoken reminders can reveal names and instructions to people nearby.

## About

MedNotify is an educational project. The screenshots illustrate app features and provide no dosing guidance. Keep a separate way to track important medication schedules.

**S K Shreedharsha** · [GitHub](https://github.com/CodeSiren1) · [LinkedIn](https://www.linkedin.com/in/shreedharsha-sk/)
