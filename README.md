# নামাজ ট্র্যাকার (Namaz Tracker)

প্রতিদিনের ৫ ওয়াক্ত নামাজ count করার Android app — Kotlin + Jetpack Compose.

## Features (v1)
- Unique dial layout: গোল ঘড়ির মতো dial-এর চারপাশে ৫ ওয়াক্ত, সূর্যের যাত্রার মতো সাজানো
- এক tap-এ ওয়াক্ত tick, আজকের progress ring
- Streak (টানা কতদিন ৫ ওয়াক্ত), মাসের calendar হিসাব, কাজা count
- Offline notification: internet ছাড়াই app নিজে ওয়াক্তের সময় local notification দেয় (AlarmManager)

## Tech
- Kotlin, Jetpack Compose, Material 3
- Data: SharedPreferences (সম্পূর্ণ offline)
- Package: `com.mdhasibulislam.namaztracker`
